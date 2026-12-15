package com.workharbor.hr;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.security.Principal;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/payroll")
@Tag(name = "Payslip documents")
class PayslipController {
    private final HrService hr;
    private final PayrollService payroll;
    private final FullFinalSettlementService settlements;
    private final CompanySetupService companySetup;
    private final PayslipPdf pdf;
    private final PayrollNotifications notifications;

    PayslipController(HrService hr, PayrollService payroll, FullFinalSettlementService settlements,
                      CompanySetupService companySetup, PayslipPdf pdf, PayrollNotifications notifications) {
        this.hr = hr;
        this.payroll = payroll;
        this.settlements = settlements;
        this.companySetup = companySetup;
        this.pdf = pdf;
        this.notifications = notifications;
    }

    @GetMapping(value = "/payslips/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Download an authorized monthly payslip revision as a PDF")
    ResponseEntity<byte[]> monthly(Principal principal, @PathVariable String id) {
        HrService.Person actor = hr.sessionPerson(principal.getName());
        var slip = payroll.payslip(actor, id);
        return attachment(pdf.monthly(slip, companySetup.logoForPayslip(actor)));
    }

    @GetMapping(value = "/settlement-payslips/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Download an authorized paid final-settlement payslip as a PDF")
    ResponseEntity<byte[]> settlement(Principal principal, @PathVariable String id) {
        HrService.Person actor = hr.sessionPerson(principal.getName());
        var slip = settlements.paidPayslip(actor, id);
        return attachment(pdf.settlement(slip, companySetup.logoForPayslip(actor)));
    }

    @GetMapping("/my-payslips/summary")
    @Operation(summary = "Summarize the signed-in employee's paid monthly payroll by calendar year and currency")
    List<PayslipSummary> summary(Principal principal, @RequestParam int year) {
        var current = YearMonth.now(ZoneId.of("Asia/Kolkata"));
        if (year < 1900 || year > current.getYear()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid calendar year.");
        }
        var through = year == current.getYear() ? current : YearMonth.of(year, 12);
        return PayslipSummary.through(payroll.paidPayslipsThrough(hr.sessionPerson(principal.getName()), through), through);
    }

    @GetMapping("/notifications")
    @Operation(summary = "List up to 30 recent payslip notifications for the signed-in employee")
    List<PayrollNotifications.Notification> notifications(Principal principal) {
        return notifications.recent(person(principal));
    }

    @PutMapping("/notifications/{type}/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Mark one of your payslip notifications as read")
    void markRead(Principal principal, @PathVariable PayrollNotifications.DocumentType type, @PathVariable String id) {
        notifications.markRead(person(principal), type, id);
    }

    private HrService.Person person(Principal principal) {
        return hr.person(principal.getName());
    }

    private static ResponseEntity<byte[]> attachment(PayslipPdf.Download file) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.filename()).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .contentLength(file.bytes().length).body(file.bytes());
    }
}
