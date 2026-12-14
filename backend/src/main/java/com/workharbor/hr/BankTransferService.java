package com.workharbor.hr;

import com.workharbor.hr.entity.CompanyAuditEventEntity;
import com.workharbor.hr.entity.EmployeePayrollDetailsEntity;
import com.workharbor.hr.entity.PayrollRunEntity;
import com.workharbor.hr.repository.CompanyAuditEventRepository;
import com.workharbor.hr.repository.EmployeePayrollDetailsRepository;
import com.workharbor.hr.repository.PayrollRunItemRepository;
import com.workharbor.hr.repository.PayrollRunRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Month;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class BankTransferService {
    record MissingEmployee(String employeeId, String employeeName, boolean missingAccountNumber, boolean missingIfsc) {}
    record Readiness(String runId, String status, int periodYear, int periodMonth, String currency,
                     boolean canDownload, String message, List<MissingEmployee> missingEmployees) {}
    record ExportFile(String filename, byte[] content) {}
    private record TransferRow(String employeeId, String name, String accountNumber, String ifsc, BigDecimal netPay) {}

    private final PayrollRunRepository runs;
    private final PayrollRunItemRepository items;
    private final EmployeePayrollDetailsRepository employeeDetails;
    private final CompanyAuditEventRepository auditEvents;

    BankTransferService(PayrollRunRepository runs, PayrollRunItemRepository items,
            EmployeePayrollDetailsRepository employeeDetails, CompanyAuditEventRepository auditEvents) {
        this.runs = runs;
        this.items = items;
        this.employeeDetails = employeeDetails;
        this.auditEvents = auditEvents;
    }

    @Transactional(readOnly = true)
    Readiness readiness(HrService.Person actor, String runId) {
        requireOwner(actor);
        PayrollRunEntity run = run(actor.companyId(), runId);
        List<TransferRow> rows = transferRows(actor.companyId(), runId);
        List<MissingEmployee> missing = missing(rows);
        boolean finalized = List.of("APPROVED", "PAID").contains(run.getStatus());
        boolean unsafeIdentifiers = rows.stream().anyMatch(row -> PayrollCsv.hasFormulaPrefix(row.accountNumber())
                || PayrollCsv.hasFormulaPrefix(row.ifsc()));
        boolean canDownload = finalized && !rows.isEmpty() && missing.isEmpty() && !unsafeIdentifiers;
        String message = !finalized ? "Approve the payroll run before downloading its bank transfer file."
                : rows.isEmpty() ? "This payroll run has no employee payment rows."
                : !missing.isEmpty() ? "Complete the missing bank details listed below before downloading."
                : unsafeIdentifiers ? "Correct the account number or IFSC in employee payroll details before downloading."
                : "All employees have the bank details required for this transfer file.";
        return new Readiness(run.getId(), run.getStatus(), run.getPeriodYear(), run.getPeriodMonth(), run.getCurrency(),
                canDownload, message, missing);
    }

    @Transactional
    ExportFile export(HrService.Person actor, String runId) {
        requireOwner(actor);
        PayrollRunEntity run = run(actor.companyId(), runId);
        if (!List.of("APPROVED", "PAID").contains(run.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Approve the payroll run before downloading its bank transfer file.");
        List<TransferRow> rows = transferRows(actor.companyId(), runId);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "This payroll run has no employee payment rows.");
        List<MissingEmployee> missing = missing(rows);
        if (!missing.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Complete missing account numbers or IFSC codes for " + missing.size() + " employee(s) before exporting.");
        String csv = csv(rows, run.getPeriodYear(), run.getPeriodMonth());
        CompanyAuditEventEntity event = new CompanyAuditEventEntity();
        event.setId(UUID.randomUUID().toString()); event.setCompanyId(actor.companyId()); event.setActorId(actor.id());
        event.setAction(HrService.AuditAction.BANK_TRANSFER_EXPORTED.name()); event.setTargetId(run.getId());
        event.setTargetLabel("Bank transfer file · " + run.getPeriodYear() + "-" + String.format("%02d", run.getPeriodMonth()));
        event.setDetails("Bank transfer CSV exported; employeeCount=" + rows.size() + "; account and payment values omitted.");
        event.setCreatedAt(OffsetDateTime.now()); auditEvents.save(event);
        String filename = "workharbor-bank-transfer-" + run.getPeriodYear() + "-" + String.format("%02d", run.getPeriodMonth()) + ".csv";
        return new ExportFile(filename, csv.getBytes(StandardCharsets.UTF_8));
    }

    private List<TransferRow> transferRows(String companyId, String runId) {
        return items.findAllByCompanyIdAndRunIdOrderByEmployeeNameAsc(companyId, runId).stream().map(item -> {
            EmployeePayrollDetailsEntity details = employeeDetails.findByCompanyIdAndEmployeeId(companyId, item.getEmployeeId()).orElse(null);
            return new TransferRow(item.getEmployeeId(), item.getEmployeeName(), details == null ? null : details.getAccountNumber(),
                    details == null ? null : details.getIfsc(), item.getNetPay());
        }).toList();
    }

    private List<MissingEmployee> missing(List<TransferRow> rows) {
        List<MissingEmployee> missing = new ArrayList<>();
        for (TransferRow row : rows) {
            boolean missingAccount = row.accountNumber() == null || row.accountNumber().isBlank();
            boolean missingIfsc = row.ifsc() == null || row.ifsc().isBlank();
            if (missingAccount || missingIfsc) missing.add(new MissingEmployee(row.employeeId(), row.name(), missingAccount, missingIfsc));
        }
        return List.copyOf(missing);
    }

    private PayrollRunEntity run(String companyId, String runId) {
        return runs.findByIdAndCompanyId(runId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll run not found."));
    }

    private String csv(List<TransferRow> rows, int year, int month) {
        String narration = "WorkHarbor payroll " + Month.of(month).getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH) + " " + year;
        StringBuilder result = new StringBuilder("Employee Name,Account Number,IFSC,Net Pay,Narration\r\n");
        for (TransferRow row : rows) {
            result.append(PayrollCsv.text(row.name())).append(',')
                    .append(PayrollCsv.identifier(row.accountNumber(), "account number")).append(',')
                    .append(PayrollCsv.identifier(row.ifsc(), "IFSC")).append(',')
                    .append((row.netPay() == null ? BigDecimal.ZERO : row.netPay()).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString())
                    .append(',').append(PayrollCsv.text(narration)).append("\r\n");
        }
        return result.toString();
    }

    private void requireOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN || actor.companyId() == null)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can export bank transfers.");
    }
}
