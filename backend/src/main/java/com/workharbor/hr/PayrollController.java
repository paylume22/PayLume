package com.workharbor.hr;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.List;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class PayrollController {
    record AttendanceRequest(@NotNull LocalDate workDate, LocalTime checkIn, LocalTime checkOut,
                             String status, @Size(max = 500) String note) {}
    record AttendanceBatchEntry(@NotNull @Size(max = 36) String employeeId,
                                @NotNull @Pattern(regexp = "PRESENT|ABSENT|HALF_DAY|ON_PAID_LEAVE|ON_UNPAID_LEAVE|HOLIDAY|WEEKLY_OFF") String status,
                                LocalTime checkIn, LocalTime checkOut, @Size(max = 500) String note) {}
    record AttendanceBatchRequest(@NotNull LocalDate workDate,
                                  @NotNull @Size(min = 1, max = 500) List<@Valid AttendanceBatchEntry> records) {}
    record WeeklyOffSettingsRequest(@NotNull List<@Pattern(regexp = "MONDAY|TUESDAY|WEDNESDAY|THURSDAY|FRIDAY|SATURDAY|SUNDAY") String> weeklyOffDays) {}
    record ReopenAttendanceRequest(@Size(max = 500) String reason) {}
    record SettingsRequest(@Size(max = 160) String legalName, String stateCode, String currency,
                           @NotNull @DecimalMin("0.01") BigDecimal lopDayDivisor, Boolean ptEnabled,
                           @NotNull @DecimalMin("0.0") BigDecimal ptSalaryThreshold,
                           @NotNull @DecimalMin("0.0") BigDecimal ptMonthlyAmount,
                           @NotNull @DecimalMin("0.0") BigDecimal ptFebruaryAmount, Boolean lwfEnabled,
                           @NotNull @DecimalMin("0.0") BigDecimal lwfEmployeeAmount,
                           @NotNull @DecimalMin("0.0") BigDecimal lwfEmployerAmount, Integer lwfDeductionMonth,
                           @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal employeeDeductionWarningPercent,
                           String statutoryRoundingMode, @Size(max = 10) String companyPan, @Size(max = 10) String companyTan,
                           @Size(max = 500) String registeredAddress, @Size(max = 40) String pfEstablishmentCode,
                           @Size(max = 40) String esiCode, Boolean ownerSalaryEnabled,
                           LocalDate ownerSalaryStartDate, String leaveEncashmentBasis,
                           @Min(0) @Max(365) Integer formerEmployeeReadOnlyDays, Boolean esiEnabled,
                           @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal esiEmployeeRate,
                           @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal esiEmployerRate,
                           @NotNull @DecimalMin("1.0") BigDecimal esiWageCeiling,
                           @NotNull @DecimalMin("1.0") BigDecimal esiDisabledPersonCeiling,
                           @NotNull @DecimalMin("0.0") BigDecimal esiDailyWageExemption,
                           Boolean pfEnabled,
                           @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal pfEmployeeRate,
                           @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal pfEmployerRate,
                           @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal pfEpsRate,
                           @DecimalMin("1.0") BigDecimal pfWageCeiling,
                           @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal pfEdliRate,
                           @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal pfAdminRate,
                           @Size(max = 500) String statutoryChangeReason) {
        PayrollService.SettingsInput toInput() {
            return new PayrollService.SettingsInput(legalName, stateCode, currency, lopDayDivisor, ptEnabled,
                    ptSalaryThreshold, ptMonthlyAmount, ptFebruaryAmount, lwfEnabled, lwfEmployeeAmount,
                    lwfEmployerAmount, lwfDeductionMonth, employeeDeductionWarningPercent, statutoryRoundingMode,
                    companyPan, companyTan, registeredAddress, pfEstablishmentCode, esiCode,
                    ownerSalaryEnabled, ownerSalaryStartDate, leaveEncashmentBasis, formerEmployeeReadOnlyDays,
                    esiEnabled, esiEmployeeRate, esiEmployerRate, esiWageCeiling, esiDisabledPersonCeiling, esiDailyWageExemption,
                    pfEnabled, pfEmployeeRate, pfEmployerRate, pfEpsRate, pfWageCeiling, pfEdliRate, pfAdminRate,
                    statutoryChangeReason);
        }
    }
    record ComponentRequest(@Size(max = 100) String name, String componentType,
                            @NotNull @DecimalMin("0.0") BigDecimal monthlyAmount,
                            @Size(max = 20) String statutoryCode, Boolean countsAsWages) {}
    record WageClassificationRequest(@NotNull Boolean countsAsWages) {}
    record AdjustmentRequest(@NotNull @DecimalMin("0.0") BigDecimal variableEarnings,
                             @NotNull @DecimalMin("0.0") BigDecimal lopDays,
                             @NotNull @DecimalMin("0.0") BigDecimal taxWithheld,
                             @NotNull @DecimalMin("0.0") BigDecimal otherDeductions,
                             @Size(max = 500) String notes) {}
    record NamedAdjustmentRequest(String originalRunId, String lineType, @Size(max = 120) String name,
                                  @NotNull BigDecimal amount, @Size(max = 500) String reason) {}
    record ReopenPayrollRunRequest(@Size(max = 500) String reason) {}
    record GratuityCalculationRequest(@NotNull @Size(max = 36) String employeeId,
                                     @NotNull LocalDate lastWorkingDay, Boolean fixedTerm) {}
    record LeaveEncashmentRequest(@NotNull Boolean encashable) {}
    record SettlementLineRequest(@NotNull @Pattern(regexp = "EARNING|DEDUCTION") String lineType,
                                 @NotNull @Size(max = 120) String name,
                                 @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
                                 @NotNull @Size(max = 500) String reason) {}
    record SettlementLineEditRequest(@NotNull @Size(max = 120) String name,
                                     @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
                                     @NotNull @Size(max = 500) String reason) {}
    record AdvanceRequest(@NotNull @Size(max = 36) String employeeId,
                          @NotNull @Pattern(regexp = "ADVANCE|LOAN") String type,
                          @NotNull @Size(max = 120) String name,
                          @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
                          @NotNull @Pattern(regexp = "\\d{4}-\\d{2}") String firstRecoveryMonth,
                          @NotNull @Min(1) @Max(120) Integer installments) {}
    record BonusRequest(@NotNull @Size(max = 36) String employeeId, @Min(2020) @Max(2100) int periodYear,
                        @Min(1) @Max(12) int periodMonth, @NotNull @Size(max = 120) String name,
                        @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
                        @NotNull @Size(max = 500) String reason) {}
    record MinimumWageRequest(@NotNull @DecimalMin(value = "0.01") BigDecimal minimumMonthlyWage) {}

    private final PayrollService payroll;
    private final PayrollStatutoryService statutory;
    private final HrService hr;
    private final CompanyWorkScheduleService workSchedules;
    private final PayrollDeductionRulesService deductionRules;
    private final FullFinalSettlementService settlements;
    private final PayrollExtrasService payrollExtras;
    private final EmployeeMinimumWageService minimumWages;

    PayrollController(PayrollService payroll, PayrollStatutoryService statutory, HrService hr, CompanyWorkScheduleService workSchedules,
                      PayrollDeductionRulesService deductionRules, FullFinalSettlementService settlements,
                      PayrollExtrasService payrollExtras, EmployeeMinimumWageService minimumWages) {
        this.payroll = payroll;
        this.statutory = statutory;
        this.hr = hr;
        this.workSchedules = workSchedules;
        this.deductionRules = deductionRules;
        this.settlements = settlements;
        this.payrollExtras = payrollExtras;
        this.minimumWages = minimumWages;
    }

    private HrService.Person me(Principal principal) { return hr.person(principal.getName()); }

    @GetMapping("/attendance/settings")
    CompanyWorkScheduleService.Settings weeklyOffSettings(Principal principal) {
        return workSchedules.settings(me(principal));
    }

    @PutMapping("/attendance/settings")
    CompanyWorkScheduleService.Settings updateWeeklyOffSettings(Principal principal,
            @Valid @RequestBody WeeklyOffSettingsRequest input) {
        return workSchedules.update(me(principal), input.weeklyOffDays());
    }

    @GetMapping("/attendance")
    List<PayrollService.AttendanceRecord> attendance(Principal principal,
            @RequestParam(defaultValue = "2026") int year, @RequestParam(defaultValue = "1") int month,
            @RequestParam(defaultValue = "false") boolean selfOnly) {
        return payroll.attendance(me(principal), year, month, selfOnly);
    }

    @GetMapping("/attendance/month")
    PayrollService.AttendanceMonth attendanceMonth(Principal principal, @RequestParam int year, @RequestParam int month) {
        return payroll.attendanceMonth(me(principal), year, month);
    }

    @GetMapping("/attendance/history")
    List<PayrollService.AttendanceEdit> attendanceHistory(Principal principal, @RequestParam int year, @RequestParam int month,
            @RequestParam(defaultValue = "false") boolean selfOnly) {
        return payroll.attendanceHistory(me(principal), year, month, selfOnly);
    }

    @GetMapping("/attendance/readiness")
    PayrollService.AttendanceReadiness attendanceTeamReadiness(Principal principal, @RequestParam int year, @RequestParam int month) {
        return payroll.attendanceTeamReadiness(me(principal), year, month);
    }

    @PostMapping("/attendance/confirm")
    PayrollService.AttendanceMonth confirmAttendance(Principal principal, @RequestParam int year, @RequestParam int month) {
        return payroll.confirmAttendance(me(principal), year, month);
    }

    @PostMapping("/attendance/reopen")
    PayrollService.AttendanceMonth reopenAttendance(Principal principal, @RequestParam int year, @RequestParam int month,
            @Valid @RequestBody ReopenAttendanceRequest request) {
        return payroll.reopenAttendance(me(principal), year, month, request.reason());
    }

    @PutMapping("/attendance/my")
    PayrollService.AttendanceRecord saveMyAttendance(Principal principal, @Valid @RequestBody AttendanceRequest input) {
        HrService.Person actor = me(principal);
        return payroll.saveAttendance(actor, actor.id(), new PayrollService.AttendanceInput(input.workDate(), input.checkIn(), input.checkOut(), input.status(), input.note()));
    }

    @PutMapping("/people/{employeeId}/attendance")
    PayrollService.AttendanceRecord saveAttendance(Principal principal, @PathVariable String employeeId,
                                                    @Valid @RequestBody AttendanceRequest input) {
        return payroll.saveAttendance(me(principal), employeeId, new PayrollService.AttendanceInput(input.workDate(), input.checkIn(), input.checkOut(), input.status(), input.note()));
    }

    @PostMapping("/attendance/batch")
    List<PayrollService.AttendanceRecord> saveAttendanceBatch(Principal principal,
            @Valid @RequestBody AttendanceBatchRequest input) {
        return payroll.saveAttendanceBatch(me(principal), input.workDate(), input.records().stream()
                .map(row -> new PayrollService.AttendanceBatchEntry(row.employeeId(), row.status(), row.checkIn(), row.checkOut(), row.note()))
                .toList());
    }

    @GetMapping("/people/{employeeId}/pay-components")
    List<PayrollService.PayComponent> components(Principal principal, @PathVariable String employeeId) {
        return payroll.components(me(principal), employeeId);
    }

    @PostMapping("/people/{employeeId}/pay-components")
    @ResponseStatus(HttpStatus.CREATED)
    PayrollService.PayComponent addComponent(Principal principal, @PathVariable String employeeId,
            @Valid @RequestBody ComponentRequest input) {
        return payroll.addComponent(me(principal), employeeId,
                new PayrollService.PayComponentInput(input.name(), input.componentType(), input.monthlyAmount(), input.statutoryCode(), input.countsAsWages()));
    }

    @PatchMapping("/pay-components/{componentId}/wage-classification")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void updateComponentWageClassification(Principal principal, @PathVariable String componentId,
            @Valid @RequestBody WageClassificationRequest input) {
        payroll.updateComponentWageClassification(me(principal), componentId, input.countsAsWages());
    }

    @DeleteMapping("/pay-components/{componentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeComponent(Principal principal, @PathVariable String componentId) { payroll.removeComponent(me(principal), componentId); }

    @GetMapping("/payroll/settings")
    PayrollService.Settings settings(Principal principal) { return payroll.settings(me(principal)); }

    @PutMapping("/payroll/settings")
    PayrollService.Settings updateSettings(Principal principal, @Valid @RequestBody SettingsRequest input) {
        return payroll.updateSettings(me(principal), input.toInput());
    }

    @GetMapping("/payroll/settlements")
    List<FullFinalSettlementService.Settlement> settlements(Principal principal) { return settlements.list(me(principal)); }

    @GetMapping("/payroll/my-settlements")
    List<FullFinalSettlementService.Settlement> mySettlements(Principal principal) {
        return settlements.myPaidSettlements(hr.sessionPerson(principal.getName()));
    }

    @GetMapping("/payroll/gratuity/config")
    FullFinalSettlementService.GratuityConfig gratuityConfig(Principal principal) { return settlements.gratuityConfig(me(principal)); }

    @PostMapping("/payroll/gratuity/calculate")
    FullFinalSettlementService.GratuityResult calculateGratuity(Principal principal,
            @Valid @RequestBody GratuityCalculationRequest input) {
        return settlements.calculateGratuity(me(principal), input.employeeId(), input.lastWorkingDay(), Boolean.TRUE.equals(input.fixedTerm()));
    }

    @GetMapping("/payroll/leave-encashment")
    List<FullFinalSettlementService.EncashmentSetting> leaveEncashmentSettings(Principal principal) {
        return settlements.encashmentSettings(me(principal));
    }

    @PutMapping("/payroll/leave-encashment/{leaveTypeId}")
    FullFinalSettlementService.EncashmentSetting updateLeaveEncashment(Principal principal,
            @PathVariable String leaveTypeId, @Valid @RequestBody LeaveEncashmentRequest input) {
        return settlements.setEncashable(me(principal), leaveTypeId, input.encashable());
    }

    @PostMapping("/payroll/settlements/{settlementId}/lines")
    @ResponseStatus(HttpStatus.CREATED)
    FullFinalSettlementService.Settlement addSettlementLine(Principal principal, @PathVariable String settlementId,
            @Valid @RequestBody SettlementLineRequest input) {
        return settlements.addLine(me(principal), settlementId,
                new FullFinalSettlementService.LineInput(input.lineType(), input.name(), input.amount(), input.reason()));
    }

    @DeleteMapping("/payroll/settlements/{settlementId}/lines/{lineId}")
    FullFinalSettlementService.Settlement removeSettlementLine(Principal principal, @PathVariable String settlementId,
            @PathVariable String lineId) { return settlements.removeLine(me(principal), settlementId, lineId); }

    @PatchMapping("/payroll/settlements/{settlementId}/lines/{lineId}")
    FullFinalSettlementService.Settlement editSettlementLine(Principal principal, @PathVariable String settlementId,
            @PathVariable String lineId, @Valid @RequestBody SettlementLineEditRequest input) {
        return settlements.editLine(me(principal), settlementId, lineId,
                new FullFinalSettlementService.LineEditInput(input.name(), input.amount(), input.reason()));
    }

    @GetMapping("/payroll/advances")
    List<PayrollExtrasService.AdvanceView> advances(Principal principal) { return payrollExtras.listAdvances(me(principal)); }

    @PostMapping("/payroll/advances")
    @ResponseStatus(HttpStatus.CREATED)
    PayrollExtrasService.AdvanceView createAdvance(Principal principal, @Valid @RequestBody AdvanceRequest input) {
        return payrollExtras.createAdvance(me(principal), new PayrollExtrasService.AdvanceInput(input.employeeId(), input.type(),
                input.name(), input.amount(), input.firstRecoveryMonth(), input.installments()));
    }

    @GetMapping("/payroll/bonuses")
    List<PayrollExtrasService.BonusView> bonuses(Principal principal) { return payrollExtras.listBonuses(me(principal)); }

    @PostMapping("/payroll/bonuses")
    @ResponseStatus(HttpStatus.CREATED)
    PayrollExtrasService.BonusView createBonus(Principal principal, @Valid @RequestBody BonusRequest input) {
        return payrollExtras.createBonus(me(principal), new PayrollExtrasService.BonusInput(input.employeeId(), input.periodYear(),
                input.periodMonth(), input.name(), input.amount(), input.reason()));
    }

    @DeleteMapping("/payroll/bonuses/{bonusId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeBonus(Principal principal, @PathVariable String bonusId) { payrollExtras.removePendingBonus(me(principal), bonusId); }

    @GetMapping("/payroll/minimum-wages")
    List<EmployeeMinimumWageService.SettingView> minimumWageSettings(Principal principal) { return minimumWages.list(me(principal)); }

    @PutMapping("/payroll/minimum-wages/{employeeId}")
    EmployeeMinimumWageService.SettingView updateMinimumWage(Principal principal, @PathVariable String employeeId,
            @Valid @RequestBody MinimumWageRequest input) {
        return minimumWages.update(me(principal), employeeId, new EmployeeMinimumWageService.SettingInput(input.minimumMonthlyWage()));
    }

    @PostMapping("/payroll/settlements/{settlementId}/approve")
    FullFinalSettlementService.Settlement approveSettlement(Principal principal, @PathVariable String settlementId) {
        return settlements.approve(me(principal), settlementId);
    }

    @PostMapping("/payroll/settlements/{settlementId}/paid")
    FullFinalSettlementService.Settlement markSettlementPaid(Principal principal, @PathVariable String settlementId) {
        return settlements.markPaid(me(principal), settlementId);
    }

    @GetMapping("/payroll/rules")
    List<PayrollDeductionRulesService.RuleView> rules(Principal principal) { return deductionRules.list(me(principal)); }

    @GetMapping("/payroll/rule-presets")
    PayrollDeductionRulesService.Presets rulePresets(Principal principal) { return deductionRules.presets(me(principal)); }

    @PostMapping("/payroll/rules")
    @ResponseStatus(HttpStatus.CREATED)
    PayrollDeductionRulesService.RuleView createRule(Principal principal,
            @RequestBody PayrollDeductionRulesService.RuleInput input) { return deductionRules.create(me(principal), input); }

    @PutMapping("/payroll/rules/{ruleId}")
    PayrollDeductionRulesService.RuleView updateRule(Principal principal, @PathVariable String ruleId,
            @RequestBody PayrollDeductionRulesService.RuleInput input) { return deductionRules.update(me(principal), ruleId, input); }

    @PatchMapping("/payroll/rules/{ruleId}/active")
    PayrollDeductionRulesService.RuleView setRuleActive(Principal principal, @PathVariable String ruleId,
            @RequestBody PayrollDeductionRulesService.ActiveInput input) { return deductionRules.setActive(me(principal), ruleId, input); }

    @PutMapping("/payroll/rules/{ruleId}/assignments/{employeeId}")
    PayrollDeductionRulesService.RuleView setRuleAssignment(Principal principal, @PathVariable String ruleId,
            @PathVariable String employeeId, @RequestBody PayrollDeductionRulesService.AssignmentInput input) {
        return deductionRules.setAssignment(me(principal), ruleId, employeeId, input);
    }

    @GetMapping("/payroll/runs")
    List<PayrollService.PayrollRun> runs(Principal principal) { return payroll.runs(me(principal)); }

    @GetMapping("/payroll/attendance-readiness")
    PayrollService.PayrollDraftReadiness attendanceReadiness(Principal principal, @RequestParam int year, @RequestParam int month) {
        return payroll.payrollDraftReadiness(me(principal), year, month);
    }

    @PostMapping("/payroll/runs")
    @ResponseStatus(HttpStatus.CREATED)
    PayrollService.PayrollRun createRun(Principal principal, @RequestBody RunRequest input) {
        return payroll.createRun(me(principal), input.year(), input.month(), Boolean.TRUE.equals(input.acknowledgeUnconfirmedAttendance()));
    }

    record RunRequest(int year, int month, Boolean acknowledgeUnconfirmedAttendance) {}

    @GetMapping("/payroll/runs/{runId}/items")
    List<PayrollService.PayrollItem> items(Principal principal, @PathVariable String runId) {
        return payroll.runItems(me(principal), runId);
    }

    @GetMapping("/payroll/runs/{runId}/statutory-report.csv")
    ResponseEntity<byte[]> statutoryReport(Principal principal, @PathVariable String runId, @RequestParam String type) {
        PayrollStatutoryService.ExportFile file = statutory.report(me(principal), runId, type);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.filename() + "\"")
                .body(file.content());
    }

    @PatchMapping("/payroll/runs/{runId}/items/{employeeId}")
    PayrollService.PayrollItem adjust(Principal principal, @PathVariable String runId, @PathVariable String employeeId,
            @Valid @RequestBody AdjustmentRequest input) {
        return payroll.adjustItem(me(principal), runId, employeeId,
                new PayrollService.PayrollAdjustment(input.variableEarnings(), input.lopDays(), input.taxWithheld(), input.otherDeductions(), input.notes()));
    }

    @PostMapping("/payroll/runs/{runId}/items/{employeeId}/adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    PayrollService.PayrollItem addAdjustment(Principal principal, @PathVariable String runId,
            @PathVariable String employeeId, @Valid @RequestBody NamedAdjustmentRequest input) {
        return payroll.addAdjustment(me(principal), runId, employeeId,
                new PayrollService.AdjustmentInput(input.originalRunId(), input.lineType(), input.name(), input.amount(), input.reason()));
    }

    @PatchMapping("/payroll/runs/{runId}/items/{employeeId}/rule-lines/{lineId}")
    PayrollService.PayrollItem adjustRuleLine(Principal principal, @PathVariable String runId,
            @PathVariable String employeeId, @PathVariable String lineId,
            @RequestBody PayrollDeductionRulesService.LineInput input) {
        return payroll.adjustRuleLine(me(principal), runId, employeeId, lineId, input);
    }

    @PostMapping("/payroll/runs/{runId}/approve")
    PayrollService.PayrollRun approve(Principal principal, @PathVariable String runId) { return payroll.approve(me(principal), runId); }

    @PostMapping("/payroll/runs/{runId}/recalculate")
    PayrollService.PayrollRun recalculate(Principal principal, @PathVariable String runId) { return payroll.recalculateRun(me(principal), runId); }

    @PostMapping("/payroll/runs/{runId}/paid")
    PayrollService.PayrollRun markPaid(Principal principal, @PathVariable String runId) { return payroll.markPaid(me(principal), runId); }

    @PostMapping("/payroll/runs/{runId}/reopen")
    PayrollService.PayrollRun reopenPaidRun(Principal principal, @PathVariable String runId,
            @Valid @RequestBody ReopenPayrollRunRequest input) {
        return payroll.reopenPaidRun(me(principal), runId, input.reason());
    }

    @GetMapping("/payroll/my-payslips")
    List<PayrollService.Payslip> payslips(Principal principal,
            @RequestParam(defaultValue = "false") boolean includeSuperseded) {
        return payroll.myPayslips(hr.sessionPerson(principal.getName()), includeSuperseded);
    }

    @GetMapping("/payroll/payslips/{itemId}")
    PayrollService.Payslip payslip(Principal principal, @PathVariable String itemId) {
        return payroll.payslip(hr.sessionPerson(principal.getName()), itemId);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ResponseEntity<Map<String, String>> concurrentPayrollEdit(OptimisticLockingFailureException error) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "Another payroll edit was saved first. Refresh the payroll run and retry your change."));
    }
}
