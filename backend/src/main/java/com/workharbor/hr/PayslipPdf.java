package com.workharbor.hr;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Base64;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Component;

@Component
class PayslipPdf {
    record Download(String filename, byte[] bytes) {}
    private record Row(String label, BigDecimal amount) {}
    private record Section(String title, List<Row> rows) {}

    private static final String LIBERATION_SANS = "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf";
    private static final DateTimeFormatter PERIOD = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.ENGLISH);

    Download monthly(PayrollService.Payslip slip, CompanySetupService.Logo logo) {
        var month = YearMonth.of(slip.periodYear(), slip.periodMonth());
        var deductions = new ArrayList<>(List.of(
                new Row("Loss of pay (" + slip.lopDays().stripTrailingZeros().toPlainString() + " days)", slip.lopDeduction()),
                new Row("Professional tax", slip.professionalTax()), new Row("Labour Welfare Fund", slip.lwfEmployee()),
                new Row("Recurring deductions", slip.recurringDeductions()), new Row("Tax withheld", slip.taxWithheld()),
                new Row("Other deductions", slip.otherDeductions())));
        slip.deductionLines().forEach(line -> deductions.add(new Row(line.name(), line.amount())));
        var sections = List.of(
                new Section("Earnings", List.of(new Row("Base salary", slip.baseSalary()),
                        new Row("Recurring earnings", slip.recurringEarnings()), new Row("Variable earnings", slip.variableEarnings()),
                        new Row("Gross pay", slip.grossPay()))),
                new Section("Deductions", deductions),
                new Section("Pay adjustments", slip.adjustmentLines().stream().map(line -> new Row(line.name(), line.impact())).toList()),
                new Section("Employer contributions", slip.employerContributionLines().stream()
                        .map(line -> new Row(line.name(), line.amount())).toList()));
        var details = new ArrayList<>(List.of(slip.employeeName(), month.format(PERIOD) + " | Revision " + slip.revision()));
        if (slip.paidAt() != null) details.add("Paid on " + slip.paidAt().toLocalDate());
        if ("SUPERSEDED".equals(slip.runStatus())) details.add("Superseded revision");
        return new Download("payslip-" + month + "-r" + slip.revision() + ".pdf",
                render("Monthly payslip", slip.legalName(), details, sections, slip.currency(), new Row("Net pay", slip.netPay()), logo));
    }

    Download settlement(FullFinalSettlementService.Settlement slip, CompanySetupService.Logo logo) {
        var rows = new ArrayList<>(List.of(new Row("Salary for worked days", slip.salaryWorkedAmount()),
                new Row("Loss of pay", slip.salaryLopDeduction().negate()), new Row("Salary payable", slip.salaryPayable()),
                new Row("Leave encashment", slip.leaveEncashmentAmount()), new Row("Gratuity", slip.gratuityAmount())));
        slip.lines().forEach(line -> rows.add(new Row(line.name(),
                "DEDUCTION".equals(line.lineType()) ? line.amount().negate() : line.amount())));
        var details = new ArrayList<>(List.of(slip.employeeName(), "Last working day " + slip.lastWorkingDay()));
        if (slip.paidAt() != null) details.add("Paid on " + slip.paidAt().toLocalDate());
        return new Download("final-settlement-" + slip.lastWorkingDay() + ".pdf",
                render("Full and final settlement", slip.legalName(), details,
                        List.of(new Section("Final calculation", rows)), slip.currency(), new Row("Final amount", slip.netAmount()), logo));
    }

    private byte[] render(String title, String company, List<String> details, List<Section> sections,
                          String currency, Row total, CompanySetupService.Logo logo) {
        try (var pdf = new PDDocument(); var bytes = new ByteArrayOutputStream();
             var fontResource = PDDocument.class.getResourceAsStream(LIBERATION_SANS)) {
            pdf.getDocumentInformation().setTitle(title);
            var font = PDType0Font.load(pdf, fontResource);
            try (var page = new Layout(pdf, font)) {
                PDImageXObject logoImage = decodeLogo(pdf, logo);
                if (logoImage != null) page.image(logoImage);
                if (company != null && !company.isBlank()) page.paragraph(company, 13);
                page.paragraph(title, 25);
                for (String detail : details) page.paragraph(detail, 11);
                for (Section section : sections) {
                    if (section.rows().isEmpty()) continue;
                    page.ensureSpace(64);
                    page.paragraph(section.title(), 15);
                    for (Row row : section.rows()) page.amount(row, currency, 10);
                }
                page.ensureSpace(40);
                page.amount(total, currency, 16);
            }
            pdf.save(bytes);
            return bytes.toByteArray();
        } catch (IOException failure) {
            throw new UncheckedIOException("Could not render payslip PDF.", failure);
        }
    }

    private PDImageXObject decodeLogo(PDDocument pdf, CompanySetupService.Logo logo) {
        if (logo == null || logo.data() == null || logo.contentType() == null) return null;
        try {
            byte[] bytes = Base64.getDecoder().decode(logo.data());
            if ("image/png".equals(logo.contentType()) || "image/jpeg".equals(logo.contentType())) {
                return PDImageXObject.createFromByteArray(pdf, bytes, "company-logo");
            }
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            return image == null ? null : LosslessFactory.createFromImage(pdf, image);
        } catch (IOException | IllegalArgumentException invalidImage) {
            // Payslip downloads must remain available if an old or unsupported logo cannot be decoded.
            return null;
        }
    }

    private static final class Layout implements AutoCloseable {
        private static final float LEFT = 52, RIGHT = 543;
        private final PDDocument pdf;
        private final PDType0Font font;
        private PDPageContentStream stream;
        private float y;

        Layout(PDDocument pdf, PDType0Font font) throws IOException {
            this.pdf = pdf;
            this.font = font;
            ensureSpace(1);
        }

        void ensureSpace(float height) throws IOException {
            if (stream != null && y - height >= 54) return;
            close();
            var page = new PDPage(PDRectangle.A4);
            pdf.addPage(page);
            stream = new PDPageContentStream(pdf, page);
            y = page.getMediaBox().getHeight() - 58;
        }

        void paragraph(String value, float size) throws IOException {
            for (String line : wrap(value, size, RIGHT - LEFT)) {
                ensureSpace(size + 8);
                text(line, size, LEFT);
                y -= size + 8;
            }
        }

        void amount(Row row, String currency, float size) throws IOException {
            String amount = currency + " " + row.amount().toPlainString();
            List<String> lines = wrap(row.label(), size, RIGHT - LEFT - width(amount, size) - 20);
            ensureSpace(lines.size() * (size + 6));
            text(amount, size, RIGHT - width(amount, size));
            for (String line : lines) {
                text(line, size, LEFT);
                y -= size + 6;
            }
        }

        void image(PDImageXObject image) throws IOException {
            float scale = Math.min(110f / image.getWidth(), 44f / image.getHeight());
            float width = image.getWidth() * scale;
            float height = image.getHeight() * scale;
            ensureSpace(height + 10);
            stream.drawImage(image, LEFT, y - height, width, height);
            y -= height + 10;
        }

        private List<String> wrap(String input, float size, float maxWidth) throws IOException {
            var lines = new ArrayList<String>();
            var line = new StringBuilder();
            for (int codePoint : input.strip().codePoints().toArray()) {
                String character = Character.isWhitespace(codePoint) ? " " : new String(Character.toChars(codePoint));
                // Keep the document readable when a legacy label uses a character absent from the embedded font.
                try {
                    font.encode(character);
                } catch (IllegalArgumentException unsupported) {
                    character = "?";
                }
                if (width(line + character, size) > maxWidth && !line.isEmpty()) {
                    int space = line.lastIndexOf(" ");
                    int split = space > 0 ? space : line.length();
                    lines.add(line.substring(0, split));
                    line.delete(0, split);
                    if (!line.isEmpty() && line.charAt(0) == ' ') line.deleteCharAt(0);
                }
                line.append(character);
            }
            if (!line.isEmpty()) lines.add(line.toString());
            return lines;
        }

        private float width(String value, float size) throws IOException {
            return font.getStringWidth(value) * size / 1000;
        }

        private void text(String value, float size, float x) throws IOException {
            stream.beginText();
            stream.setFont(font, size);
            stream.setNonStrokingColor(new Color(28, 55, 45));
            stream.newLineAtOffset(x, y);
            stream.showText(value);
            stream.endText();
        }

        @Override
        public void close() throws IOException {
            if (stream != null) stream.close();
        }
    }
}
