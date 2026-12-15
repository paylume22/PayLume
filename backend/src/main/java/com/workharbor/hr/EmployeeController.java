package com.workharbor.hr;

import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class EmployeeController {
    record SelfProfile(@Size(max = 40) String phone, @Size(max = 254) String personalEmail,
                       @Size(max = 500) String address, @Size(max = 120) String emergencyContactName,
                       @Size(max = 40) String emergencyContactPhone) {}
    record AdminProfile(@Size(max = 40) String phone, @Size(max = 254) String personalEmail,
                        @Size(max = 500) String address, @Size(max = 120) String emergencyContactName,
                        @Size(max = 40) String emergencyContactPhone,
                        @NotNull EmployeeService.EmploymentType employmentType,
                        @Size(max = 36) String departmentId, @Size(max = 36) String teamId,
                        @Size(max = 36) String locationId, LocalDate probationEndDate) {}
    record SalaryRevisionRequest(@NotNull LocalDate effectiveFrom, @NotNull @DecimalMin("0.01") BigDecimal monthlyAmount,
                                 @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
                                 @NotBlank @Pattern(regexp = "(?i)monthly") String payFrequency,
                                 @NotBlank @Size(max = 500) String reason,
                                 @NotNull @DecimalMin("-999999999.99") BigDecimal previewedArrearsTotal,
                                 @NotNull @Size(max = 100) List<@Valid SalaryComponentRequest> components) {}
    record SalaryComponentRequest(@NotBlank @Size(max = 100) String name, @NotBlank @Size(max = 30) String componentType,
                                  @NotNull @DecimalMin("0.00") BigDecimal monthlyAmount, @Size(max = 20) String statutoryCode,
                                  Boolean countsAsWages) {}
    record OrgItemInput(@NotBlank @Size(max = 120) String name, @Size(max = 300) String detail,
                        @Size(max = 36) String managerId) {}
    record TaskInput(@NotBlank @Size(max = 160) String title, @Size(max = 500) String description,
                     LocalDate dueDate, String taskType, @Size(max = 36) String assigneeId) {}
    record TaskCompletion(@NotNull Boolean completed) {}
    record LeaveResolutionSettingsInput(@NotBlank @Pattern(regexp = "ASK_MANAGER|BLOCK") String insufficientBalanceAction) {}
    record GoalInput(@NotBlank @Size(max = 160) String title, @Size(max = 1000) String description,
                     LocalDate dueDate) {}
    record PolicyInput(@NotBlank @Size(max = 36) String leaveTypeId,
                       @NotNull @DecimalMin("0.0") BigDecimal annualAllowance,
                       @NotNull @DecimalMin("0.0") BigDecimal monthlyAccrual,
                       @NotNull @DecimalMin("0.0") BigDecimal carryoverLimit,
                       @NotNull LocalDate effectiveOn) {}
    record BalanceAdjustment(@NotBlank @Size(max = 36) String leaveTypeId,
                             @NotNull @DecimalMin("-365.0") @DecimalMax("365.0") BigDecimal days,
                             @NotBlank @Size(max = 500) String reason) {}
    record ReviewInput(@NotNull LocalDate periodStart, @NotNull LocalDate periodEnd,
                       @DecimalMin("0.0") @DecimalMax("5.0") BigDecimal rating,
                       @NotBlank @Size(max = 2000) String summary) {}
    record DevelopmentInput(@NotNull EmployeeService.DevelopmentType itemType,
                            @NotBlank @Size(max = 160) String title, @Size(max = 160) String provider,
                            LocalDate completedOn, LocalDate expiresOn, @Size(max = 1000) String notes) {}
    record OfferAcceptanceInput(@NotNull LocalDate acceptedOn) {}

    private final HrService hr;
    private final EmployeeService employees;
    private final PayrollService payroll;
    private final OfferLetterService offerLetters;

    EmployeeController(HrService hr, EmployeeService employees, PayrollService payroll, OfferLetterService offerLetters) {
        this.hr = hr;
        this.employees = employees;
        this.payroll = payroll;
        this.offerLetters = offerLetters;
    }

    private HrService.Person me(Principal principal) { return hr.person(principal.getName()); }

    @GetMapping("/organization")
    Map<String, List<EmployeeService.OrgItem>> organization(Principal principal) {
        return employees.organization(me(principal));
    }

    @PostMapping("/organization/{kind}")
    @ResponseStatus(CREATED)
    void addOrganizationItem(Principal principal, @PathVariable String kind, @Valid @RequestBody OrgItemInput input) {
        employees.addOrganizationItem(me(principal), kind, input.name(), input.detail(), input.managerId());
    }

    @PutMapping("/organization/{kind}/{id}")
    @ResponseStatus(NO_CONTENT)
    void updateOrganizationItem(Principal principal, @PathVariable String kind, @PathVariable String id,
                                @Valid @RequestBody OrgItemInput input) {
        employees.updateOrganizationItem(me(principal), kind, id, input.name(), input.detail(), input.managerId());
    }

    @DeleteMapping("/organization/{kind}/{id}")
    @ResponseStatus(NO_CONTENT)
    void deleteOrganizationItem(Principal principal, @PathVariable String kind, @PathVariable String id) {
        employees.deleteOrganizationItem(me(principal), kind, id);
    }

    @PostMapping("/people/{employeeId}/offer-letter/generate")
    @ResponseStatus(CREATED)
    EmployeeService.EmployeeDocument generateOfferLetter(Principal principal, @PathVariable String employeeId) {
        return offerLetters.generate(me(principal), employeeId);
    }

    @PostMapping("/people/{employeeId}/offer-acceptance")
    OfferLetterService.AcceptanceResult recordOfferAcceptance(Principal principal, @PathVariable String employeeId,
                                                               @Valid @RequestBody OfferAcceptanceInput input) {
        return offerLetters.recordAcceptance(me(principal), employeeId, input.acceptedOn());
    }

    @GetMapping("/employee-profile")
    EmployeeService.EmployeeProfile myProfile(Principal principal) {
        HrService.Person user = me(principal);
        return withCurrentSalary(user, employees.profile(user, user.id()));
    }

    @PatchMapping("/employee-profile")
    @ResponseStatus(NO_CONTENT)
    void updateMyProfile(Principal principal, @Valid @RequestBody SelfProfile input) {
        employees.updateSelfProfile(me(principal), new EmployeeService.ProfileUpdate(input.phone(), input.personalEmail(),
                input.address(), input.emergencyContactName(), input.emergencyContactPhone()));
    }

    @GetMapping("/people/{employeeId}/profile")
    EmployeeService.EmployeeProfile profile(Principal principal, @PathVariable String employeeId) {
        HrService.Person actor = me(principal);
        EmployeeService.EmployeeProfile profile = employees.profile(actor, employeeId);
        if (actor.role() == HrService.Role.MANAGER && !actor.id().equals(employeeId)) {
            return new EmployeeService.EmployeeProfile(profile.employeeId(), profile.name(), profile.workEmail(), profile.jobTitle(),
                    profile.managerId(), null, null, null, null, null, profile.employmentType(), profile.department(), profile.departmentId(),
                    profile.team(), profile.teamId(), profile.location(), profile.locationId(), profile.probationEndDate(),
                    null, null, null);
        }
        return withCurrentSalary(actor, profile);
    }

    @PatchMapping("/people/{employeeId}/profile")
    @ResponseStatus(NO_CONTENT)
    void updateProfile(Principal principal, @PathVariable String employeeId, @Valid @RequestBody AdminProfile input) {
        employees.updateAdminProfile(me(principal), employeeId, new EmployeeService.AdminProfileUpdate(input.phone(),
                input.personalEmail(), input.address(), input.emergencyContactName(), input.emergencyContactPhone(),
                input.employmentType(), input.departmentId(), input.teamId(), input.locationId(), input.probationEndDate()));
    }

    private EmployeeService.EmployeeProfile withCurrentSalary(HrService.Person actor, EmployeeService.EmployeeProfile profile) {
        PayrollService.SalaryCurrent current = payroll.currentSalary(actor, profile.employeeId());
        return new EmployeeService.EmployeeProfile(profile.employeeId(), profile.name(), profile.workEmail(), profile.jobTitle(),
                profile.managerId(), profile.phone(), profile.personalEmail(), profile.address(), profile.emergencyContactName(),
                profile.emergencyContactPhone(), profile.employmentType(), profile.department(), profile.departmentId(),
                profile.team(), profile.teamId(), profile.location(), profile.locationId(), profile.probationEndDate(),
                current.monthlyAmount(), current.currency(), current.payFrequency());
    }

    @GetMapping("/people/{employeeId}/salary-revisions")
    List<PayrollService.SalaryRevision> salaryRevisions(Principal principal, @PathVariable String employeeId) {
        return payroll.salaryRevisions(me(principal), employeeId);
    }

    @PostMapping("/people/{employeeId}/salary-revisions/preview")
    PayrollService.SalaryRevisionPreview previewSalaryRevision(Principal principal, @PathVariable String employeeId,
            @Valid @RequestBody SalaryRevisionRequest input) {
        return payroll.previewSalaryRevision(me(principal), employeeId, toSalaryInput(input));
    }

    @PostMapping("/people/{employeeId}/salary-revisions")
    @ResponseStatus(CREATED)
    PayrollService.SalaryRevision createSalaryRevision(Principal principal, @PathVariable String employeeId,
            @Valid @RequestBody SalaryRevisionRequest input) {
        return payroll.createSalaryRevision(me(principal), employeeId, toSalaryInput(input));
    }

    private PayrollService.SalaryRevisionInput toSalaryInput(SalaryRevisionRequest input) {
        return new PayrollService.SalaryRevisionInput(input.effectiveFrom(), input.monthlyAmount(), input.currency(),
                input.payFrequency(), input.reason(), input.previewedArrearsTotal(), input.components().stream()
                        .map(component -> new PayrollService.SalaryRevisionComponentInput(component.name(), component.componentType(),
                                component.monthlyAmount(), component.statutoryCode(), component.countsAsWages())).toList());
    }

    @GetMapping("/people/{employeeId}/tasks")
    List<EmployeeService.OnboardingTask> tasks(Principal principal, @PathVariable String employeeId) {
        return employees.tasks(me(principal), employeeId);
    }

    @GetMapping("/onboarding/my-tasks")
    List<EmployeeService.OnboardingTask> myOnboardingTasks(Principal principal) {
        return employees.myOnboardingTasks(me(principal));
    }

    @PostMapping("/people/{employeeId}/tasks")
    @ResponseStatus(CREATED)
    void addTask(Principal principal, @PathVariable String employeeId, @Valid @RequestBody TaskInput input) {
        employees.addTask(me(principal), employeeId, input.title(), input.description(), input.dueDate(),
                input.taskType(), input.assigneeId());
    }

    @PatchMapping("/people/{employeeId}/tasks/{taskId}")
    @ResponseStatus(NO_CONTENT)
    void completeTask(Principal principal, @PathVariable String employeeId, @PathVariable String taskId,
                      @Valid @RequestBody TaskCompletion input) {
        employees.completeTask(me(principal), employeeId, taskId, input.completed());
    }

    @GetMapping("/employee-documents")
    List<EmployeeService.EmployeeDocument> myDocuments(Principal principal) {
        HrService.Person user = me(principal);
        return employees.documents(user, user.id());
    }

    @PostMapping(value = "/employee-documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(CREATED)
    EmployeeService.EmployeeDocument uploadMyDocument(Principal principal,
            @RequestParam EmployeeService.DocumentCategory category, @RequestParam(required = false) LocalDate retentionUntil,
            @RequestPart("file") MultipartFile file) {
        HrService.Person user = me(principal);
        return employees.uploadDocument(user, user.id(), category, retentionUntil, file);
    }

    @GetMapping("/people/{employeeId}/documents")
    List<EmployeeService.EmployeeDocument> documents(Principal principal, @PathVariable String employeeId) {
        return employees.documents(me(principal), employeeId);
    }

    @PostMapping(value = "/people/{employeeId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(CREATED)
    EmployeeService.EmployeeDocument uploadDocument(Principal principal, @PathVariable String employeeId,
            @RequestParam EmployeeService.DocumentCategory category, @RequestParam(required = false) LocalDate retentionUntil,
            @RequestPart("file") MultipartFile file) {
        return employees.uploadDocument(me(principal), employeeId, category, retentionUntil, file);
    }

    @GetMapping("/documents/{id}")
    ResponseEntity<byte[]> downloadDocument(Principal principal, @PathVariable String id) {
        EmployeeService.StoredDocument document = employees.downloadDocument(me(principal), id);
        byte[] content = java.util.Base64.getDecoder().decode(document.contentBase64());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(document.metadata().contentType()));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(document.metadata().fileName(), StandardCharsets.UTF_8).build());
        headers.setContentLength(content.length);
        headers.setCacheControl("private, no-store");
        headers.set("X-Content-Type-Options", "nosniff");
        return ResponseEntity.ok().headers(headers).body(content);
    }

    @DeleteMapping("/documents/{id}")
    @ResponseStatus(NO_CONTENT)
    void deleteDocument(Principal principal, @PathVariable String id) { employees.deleteDocument(me(principal), id); }

    @GetMapping("/leave-policies")
    List<EmployeeService.LeavePolicy> leavePolicies(Principal principal) { return employees.leavePolicies(me(principal)); }

    @GetMapping("/leave-policies/settings")
    EmployeeService.LeaveResolutionSettings leaveResolutionSettings(Principal principal) {
        return employees.leaveResolutionSettings(me(principal));
    }

    @PutMapping("/leave-policies/settings")
    @ResponseStatus(NO_CONTENT)
    void updateLeaveResolutionSettings(Principal principal, @Valid @RequestBody LeaveResolutionSettingsInput input) {
        employees.updateLeaveResolutionSettings(me(principal), input.insufficientBalanceAction());
    }

    @PostMapping("/leave-policies")
    @ResponseStatus(NO_CONTENT)
    void saveLeavePolicy(Principal principal, @Valid @RequestBody PolicyInput input) {
        employees.saveLeavePolicy(me(principal), input.leaveTypeId(), input.annualAllowance(), input.monthlyAccrual(),
                input.carryoverLimit(), input.effectiveOn());
    }

    @GetMapping("/employee-balances")
    List<EmployeeService.LeaveBalance> myBalances(Principal principal) {
        HrService.Person user = me(principal);
        return employees.leaveBalances(user, user.id());
    }

    @GetMapping("/people/{employeeId}/balances")
    List<EmployeeService.LeaveBalance> balances(Principal principal, @PathVariable String employeeId) {
        return employees.leaveBalances(me(principal), employeeId);
    }

    @PostMapping("/people/{employeeId}/balance-adjustments")
    @ResponseStatus(CREATED)
    void adjustBalance(Principal principal, @PathVariable String employeeId, @Valid @RequestBody BalanceAdjustment input) {
        employees.adjustLeaveBalance(me(principal), employeeId, input.leaveTypeId(), input.days(), input.reason());
    }

    @GetMapping("/employee-goals")
    List<EmployeeService.Goal> myGoals(Principal principal) {
        HrService.Person user = me(principal);
        return employees.goals(user, user.id());
    }

    @PostMapping("/employee-goals")
    @ResponseStatus(CREATED)
    void addMyGoal(Principal principal, @Valid @RequestBody GoalInput input) {
        HrService.Person user = me(principal);
        employees.addGoal(user, user.id(), input.title(), input.description(), input.dueDate());
    }

    @PatchMapping("/employee-goals/{goalId}")
    @ResponseStatus(NO_CONTENT)
    void updateMyGoal(Principal principal, @PathVariable String goalId, @RequestBody Map<String, String> input) {
        HrService.Person user = me(principal);
        employees.updateGoal(user, user.id(), goalId, input.get("status"));
    }

    @GetMapping("/people/{employeeId}/goals")
    List<EmployeeService.Goal> goals(Principal principal, @PathVariable String employeeId) {
        return employees.goals(me(principal), employeeId);
    }

    @PostMapping("/people/{employeeId}/goals")
    @ResponseStatus(CREATED)
    void addGoal(Principal principal, @PathVariable String employeeId, @Valid @RequestBody GoalInput input) {
        employees.addGoal(me(principal), employeeId, input.title(), input.description(), input.dueDate());
    }

    @PatchMapping("/people/{employeeId}/goals/{goalId}")
    @ResponseStatus(NO_CONTENT)
    void updateGoal(Principal principal, @PathVariable String employeeId, @PathVariable String goalId,
                    @RequestBody Map<String, String> input) {
        employees.updateGoal(me(principal), employeeId, goalId, input.get("status"));
    }

    @GetMapping("/employee-reviews")
    List<EmployeeService.PerformanceReview> myReviews(Principal principal) {
        HrService.Person user = me(principal);
        return employees.reviews(user, user.id());
    }

    @GetMapping("/people/{employeeId}/reviews")
    List<EmployeeService.PerformanceReview> reviews(Principal principal, @PathVariable String employeeId) {
        return employees.reviews(me(principal), employeeId);
    }

    @PostMapping("/people/{employeeId}/reviews")
    @ResponseStatus(CREATED)
    void addReview(Principal principal, @PathVariable String employeeId, @Valid @RequestBody ReviewInput input) {
        employees.addReview(me(principal), employeeId, input.periodStart(), input.periodEnd(), input.rating(), input.summary());
    }

    @GetMapping("/employee-development")
    List<EmployeeService.DevelopmentItem> myDevelopment(Principal principal) {
        HrService.Person user = me(principal);
        return employees.development(user, user.id());
    }

    @PostMapping("/employee-development")
    @ResponseStatus(CREATED)
    void addMyDevelopment(Principal principal, @Valid @RequestBody DevelopmentInput input) {
        HrService.Person user = me(principal);
        employees.addDevelopment(user, user.id(), input.itemType(), input.title(), input.provider(),
                input.completedOn(), input.expiresOn(), input.notes());
    }

    @GetMapping("/people/{employeeId}/development")
    List<EmployeeService.DevelopmentItem> development(Principal principal, @PathVariable String employeeId) {
        return employees.development(me(principal), employeeId);
    }

    @PostMapping("/people/{employeeId}/development")
    @ResponseStatus(CREATED)
    void addDevelopment(Principal principal, @PathVariable String employeeId, @Valid @RequestBody DevelopmentInput input) {
        employees.addDevelopment(me(principal), employeeId, input.itemType(), input.title(), input.provider(),
                input.completedOn(), input.expiresOn(), input.notes());
    }

    @GetMapping("/employment-history")
    List<EmployeeService.EmploymentEvent> myHistory(Principal principal) {
        HrService.Person user = me(principal);
        return employees.history(user, user.id());
    }

    @GetMapping("/people/{employeeId}/history")
    List<EmployeeService.EmploymentEvent> history(Principal principal, @PathVariable String employeeId) {
        return employees.history(me(principal), employeeId);
    }

    @GetMapping("/employee-absences")
    List<EmployeeService.Absence> myAbsences(Principal principal) {
        HrService.Person user = me(principal);
        return employees.absences(user, user.id());
    }

    @GetMapping("/people/{employeeId}/absences")
    List<EmployeeService.Absence> absences(Principal principal, @PathVariable String employeeId) {
        return employees.absences(me(principal), employeeId);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> knownError(ResponseStatusException error) {
        String message = error.getReason() == null ? "This request could not be completed." : error.getReason();
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", message));
    }
}
