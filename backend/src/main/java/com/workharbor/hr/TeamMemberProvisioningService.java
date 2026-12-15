package com.workharbor.hr;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Coordinates account creation, initial payroll, and account setup links. */
@Service
class TeamMemberProvisioningService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");
    private final HrService hr;
    private final PayrollService payroll;
    private final AccountSetupService accountSetup;
    private final OfferLetterService offerLetters;

    TeamMemberProvisioningService(HrService hr, PayrollService payroll, AccountSetupService accountSetup,
                                 OfferLetterService offerLetters) {
        this.hr = hr;
        this.payroll = payroll;
        this.accountSetup = accountSetup;
        this.offerLetters = offerLetters;
    }

    record ProvisionedAccount(String id, String email, String setupUrl, String offerLetterDocumentId) {}

    // Roll back the employee record if salary setup, offer generation, or provisioning fails.
    @Transactional
    public ProvisionedAccount addPerson(HrService.Person actor, String name, String email, HrService.Role role,
            String managerId, LocalDate startDate, String jobTitle, String department,
            String departmentId, String teamId, String locationId, BigDecimal monthlySalary, String salaryCurrency) {
        SalaryStart salary = salaryStart(actor, monthlySalary, salaryCurrency, startDate, null);
        HrService.ImportedAccount account = hr.addPerson(actor, name, email, role, managerId, startDate,
                jobTitle, department, departmentId, teamId, locationId);
        if (salary != null) createInitialRevision(actor, account.id(), salary);
        return provisionedAccount(actor, account, salary != null);
    }

    @Transactional
    public List<ProvisionedAccount> importPeople(HrService.Person actor, List<HrService.BulkPerson> rows) {
        List<SalaryStart> salaries = new ArrayList<>();
        for (HrService.BulkPerson row : rows) {
            SalaryStart salary = salaryStart(actor, row.monthlySalary(), row.salaryCurrency(), row.startDate(), row.email());
            if (salary != null) salaries.add(salary);
        }
        List<HrService.ImportedAccount> accounts = hr.importPeople(actor, rows);
        Map<String, String> accountIds = new HashMap<>();
        accounts.forEach(account -> accountIds.put(normalize(account.email()), account.id()));
        for (SalaryStart salary : salaries) {
            String employeeId = accountIds.get(normalize(salary.email()));
            if (employeeId == null) throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "An imported team member could not be matched to their salary setup.");
            createInitialRevision(actor, employeeId, salary);
        }
        var paidAccounts = salaries.stream().map(salary -> normalize(salary.email())).collect(java.util.stream.Collectors.toSet());
        return accounts.stream().map(account -> provisionedAccount(actor, account, paidAccounts.contains(normalize(account.email())))).toList();
    }

    private ProvisionedAccount provisionedAccount(HrService.Person actor, HrService.ImportedAccount account, boolean salaryProvided) {
        // Employees receive their setup link only after the Owner records offer acceptance.
        String setupUrl = account.role() == HrService.Role.EMPLOYEE ? null
                : accountSetup.createAccountSetupLink(account.id(), actor.id());
        String offerLetterId = salaryProvided && actor.role() == HrService.Role.COMPANY_ADMIN
                ? offerLetters.generateIfReady(actor, account.id()).map(EmployeeService.EmployeeDocument::id).orElse(null)
                : null;
        return new ProvisionedAccount(account.id(), account.email(), setupUrl, offerLetterId);
    }

    private SalaryStart salaryStart(HrService.Person actor, BigDecimal amount, String currency,
                                    LocalDate startDate, String email) {
        if (amount == null) {
            if (currency != null && !currency.isBlank())
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a starting monthly salary with its currency.");
            return null;
        }
        if (actor.role() != HrService.Role.COMPANY_ADMIN)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can set a starting salary.");
        if (amount.signum() <= 0 || amount.scale() > 2)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Starting monthly salary must be positive and have no more than two decimal places.");
        PayrollService.Settings settings = payroll.settings(actor);
        String normalizedCurrency = currency == null || currency.isBlank()
                ? settings.currency() : currency.strip().toUpperCase(Locale.ROOT);
        if (!normalizedCurrency.equals(settings.currency()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Starting salary currency must match company payroll currency (" + settings.currency() + ").");
        LocalDate effectiveFrom = startDate == null ? LocalDate.now(BUSINESS_ZONE) : startDate;
        return new SalaryStart(email, effectiveFrom, amount, normalizedCurrency);
    }

    private void createInitialRevision(HrService.Person actor, String employeeId, SalaryStart salary) {
        payroll.createSalaryRevision(actor, employeeId, new PayrollService.SalaryRevisionInput(
                salary.effectiveFrom(), salary.amount(), salary.currency(), "MONTHLY",
                "Starting salary set during onboarding.", BigDecimal.ZERO, List.of()));
    }

    private String normalize(String email) { return email.strip().toLowerCase(Locale.ROOT); }

    private record SalaryStart(String email, LocalDate effectiveFrom, BigDecimal amount, String currency) {}
}
