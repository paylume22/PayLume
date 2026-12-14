package com.paylume.hr;

import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class HrController {
    enum WorkspaceView { PLATFORM, COMPANY, MANAGER, EMPLOYEE }
    record CurrentAccount(@JsonUnwrapped HrService.Person person, List<WorkspaceView> workspaceViews) {}

    record Registration(@NotBlank @Size(max = 120) String company, @NotBlank @Size(max = 120) String name,
                        @NotBlank @Email @Size(max = 254) String email,
                        @NotBlank @Size(min = 12, max = 72) String password,
                        @NotBlank @Size(min = 12, max = 72) String passwordConfirmation,
                        @AssertTrue boolean termsAccepted, @AssertTrue boolean privacyAccepted) {}
    record RegistrationCheckInput(@NotBlank @Size(max = 120) String company, @NotBlank @Email @Size(max = 254) String email) {}
    record RegistrationResult(String accountId) {}
    record NewPerson(@NotBlank @Size(max = 120) String name, @NotBlank @Email @Size(max = 254) String email,
                     @NotNull HrService.Role role,
                     @Size(max = 36) String managerId, LocalDate startDate,
                     @Size(max = 120) String jobTitle, @Size(max = 120) String department,
                     @Size(max = 36) String departmentId, @Size(max = 36) String teamId,
                     @Size(max = 36) String locationId, @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal monthlySalary,
                     @Pattern(regexp = "[A-Za-z]{3}") String salaryCurrency) {}
    record ImportPerson(@NotBlank @Size(max = 120) String name, @NotBlank @Email @Size(max = 254) String email,
                        @NotNull HrService.Role role, @Size(max = 254) String managerEmail, LocalDate startDate,
                        @Size(max = 120) String jobTitle, @Size(max = 120) String department,
                        @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal monthlySalary,
                        @Pattern(regexp = "[A-Za-z]{3}") String salaryCurrency) {}
    record ImportPeople(@NotEmpty @Size(max = 100) List<@Valid ImportPerson> people) {}
    record SetupLink(String email, String setupUrl) {}
    record CreatedTeamMember(String id, String email, String setupUrl) {}
    record ImportResult(int created, List<SetupLink> setupLinks) {}
    record NewHoliday(@NotBlank @Size(max = 120) String name, @NotNull LocalDate date) {}
    record ManagerChange(@NotBlank @Size(max = 36) String managerId) {}
    record RoleChange(@NotNull HrService.Role role, @Size(max = 36) String replacementManagerId,
                      LocalDate startDate, @Size(max = 120) String jobTitle, @Size(max = 120) String department) {}
    record EmployeeUpdate(@NotBlank @Size(max = 120) String name,
                          @NotBlank @Email @Size(max = 254) String email,
                          @NotBlank @Size(max = 36) String managerId, LocalDate startDate,
                          @Size(max = 120) String jobTitle,
                          @Size(max = 120) String department) {}
    record EmployeeLifecycle(@NotNull HrService.EmploymentStatus status, @NotNull LocalDate effectiveDate,
                             @Size(max = 500) String reason, LocalDate returnDate,
                             String exitReason, @Min(0) @Max(3650) Integer noticePeriodDays,
                             @Min(0) @Max(3650) Integer noticeDaysServed, Boolean fixedTerm,
                             String noticeDecision, @Min(0) @Max(3650) Integer noticePayDays) {}
    record Rehire(@NotBlank @Size(max = 36) String managerId, @NotNull LocalDate startDate,
                  @NotBlank @Size(max = 120) String jobTitle, @NotBlank @Size(max = 120) String department) {}
    record NewLeave(@NotBlank @Size(max = 36) String type, @NotNull LocalDate start, @NotNull LocalDate end) {}
    record NewLeaveType(@NotBlank @Size(max = 80) String name, @NotNull Boolean paid) {}
    record Review(@NotNull HrService.Decision status, @Size(max = 500) String note) {}
    record PasswordChange(@NotBlank @Size(max = 72) String current,
                          @NotBlank @Size(min = 12, max = 72) String replacement) {}
    record ResetPassword(@NotBlank @Size(max = 128) String token,
                         @NotBlank @Size(min = 12, max = 72) String replacement) {}

    private final HrService hr;
    private final EmployeeService employees;
    private final TeamMemberProvisioningService teamMembers;
    private final AccountSetupService accountSetup;
    private final SessionRegistry sessions;
    private final FullFinalSettlementService settlements;

    HrController(HrService hr, EmployeeService employees, TeamMemberProvisioningService teamMembers,
                 AccountSetupService accountSetup, SessionRegistry sessions,
                 FullFinalSettlementService settlements) {
        this.hr = hr;
        this.employees = employees;
        this.teamMembers = teamMembers;
        this.accountSetup = accountSetup;
        this.sessions = sessions;
        this.settlements = settlements;
    }

    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "up");
    }

    @GetMapping("/csrf")
    ResponseEntity<Map<String, String>> csrf(@io.swagger.v3.oas.annotations.Parameter(hidden = true) CsrfToken token) {
        return ResponseEntity.ok().header("Cache-Control", "no-store")
                .body(Map.of("header", token.getHeaderName(), "token", token.getToken()));
    }

    @PostMapping("/register")
    @ResponseStatus(CREATED)
    RegistrationResult register(@Valid @RequestBody Registration input) {
        String accountId = hr.register(input.company(), input.name(), input.email(), input.password(), input.passwordConfirmation());
        return new RegistrationResult(accountId);
    }

    @PostMapping("/registration/check")
    HrService.RegistrationCheck checkRegistration(@Valid @RequestBody RegistrationCheckInput input) {
        return hr.checkRegistration(input.company(), input.email());
    }

    @GetMapping("/me")
    CurrentAccount currentAccount(Principal principal) {
        // The former-employee filter validates the retention window before this endpoint runs.
        var person = hr.sessionPerson(principal.getName());
        // These choices control navigation. The session retains its original Spring Security authorities.
        List<WorkspaceView> views = person.employmentStatus() == HrService.EmploymentStatus.OFFBOARDED ? List.of()
                : switch (person.role()) {
                    case OWNER -> List.of(WorkspaceView.PLATFORM);
                    case COMPANY_ADMIN -> List.of(WorkspaceView.COMPANY, WorkspaceView.EMPLOYEE);
                    case MANAGER -> List.of(WorkspaceView.MANAGER, WorkspaceView.EMPLOYEE);
                    case EMPLOYEE -> List.of(WorkspaceView.EMPLOYEE);
                };
        return new CurrentAccount(person, views);
    }

    private HrService.Person me(Principal principal) {
        return hr.person(principal.getName());
    }

    @PostMapping("/password")
    @ResponseStatus(NO_CONTENT)
    void changePassword(Principal principal, @Valid @RequestBody PasswordChange input, HttpServletRequest request) {
        hr.changePassword(me(principal), input.current(), input.replacement());
        request.getSession(false).invalidate();
        SecurityContextHolder.clearContext();
    }

    @PostMapping("/password/reset")
    @ResponseStatus(NO_CONTENT)
    void resetPassword(@Valid @RequestBody ResetPassword input, HttpServletRequest request) {
        var currentSession = request.getSession(false);
        accountSetup.setPasswordFromSetupLink(input.token(), input.replacement(),
                currentSession == null ? null : currentSession.getId());
    }

    @GetMapping("/companies")
    List<HrService.Company> companies() {
        return hr.companies();
    }

    @GetMapping("/people")
    List<HrService.Person> people(Principal principal) {
        return hr.people(me(principal));
    }

    @PostMapping("/people")
    @ResponseStatus(CREATED)
    CreatedTeamMember addPerson(Principal principal, @Valid @RequestBody NewPerson input) {
        HrService.Person actor = me(principal);
        var account = teamMembers.addPerson(actor, input.name(), input.email(), input.role(), input.managerId(),
                input.startDate(), input.jobTitle(), input.department(), input.departmentId(), input.teamId(), input.locationId(),
                input.monthlySalary(), input.salaryCurrency());
        return new CreatedTeamMember(account.id(), account.email(), account.setupUrl());
    }

    @PostMapping("/people/import")
    @ResponseStatus(CREATED)
    ImportResult importPeople(Principal principal, @Valid @RequestBody ImportPeople input) {
        HrService.Person actor = me(principal);
        List<HrService.BulkPerson> rows = input.people().stream().map(row -> new HrService.BulkPerson(row.name(), row.email(),
                row.role(), row.managerEmail(), row.startDate(), row.jobTitle(), row.department(), row.monthlySalary(), row.salaryCurrency())).toList();
        var accounts = teamMembers.importPeople(actor, rows);
        List<SetupLink> setupLinks = accounts.stream()
                .map(account -> new SetupLink(account.email(), account.setupUrl()))
                .toList();
        return new ImportResult(accounts.size(), setupLinks);
    }

    @PatchMapping("/people/{id}/role")
    @ResponseStatus(NO_CONTENT)
    void changeAccountRole(Principal principal, @PathVariable String id, @Valid @RequestBody RoleChange input) {
        HrService.Person target = hr.personById(me(principal), id);
        if (hr.changeAccountRole(me(principal), id, input.role(), input.replacementManagerId(), input.startDate(),
                input.jobTitle(), input.department())) {
            sessions.getAllPrincipals().stream()
                    .filter(user -> user instanceof UserDetails details && details.getUsername().equalsIgnoreCase(target.email()))
                    .flatMap(user -> sessions.getAllSessions(user, false).stream())
                    .forEach(org.springframework.security.core.session.SessionInformation::expireNow);
        }
    }

    @PatchMapping("/people/{id}/manager")
    @ResponseStatus(NO_CONTENT)
    void reassignManager(Principal principal, @PathVariable String id, @Valid @RequestBody ManagerChange input) {
        hr.reassignManager(me(principal), id, input.managerId());
    }

    @PatchMapping("/people/{id}")
    @ResponseStatus(NO_CONTENT)
    void updateEmployee(Principal principal, @PathVariable String id, @Valid @RequestBody EmployeeUpdate input) {
        hr.updateEmployee(me(principal), id, input.name(), input.email(), input.managerId(), input.startDate(),
                input.jobTitle(), input.department());
    }

    @PatchMapping("/people/{id}/lifecycle")
    @ResponseStatus(NO_CONTENT)
    @Transactional
    void changeEmployeeLifecycle(Principal principal, @PathVariable String id,
                                 @Valid @RequestBody EmployeeLifecycle input) {
        HrService.Person actor = me(principal);
        if (input.status() == HrService.EmploymentStatus.OFFBOARDED) {
            settlements.validateOffboarding(actor, id, input.effectiveDate(), input.exitReason(), input.noticePeriodDays(),
                    input.noticeDaysServed(), input.fixedTerm(), input.noticeDecision(), input.noticePayDays(), input.reason());
            hr.changeEmployeeLifecycle(actor, id, input.status(), input.effectiveDate(), input.reason(), input.returnDate());
            settlements.createDraft(actor, id, input.effectiveDate(), input.exitReason(), input.noticePeriodDays(),
                    input.noticeDaysServed(), input.fixedTerm(), input.noticeDecision(), input.noticePayDays());
        } else {
            hr.changeEmployeeLifecycle(actor, id, input.status(), input.effectiveDate(), input.reason(), input.returnDate());
        }
    }

    @PostMapping("/people/{id}/rehire")
    @ResponseStatus(CREATED)
    void rehireEmployee(Principal principal, @PathVariable String id, @Valid @RequestBody Rehire input) {
        hr.rehireEmployee(me(principal), id, input.managerId(), input.startDate(), input.jobTitle(), input.department());
    }

    @GetMapping("/audit")
    List<HrService.AuditEvent> audit(Principal principal) {
        return hr.auditEvents(me(principal));
    }

    @GetMapping("/holidays")
    List<HrService.Holiday> holidays(Principal principal) {
        return hr.holidays(me(principal));
    }

    @PostMapping("/holidays")
    @ResponseStatus(CREATED)
    void addHoliday(Principal principal, @Valid @RequestBody NewHoliday input) {
        hr.addHoliday(me(principal), input.name(), input.date());
    }

    @PatchMapping("/holidays/{id}")
    @ResponseStatus(NO_CONTENT)
    void editHoliday(Principal principal, @PathVariable String id, @Valid @RequestBody NewHoliday input) {
        hr.editHoliday(me(principal), id, input.name(), input.date());
    }

    @DeleteMapping("/holidays/{id}")
    @ResponseStatus(NO_CONTENT)
    void deleteHoliday(Principal principal, @PathVariable String id) {
        hr.deleteHoliday(me(principal), id);
    }

    @GetMapping("/leave")
    List<HrService.Leave> leave(Principal principal) {
        return hr.leave(me(principal));
    }

    @GetMapping("/leave-types")
    List<HrService.LeaveType> leaveTypes(Principal principal) {
        return hr.leaveTypes(me(principal));
    }

    @PostMapping("/leave-types")
    @ResponseStatus(CREATED)
    void addLeaveType(Principal principal, @Valid @RequestBody NewLeaveType input) {
        hr.addLeaveType(me(principal), input.name(), input.paid());
    }

    @PostMapping("/leave")
    @ResponseStatus(CREATED)
    void requestLeave(Principal principal, @Valid @RequestBody NewLeave input) {
        HrService.Person actor = me(principal);
        employees.submitLeaveRequest(actor, input.type(), input.start(), input.end());
    }

    @PostMapping("/leave/{id}/cancel")
    @ResponseStatus(NO_CONTENT)
    void cancelLeave(Principal principal, @PathVariable String id) {
        hr.cancelLeave(me(principal), id);
    }

    @GetMapping("/reviews")
    List<HrService.Leave> reviews(Principal principal) {
        return hr.reviews(me(principal));
    }

    @PatchMapping("/reviews/{id}")
    @ResponseStatus(NO_CONTENT)
    void decide(Principal principal, @PathVariable String id, @Valid @RequestBody Review input) {
        hr.decide(me(principal), id, input.status(), input.note());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> knownError(ResponseStatusException error) {
        String message = error.getReason() == null ? "This request could not be completed." : error.getReason();
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", message));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> badInput() {
        return Map.of("message", "Check the required fields, dates, email format, and length limits.");
    }
}
