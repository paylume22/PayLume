package com.workharbor.hr;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;
import org.springframework.stereotype.Component;

@Component
class OfferLetterPdf {
    record Download(String filename, byte[] bytes) {}

    private static final String FONT = "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.ENGLISH);

    Download generate(CompanySetupService.Profile company, EmployeeService.EmployeeProfile employee,
                      HrService.Person person, PayrollService.SalaryRevision salary, LocalDate issuedOn) {
        String title = employee.jobTitle() == null || employee.jobTitle().isBlank()
                ? person.role() == HrService.Role.MANAGER ? "Manager" : "Employee" : employee.jobTitle();
        String safeName = employee.name().strip().replaceAll("[^A-Za-z0-9._-]+", "-");
        if (safeName.isBlank()) safeName = "employee";
        return new Download("offer-letter-" + safeName + "-" + issuedOn + ".pdf",
                render(company, employee, person, salary, title, issuedOn));
    }

    private byte[] render(CompanySetupService.Profile company, EmployeeService.EmployeeProfile employee,
                          HrService.Person person, PayrollService.SalaryRevision salary, String title, LocalDate issuedOn) {
        try (var pdf = new PDDocument(); var bytes = new ByteArrayOutputStream();
             var fontResource = PDDocument.class.getResourceAsStream(FONT)) {
            if (fontResource == null) throw new IOException("The offer letter font is missing from the PDFBox dependency.");
            var font = PDType0Font.load(pdf, fontResource);
            pdf.getDocumentInformation().setTitle("Offer letter - " + employee.name());
            try (var page = new Page(pdf, font)) {
                page.paragraph(company.companyName(), 13, true);
                if (company.businessAddress() != null && !company.businessAddress().isBlank())
                    page.paragraph(company.businessAddress(), 9, false);
                page.gap(20);
                page.paragraph("OFFER OF EMPLOYMENT", 22, true);
                page.gap(8);
                page.paragraph("Date: " + DATE.format(issuedOn), 10, false);
                page.gap(16);
                page.paragraph("To: " + employee.name(), 11, true);
                page.paragraph("Work email: " + employee.workEmail(), 10, false);
                page.gap(16);
                page.paragraph("Dear " + employee.name() + ",", 11, false);
                page.paragraph("We are pleased to offer you employment with " + company.companyName()
                        + " on the terms recorded below.", 11, false);
                page.gap(12);
                page.heading("Position details");
                page.fact("Job title", title);
                page.fact("Department", employee.department() == null ? person.department() : employee.department());
                page.fact("Team", employee.team());
                page.fact("Work location", employee.location());
                page.fact("Reporting manager", person.managerName());
                page.fact("Employment type", employee.employmentType() == null ? null
                        : employee.employmentType().name().replace('_', ' ').toLowerCase(Locale.ROOT));
                page.fact("Planned start date", person.startDate() == null ? null : DATE.format(person.startDate()));
                page.fact("Probation end date", employee.probationEndDate() == null ? null : DATE.format(employee.probationEndDate()));
                page.gap(10);
                page.heading("Offered compensation");
                page.fact("Monthly salary", salary.currency() + " " + salary.monthlyAmount().toPlainString());
                page.fact("Pay frequency", "Monthly");
                for (PayrollService.SalaryComponent component : salary.components()) {
                    page.fact(component.name(), salary.currency() + " " + component.monthlyAmount().toPlainString());
                }
                page.gap(12);
                page.paragraph("Please review the role and compensation details above. Company policies and any additional employment terms will be provided separately by the Company Owner.", 10, false);
                page.gap(22);
                page.paragraph("For " + company.companyName(), 10, true);
                page.gap(38);
                page.paragraph("Authorized signatory: ______________________________    Date: ______________", 9, false);
                page.gap(22);
                page.paragraph("Employee acceptance", 11, true);
                page.paragraph("I acknowledge and accept this offer.", 10, false);
                page.gap(30);
                page.paragraph("Employee signature: ________________________________    Date: ______________", 9, false);
                page.gap(16);
                page.paragraph("Generated from the employment details recorded in WorkHarbor on " + DATE.format(issuedOn) + ".", 8, false);
            }
            pdf.save(bytes);
            return bytes.toByteArray();
        } catch (IOException failure) {
            throw new UncheckedIOException("Could not generate the offer letter PDF.", failure);
        }
    }

    private static final class Page implements AutoCloseable {
        private static final float LEFT = 52, RIGHT = 543, BOTTOM = 52;
        private static final Color TEXT_COLOR = new Color(28, 55, 45);
        private final PDDocument pdf;
        private final PDType0Font font;
        private PDPageContentStream stream;
        private float y;

        Page(PDDocument pdf, PDType0Font font) throws IOException {
            this.pdf = pdf;
            this.font = font;
            newPage();
        }

        void heading(String text) throws IOException { paragraph(text, 13, true); }

        void fact(String label, String value) throws IOException {
            if (value == null || value.isBlank()) return;
            paragraph(label + ": " + value, 10, false);
        }

        void gap(float amount) throws IOException {
            ensureSpace(amount);
            y -= amount;
        }

        void paragraph(String value, float size, boolean strong) throws IOException {
            for (String line : wrap(supportedText(value, font), font, size, RIGHT - LEFT)) {
                ensureSpace(size + 7);
                if (strong) {
                    stream.setStrokingColor(TEXT_COLOR);
                    stream.setLineWidth(0.25f);
                }
                stream.beginText();
                stream.setFont(font, size);
                stream.setNonStrokingColor(TEXT_COLOR);
                // PDFBox ships the regular face. Stroke headings to emphasize them with the same glyph coverage.
                stream.setRenderingMode(strong ? RenderingMode.FILL_STROKE : RenderingMode.FILL);
                stream.newLineAtOffset(LEFT, y);
                stream.showText(line);
                stream.endText();
                y -= size + 7;
            }
        }

        private List<String> wrap(String value, PDType0Font font, float size, float width) throws IOException {
            var lines = new ArrayList<String>();
            var line = new StringBuilder();
            for (String word : value.strip().split("\\s+")) {
                String next = line.isEmpty() ? word : line + " " + word;
                if (font.getStringWidth(next) * size / 1000 > width && !line.isEmpty()) {
                    lines.add(line.toString());
                    line.setLength(0);
                    line.append(word);
                } else {
                    if (!line.isEmpty()) line.append(' ');
                    line.append(word);
                }
            }
            if (!line.isEmpty()) lines.add(line.toString());
            return lines;
        }

        private String supportedText(String value, PDType0Font font) throws IOException {
            var safe = new StringBuilder();
            for (int offset = 0; offset < value.length();) {
                int codePoint = value.codePointAt(offset);
                String character = new String(Character.toChars(codePoint));
                try {
                    font.getStringWidth(character);
                    safe.append(character);
                } catch (IllegalArgumentException unsupported) {
                    safe.append('?');
                }
                offset += Character.charCount(codePoint);
            }
            return safe.toString();
        }

        private void ensureSpace(float height) throws IOException {
            if (y - height >= BOTTOM) return;
            newPage();
        }

        private void newPage() throws IOException {
            if (stream != null) stream.close();
            pdf.addPage(new PDPage(PDRectangle.A4));
            stream = new PDPageContentStream(pdf, pdf.getPage(pdf.getNumberOfPages() - 1));
            y = PDRectangle.A4.getHeight() - 58;
        }

        @Override public void close() throws IOException { if (stream != null) stream.close(); }
    }
}
