package com.paylume.hr;

import com.paylume.hr.entity.CompanyAuditEventEntity;
import com.paylume.hr.entity.EmployeePayrollDetailsChangeRequestEntity;
import com.paylume.hr.entity.EmployeePayrollDetailsEntity;
import com.paylume.hr.repository.AccountRepository;
import com.paylume.hr.repository.CompanyAuditEventRepository;
import com.paylume.hr.repository.EmployeePayrollDetailsChangeRequestRepository;
import com.paylume.hr.repository.EmployeePayrollDetailsRepository;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

@Service
class EmployeePayrollDetailsService {
    private static final Logger log = LoggerFactory.getLogger(EmployeePayrollDetailsService.class);

    record DetailsView(String employeeId, String accountHolderName, String bankName, String maskedAccountNumber,
                       String maskedIfsc, String maskedPan, String maskedUan, String maskedEsiIpNumber,
                       OffsetDateTime updatedAt) {}
    record RevealedDetails(String employeeId, String accountHolderName, String bankName, String accountNumber,
                           String ifsc, String pan, String uan, String esiIpNumber) {}
    record DetailsInput(String accountHolderName, String bankName, String accountNumber, String ifsc,
                        String pan, String uan, String esiIpNumber) {}
    record ChangeRequestView(String id, String employeeId, String employeeName, List<String> changedFields,
                             String maskedAccountNumber, String maskedIfsc, String maskedPan, OffsetDateTime requestedAt) {}
    record ReviewInput(boolean approved, String note) {}

    private final EmployeePayrollDetailsRepository details;
    private final EmployeePayrollDetailsChangeRequestRepository requests;
    private final AccountRepository accounts;
    private final CompanyAuditEventRepository auditEvents;
    private final JavaMailSender mail;
    private final String sender;

    EmployeePayrollDetailsService(EmployeePayrollDetailsRepository details,
            EmployeePayrollDetailsChangeRequestRepository requests, AccountRepository accounts,
            CompanyAuditEventRepository auditEvents, JavaMailSender mail,
            @Value("${app.mail.from}") String sender) {
        this.details = details;
        this.requests = requests;
        this.accounts = accounts;
        this.auditEvents = auditEvents;
        this.mail = mail;
        this.sender = sender;
    }

    @Transactional(readOnly = true)
    DetailsView view(HrService.Person actor, String employeeId) {
        var employee = requireSelfOrOwner(actor, employeeId);
        EmployeePayrollDetailsEntity stored = details.findByCompanyIdAndEmployeeId(actor.companyId(), employeeId).orElse(null);
        return masked(employeeId, stored);
    }

    @Transactional
    RevealedDetails reveal(HrService.Person actor, String employeeId) {
        var employee = requireSelfOrOwner(actor, employeeId);
        EmployeePayrollDetailsEntity stored = details.findByCompanyIdAndEmployeeId(actor.companyId(), employeeId).orElse(null);
        audit(actor, "BANK_DETAILS_REVEALED", employeeId, employee.getName(), "Employee payroll details revealed by explicit action.");
        return full(employeeId, stored);
    }

    @Transactional
    DetailsView updateDirectly(HrService.Person actor, String employeeId, DetailsInput input) {
        requireOwner(actor);
        var employee = requireEmployee(actor.companyId(), employeeId);
        NormalizedInput values = normalize(input);
        if (values.empty()) throw badRequest("Enter at least one bank, PAN, UAN, or ESI field to save.");
        EmployeePayrollDetailsEntity stored = details.findByCompanyIdAndEmployeeId(actor.companyId(), employeeId)
                .orElseGet(() -> newDetails(actor.companyId(), employeeId));
        apply(stored, values);
        stored.setUpdatedAt(OffsetDateTime.now());
        details.save(stored);
        audit(actor, "BANK_DETAILS_UPDATED", employeeId, employee.getName(), "Owner updated employee payroll details; sensitive values omitted.");
        notifyAfterCommit(actor.companyId(), employeeId, "PayLume payroll details updated",
                "The Company Owner updated your payroll details. Sign in to PayLume to review your bank and tax information.");
        return masked(employeeId, stored);
    }

    @Transactional
    ChangeRequestView requestChange(HrService.Person actor, String employeeId, DetailsInput input) {
        var employee = requireSelf(actor, employeeId);
        NormalizedInput values = normalize(input);
        if (values.empty()) throw badRequest("Enter at least one bank, PAN, UAN, or ESI field to request a change.");
        if (requests.existsByCompanyIdAndEmployeeIdAndStatus(actor.companyId(), employeeId, "PENDING"))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A payroll detail change request is already awaiting Owner review.");
        EmployeePayrollDetailsChangeRequestEntity request = new EmployeePayrollDetailsChangeRequestEntity();
        request.setId(UUID.randomUUID().toString()); request.setCompanyId(actor.companyId());
        request.setEmployeeId(employeeId); request.setRequestedBy(actor.id()); request.setStatus("PENDING");
        request.setRequestedAt(OffsetDateTime.now()); setRequestValues(request, values);
        requests.save(request);
        audit(actor, "BANK_DETAILS_CHANGE_REQUESTED", employeeId, employee.getName(),
                "Employee requested changes to " + String.join(",", values.fieldNames()) + "; sensitive values omitted.");
        notifyAfterCommit(actor.companyId(), employeeId, "Payroll detail change awaiting review",
                "A payroll detail change was submitted for " + employee.getName() + ". Sign in to PayLume to review it.");
        return requestView(request, employee.getName());
    }

    @Transactional(readOnly = true)
    List<ChangeRequestView> pendingRequests(HrService.Person actor) {
        requireOwner(actor);
        return requests.findAllByCompanyIdAndStatusOrderByRequestedAtAsc(actor.companyId(), "PENDING").stream()
                .map(request -> requestView(request, requireEmployee(actor.companyId(), request.getEmployeeId()).getName())).toList();
    }

    @Transactional
    RevealedDetails revealRequest(HrService.Person actor, String requestId) {
        requireOwner(actor);
        EmployeePayrollDetailsChangeRequestEntity request = requests.findByIdAndCompanyId(requestId, actor.companyId())
                .orElseThrow(() -> notFound("Payroll detail change request not found."));
        var employee = requireEmployee(actor.companyId(), request.getEmployeeId());
        audit(actor, "BANK_DETAILS_REVEALED", request.getEmployeeId(), employee.getName(),
                "Pending payroll detail change revealed by explicit action; request=" + requestId + ".");
        return fullRequest(request);
    }

    @Transactional
    ChangeRequestView review(HrService.Person actor, String requestId, ReviewInput input) {
        requireOwner(actor);
        if (input == null) throw badRequest("Choose whether to approve or reject the request.");
        EmployeePayrollDetailsChangeRequestEntity request = requests.findByIdAndCompanyId(requestId, actor.companyId())
                .orElseThrow(() -> notFound("Payroll detail change request not found."));
        if (!"PENDING".equals(request.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "This request has already been reviewed.");
        var employee = requireEmployee(actor.companyId(), request.getEmployeeId());
        if (input.approved()) {
            NormalizedInput proposed = normalize(new DetailsInput(request.getAccountHolderName(), request.getBankName(),
                    request.getAccountNumber(), request.getIfsc(), request.getPan(), request.getUan(), request.getEsiIpNumber()));
            EmployeePayrollDetailsEntity stored = details.findByCompanyIdAndEmployeeId(actor.companyId(), request.getEmployeeId())
                    .orElseGet(() -> newDetails(actor.companyId(), request.getEmployeeId()));
            apply(stored, proposed); stored.setUpdatedAt(OffsetDateTime.now()); details.save(stored);
            request.setStatus("APPROVED");
            audit(actor, "BANK_DETAILS_CHANGE_APPROVED", request.getEmployeeId(), employee.getName(),
                    "Owner approved payroll detail change; changedFields=" + String.join(",", proposed.fieldNames()) + "; sensitive values omitted.");
        } else {
            request.setStatus("REJECTED");
            audit(actor, "BANK_DETAILS_CHANGE_REJECTED", request.getEmployeeId(), employee.getName(),
                    "Owner rejected payroll detail change; request=" + requestId + "; sensitive values omitted.");
        }
        request.setReviewedBy(actor.id()); request.setReviewedAt(OffsetDateTime.now()); request.setReviewNote(clean(input.note(), 500));
        requests.save(request);
        notifyAfterCommit(actor.companyId(), request.getEmployeeId(),
                input.approved() ? "Payroll detail change approved" : "Payroll detail change not approved",
                input.approved() ? "Your payroll detail change was approved by the Company Owner. Sign in to review your details."
                        : "The Company Owner did not approve your payroll detail change. Sign in to PayLume for the review note.");
        return requestView(request, employee.getName());
    }

    private EmployeePayrollDetailsEntity newDetails(String companyId, String employeeId) {
        EmployeePayrollDetailsEntity entity = new EmployeePayrollDetailsEntity();
        entity.setCompanyId(companyId); entity.setEmployeeId(employeeId); entity.setUpdatedAt(OffsetDateTime.now());
        return entity;
    }

    private void apply(EmployeePayrollDetailsEntity entity, NormalizedInput values) {
        if (values.accountHolderName() != null) entity.setAccountHolderName(values.accountHolderName());
        if (values.bankName() != null) entity.setBankName(values.bankName());
        if (values.accountNumber() != null) entity.setAccountNumber(values.accountNumber());
        if (values.ifsc() != null) entity.setIfsc(values.ifsc());
        if (values.pan() != null) entity.setPan(values.pan());
        if (values.uan() != null) entity.setUan(values.uan());
        if (values.esiIpNumber() != null) entity.setEsiIpNumber(values.esiIpNumber());
    }

    private NormalizedInput normalize(DetailsInput input) {
        if (input == null) throw badRequest("Enter payroll details.");
        String holder = clean(input.accountHolderName(), 120);
        String bank = clean(input.bankName(), 120);
        String number = clean(input.accountNumber(), 100);
        String ifsc = normalizedOptional(input.ifsc(), 11);
        String pan = normalizedOptional(input.pan(), 10);
        String uan = clean(input.uan(), 32);
        String esi = clean(input.esiIpNumber(), 32);
        if (ifsc != null && !ifsc.matches("[A-Z]{4}0[A-Z0-9]{6}")) throw badRequest("Enter an IFSC with 4 letters, 0, then 6 letters or digits.");
        if (pan != null && !pan.matches("[A-Z]{5}[0-9]{4}[A-Z]")) throw badRequest("Enter a PAN with 5 letters, 4 digits, then 1 letter.");
        return new NormalizedInput(holder, bank, number, ifsc, pan, uan, esi);
    }

    private DetailsView masked(String employeeId, EmployeePayrollDetailsEntity stored) {
        if (stored == null) return new DetailsView(employeeId, null, null, null, null, null, null, null, null);
        return new DetailsView(employeeId, stored.getAccountHolderName(), stored.getBankName(), mask(stored.getAccountNumber()),
                mask(stored.getIfsc()), mask(stored.getPan()), mask(stored.getUan()), mask(stored.getEsiIpNumber()), stored.getUpdatedAt());
    }

    private RevealedDetails full(String employeeId, EmployeePayrollDetailsEntity stored) {
        return stored == null ? new RevealedDetails(employeeId, null, null, null, null, null, null, null)
                : new RevealedDetails(employeeId, stored.getAccountHolderName(), stored.getBankName(), stored.getAccountNumber(),
                        stored.getIfsc(), stored.getPan(), stored.getUan(), stored.getEsiIpNumber());
    }

    private ChangeRequestView requestView(EmployeePayrollDetailsChangeRequestEntity request, String employeeName) {
        return new ChangeRequestView(request.getId(), request.getEmployeeId(), employeeName,
                requestFields(request), mask(request.getAccountNumber()), mask(request.getIfsc()), mask(request.getPan()), request.getRequestedAt());
    }

    private RevealedDetails fullRequest(EmployeePayrollDetailsChangeRequestEntity request) {
        return new RevealedDetails(request.getEmployeeId(), request.getAccountHolderName(), request.getBankName(),
                request.getAccountNumber(), request.getIfsc(), request.getPan(), request.getUan(), request.getEsiIpNumber());
    }

    private List<String> requestFields(EmployeePayrollDetailsChangeRequestEntity request) {
        List<String> names = new ArrayList<>();
        if (request.getAccountHolderName() != null) names.add("account holder");
        if (request.getBankName() != null) names.add("bank name");
        if (request.getAccountNumber() != null) names.add("account number");
        if (request.getIfsc() != null) names.add("IFSC");
        if (request.getPan() != null) names.add("PAN");
        if (request.getUan() != null) names.add("UAN");
        if (request.getEsiIpNumber() != null) names.add("ESI IP number");
        return List.copyOf(names);
    }

    private void setRequestValues(EmployeePayrollDetailsChangeRequestEntity request, NormalizedInput values) {
        request.setAccountHolderName(values.accountHolderName()); request.setBankName(values.bankName());
        request.setAccountNumber(values.accountNumber()); request.setIfsc(values.ifsc()); request.setPan(values.pan());
        request.setUan(values.uan()); request.setEsiIpNumber(values.esiIpNumber());
    }

    private com.paylume.hr.entity.AccountEntity requireSelfOrOwner(HrService.Person actor, String employeeId) {
        if (actor.companyId() == null) throw forbidden("Platform Owner cannot access company payroll details.");
        var employee = requireEmployee(actor.companyId(), employeeId);
        if (actor.role() != HrService.Role.COMPANY_ADMIN && !actor.id().equals(employeeId))
            throw forbidden("Payroll details are visible only to the Company Owner and the employee themselves.");
        return employee;
    }

    private com.paylume.hr.entity.AccountEntity requireSelf(HrService.Person actor, String employeeId) {
        if (actor.companyId() == null || !actor.id().equals(employeeId))
            throw forbidden("You can request changes only to your own payroll details.");
        return requireEmployee(actor.companyId(), employeeId);
    }

    private com.paylume.hr.entity.AccountEntity requireEmployee(String companyId, String employeeId) {
        var employee = accounts.findByIdAndCompanyId(employeeId, companyId)
                .orElseThrow(() -> notFound("Employee not found."));
        if (!List.of("EMPLOYEE", "MANAGER").contains(employee.getRole())) throw notFound("Employee not found.");
        return employee;
    }

    private void requireOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN || actor.companyId() == null)
            throw forbidden("Only the Company Owner can manage payroll details.");
    }

    private void audit(HrService.Person actor, String action, String employeeId, String employeeName, String message) {
        CompanyAuditEventEntity event = new CompanyAuditEventEntity();
        event.setId(UUID.randomUUID().toString()); event.setCompanyId(actor.companyId()); event.setActorId(actor.id());
        event.setAction(action); event.setTargetId(employeeId); event.setTargetLabel(clean(employeeName, 120));
        event.setDetails(message); event.setCreatedAt(OffsetDateTime.now()); auditEvents.save(event);
    }

    private void notifyAfterCommit(String companyId, String employeeId, String subject, String body) {
        Runnable send = () -> {
            try {
                var employee = accounts.findByIdAndCompanyId(employeeId, companyId).orElse(null);
                var owner = accounts.findFirstByCompanyIdAndRole(companyId, "COMPANY_ADMIN").orElse(null);
                if (employee != null) sendMail(employee.getEmail(), subject, body);
                if (owner != null && (employee == null || !owner.getEmail().equalsIgnoreCase(employee.getEmail())))
                    sendMail(owner.getEmail(), subject, body);
            } catch (RuntimeException failure) {
                log.warn("Could not notify payroll detail change participants. Check SMTP settings.");
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { send.run(); }
            });
        } else send.run();
    }

    private void sendMail(String recipient, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage(); message.setFrom(sender); message.setTo(recipient);
            message.setSubject(subject); message.setText(body); mail.send(message);
        } catch (RuntimeException failure) {
            log.warn("Could not send a payroll detail notification. Check SMTP settings.");
        }
    }

    private static String mask(String value) {
        if (value == null || value.isBlank()) return null;
        return "••••" + value.substring(Math.max(0, value.length() - 4));
    }

    private static String clean(String value, int max) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.strip();
        if (normalized.length() > max) throw badRequest("A payroll detail is longer than allowed.");
        return normalized;
    }

    private static String normalizedOptional(String value, int max) {
        String normalized = clean(value, max);
        return normalized == null ? null : normalized.toUpperCase(Locale.ROOT);
    }

    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException forbidden(String message) { return new ResponseStatusException(HttpStatus.FORBIDDEN, message); }
    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }

    private record NormalizedInput(String accountHolderName, String bankName, String accountNumber, String ifsc,
                                   String pan, String uan, String esiIpNumber) {
        boolean empty() { return fieldNames().isEmpty(); }
        List<String> fieldNames() {
            List<String> fields = new ArrayList<>();
            if (accountHolderName != null) fields.add("accountHolderName");
            if (bankName != null) fields.add("bankName");
            if (accountNumber != null) fields.add("accountNumber");
            if (ifsc != null) fields.add("ifsc");
            if (pan != null) fields.add("pan");
            if (uan != null) fields.add("uan");
            if (esiIpNumber != null) fields.add("esiIpNumber");
            return List.copyOf(fields);
        }
    }
}
