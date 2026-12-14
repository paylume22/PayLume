package com.workharbor.hr;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class OfferLetterService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");
    private final HrService hr;
    private final EmployeeService employees;
    private final PayrollService payroll;
    private final CompanySetupService companySetup;
    private final OfferLetterPdf pdf;

    OfferLetterService(HrService hr, EmployeeService employees, PayrollService payroll,
                       CompanySetupService companySetup, OfferLetterPdf pdf) {
        this.hr = hr;
        this.employees = employees;
        this.payroll = payroll;
        this.companySetup = companySetup;
        this.pdf = pdf;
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

    private void requireOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can generate offer letters.");
        }
    }
}
