package com.workharbor.hr;

import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class PayrollNotifications {
    enum DocumentType { PAYSLIP, SETTLEMENT }
    record Notification(String documentId, DocumentType documentType, String label, OffsetDateTime createdAt, OffsetDateTime readAt) {}

    private static final DateTimeFormatter PERIOD = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.ENGLISH);
    private final JdbcClient jdbc;

    PayrollNotifications(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void publishPayslips(String companyId, String runId, YearMonth period, int revision, OffsetDateTime paidAt) {
        String label = period.format(PERIOD) + (revision > 1 ? " revised payslip is ready" : " payslip is ready");
        // Publish with the paid revision in the same transaction so a rolled-back payment cannot notify employees.
        jdbc.sql("""
                INSERT INTO payroll_notifications (document_id, document_type, company_id, employee_id, label, created_at)
                SELECT id, 'PAYSLIP', company_id, employee_id, :label, :paidAt
                FROM payroll_run_items WHERE company_id = :company AND run_id = :run
                """).param("label", label).param("paidAt", paidAt).param("company", companyId).param("run", runId).update();
    }

    void publishSettlement(String companyId, String employeeId, String settlementId, OffsetDateTime paidAt) {
        jdbc.sql("""
                INSERT INTO payroll_notifications (document_id, document_type, company_id, employee_id, label, created_at)
                VALUES (:document, 'SETTLEMENT', :company, :employee, 'Final settlement payslip is ready', :paidAt)
                """).param("document", settlementId).param("company", companyId).param("employee", employeeId)
                .param("paidAt", paidAt).update();
    }

    List<Notification> recent(HrService.Person actor) {
        return jdbc.sql("""
                SELECT document_id, document_type, label, created_at, read_at
                FROM payroll_notifications WHERE company_id = :company AND employee_id = :employee
                ORDER BY created_at DESC, document_id DESC LIMIT 30
                """).param("company", actor.companyId()).param("employee", actor.id()).query(Notification.class).list();
    }

    void markRead(HrService.Person actor, DocumentType type, String id) {
        int affected = jdbc.sql("""
                UPDATE payroll_notifications SET read_at = COALESCE(read_at, CURRENT_TIMESTAMP)
                WHERE company_id = :company AND employee_id = :employee
                    AND document_type = :type AND document_id = :document
                """).param("company", actor.companyId()).param("employee", actor.id())
                .param("type", type.name()).param("document", id).update();
        if (affected == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found.");
    }
}
