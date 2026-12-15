package com.workharbor.hr;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.junit.jupiter.api.Test;

class PayslipPdfTest {
    @Test
    void monthlyPdfEmbedsTheCompanyLogoWhenPresent() throws Exception {
        var logo = new CompanySetupService.Logo("image/png", Base64.getEncoder().encodeToString(tinyPng()));
        var slip = new PayrollService.Payslip("slip-1", "employee-1", "Ari Employee", "ari@example.test",
                "Example Company", "Example Company Pvt Ltd", "INR", 2026, 12,
                money("30000"), money("0"), money("0"), money("30000"), money("21000"),
                money("0"), money("0"), money("0"), money("0"), money("0"), money("0"),
                money("0"), money("30000"), money("0"), List.of(), List.of(), List.of(),
                OffsetDateTime.now(), "PAID", 1, LocalDate.now(), null);

        var download = new PayslipPdf().monthly(slip, logo);
        try (var document = Loader.loadPDF(download.bytes())) {
            boolean containsLogo = false;
            for (var name : document.getPage(0).getResources().getXObjectNames()) {
                if (document.getPage(0).getResources().getXObject(name) instanceof PDImageXObject) containsLogo = true;
            }
            assertTrue(containsLogo);
        }
    }

    private static byte[] tinyPng() throws Exception {
        var image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 0xff1c372d);
        try (var output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return output.toByteArray();
        }
    }

    private static java.math.BigDecimal money(String value) { return new java.math.BigDecimal(value); }
}
