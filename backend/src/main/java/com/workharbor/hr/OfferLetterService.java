package com.workharbor.hr;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.workharbor.hr.repository.AccountInvitationRepository;

@Service
class OfferLetterService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");
    private final HrService hr;
    private final EmployeeService employees;
    private final PayrollService payroll;
    private final CompanySetupService companySetup;
    private final OfferLetterPdf pdf;
    private final AccountSetupService accountSetup;
    private final AccountInvitationRepository invitations;

    OfferLetterService(HrService hr, EmployeeService employees, PayrollService payroll,
                       CompanySetupService companySetup, OfferLetterPdf pdf, AccountSetupService accountSetup,
                       AccountInvitationRepository invitations) {
        this.hr = hr;
        this.employees = employees;
        this.payroll = payroll;
        this.companySetup = companySetup;
        this.pdf = pdf;
        this.accountSetup = accountSetup;
        this.invitations = invitations;
    }

    @Transactional
    EmployeeService.EmployeeDocument generate(HrService.Person actor, String employeeId) {
        requireOwner(actor);
        HrService.Person employee = hr.personById(actor, employeeId);
        if (!java.util.Set.of(HrService.Role.EMPLOYEE, HrService.Role.MANAGER).contains(employee.role())
                || employee.employmentStatus() == HrService.EmploymentStatus.OFFBOARDED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Generate offer letters for current Managers or Employees only.");
        }
        LocalDate issuedOn = LocalDate.now(BUSINESS_ZONE);
        LocalDate startDate = employee.startDate() == null ? issuedOn : employee.startDate();
        PayrollService.SalaryRevision salary = payroll.salaryRevisions(actor, employeeId).stream()
                .filter(revision -> !revision.effectiveFrom().isAfter(startDate))
                .max(Comparator.comparing(PayrollService.SalaryRevision::effectiveFrom))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Set a starting salary effective on or before the employee’s start date before generating an offer letter."));
        EmployeeService.EmployeeProfile profile = employees.profile(actor, employeeId);
        OfferLetterPdf.Download offer = pdf.generate(companySetup.profile(actor), profile, employee, salary, issuedOn);
        return employees.saveGeneratedOfferLetter(actor, employeeId, offer.filename(), offer.bytes());
    }

    @Transactional
    Optional<EmployeeService.EmployeeDocument> generateIfReady(HrService.Person actor, String employeeId) {
        requireOwner(actor);
        HrService.Person employee = hr.personById(actor, employeeId);
        LocalDate effectiveBy = employee.startDate() == null ? LocalDate.now(BUSINESS_ZONE) : employee.startDate();
        boolean salaryExists = payroll.salaryRevisions(actor, employeeId).stream()
                .anyMatch(revision -> !revision.effectiveFrom().isAfter(effectiveBy));
        if (!salaryExists) return Optional.empty();
        return Optional.of(generate(actor, employeeId));
    }

    AcceptanceResult recordAcceptance(HrService.Person actor, String employeeId, LocalDate acceptedOn) {
        requireOwner(actor);
        employees.recordOfferAcceptance(actor, employeeId, acceptedOn);
        boolean setupComplete = invitations.findByCompanyIdAndAccountId(actor.companyId(), employeeId)
                .map(invitation -> "ACCEPTED".equals(invitation.getStatus())).orElse(false);
        if (setupComplete) return new AcceptanceResult(acceptedOn, null, "This employee has already completed account setup.");
        try {
            return new AcceptanceResult(acceptedOn, accountSetup.createAccountSetupLink(employeeId, actor.id()),
                    "Acceptance recorded. Copy and share this one-time setup link with the employee.");
        } catch (ResponseStatusException failure) {
            return new AcceptanceResult(acceptedOn, null,
                    "Acceptance was recorded, but a setup link could not be generated right now. Use Team setup links to try again.");
        }
    }

    record AcceptanceResult(LocalDate acceptedOn, String setupUrl, String setupMessage) {}

    private void requireOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can generate offer letters.");
        }
    }
}
