package com.workharbor.hr;

import com.workharbor.hr.entity.CompanyAuditEventEntity;
import com.workharbor.hr.entity.FullFinalSettlementEntity;
import com.workharbor.hr.entity.FullFinalSettlementLineEntity;
import com.workharbor.hr.entity.LeaveEncashmentSettingEntity;
import com.workharbor.hr.entity.PayrollSettingsEntity;
import com.workharbor.hr.repository.AccountRepository;
import com.workharbor.hr.repository.CompanyAuditEventRepository;
import com.workharbor.hr.repository.FullFinalSettlementLineRepository;
import com.workharbor.hr.repository.FullFinalSettlementRepository;
import com.workharbor.hr.repository.LeaveEncashmentSettingRepository;
import com.workharbor.hr.repository.PayrollSettingsRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Period;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class FullFinalSettlementService {
    record SettlementLine(String id, String lineType, String name, BigDecimal amount,
                          String reason, OffsetDateTime createdAt, String sourceAdvanceId) {}
    record Settlement(String id, String employeeId, String employeeName, String legalName, LocalDate employmentStartDate,
                      LocalDate lastWorkingDay, String exitReason, int noticePeriodDays, int noticeDaysServed,
                      String noticeDecision, int noticePayDays, boolean fixedTerm, String status,
                      String currency, int workedCalendarDays, BigDecimal salaryWorkedAmount,
                      BigDecimal salaryLopDays, BigDecimal salaryLopDeduction, BigDecimal salaryPayable,
                      String leaveEncashmentBasis, BigDecimal leaveEncashmentDays, BigDecimal leaveEncashmentRate,
                      BigDecimal leaveEncashmentAmount, BigDecimal gratuityWageBase, int gratuityServiceYears,
                      BigDecimal gratuityAmount, String gratuityNote, BigDecimal netAmount,
                      List<SettlementLine> lines, OffsetDateTime createdAt, OffsetDateTime approvedAt,
                      OffsetDateTime paidAt) {}
    record GratuityConfig(int minimumCompanyEmployees, int regularMinimumServiceYears,
                          int fixedTermMinimumServiceYears, int roundUpAfterMonths,
                          BigDecimal maximumBenefitInr, String wageBase, String note) {}
    record GratuityResult(String employeeId, String employeeName, LocalDate employmentStartDate,
                          LocalDate lastWorkingDay, boolean fixedTerm, long companyEmployeeCount,
                          int completedServiceYears, int requiredServiceYears, BigDecimal monthlyStatutoryWages,
                          BigDecimal uncappedGratuity, BigDecimal capInr, BigDecimal gratuity,
                          boolean eligible, String note, String currency) {}
    record EncashmentSetting(String leaveTypeId, String name, boolean paid, boolean encashable) {}
    record LineInput(String lineType, String name, BigDecimal amount, String reason) {}
    record LineEditInput(String name, BigDecimal amount, String reason) {}

    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final FullFinalSettlementRepository settlements;
    private final FullFinalSettlementLineRepository lines;
    private final LeaveEncashmentSettingRepository encashmentSettings;
    private final AccountRepository accounts;
    private final PayrollSettingsRepository payrollSettings;
    private final CompanyAuditEventRepository auditEvents;
    private final PayrollService payroll;
    private final EmployeeService employees;
    private final HrService hr;
    private final GratuityRules gratuityRules;
    private final PayrollExtrasService payrollExtras;
    private final PayrollNotifications notifications;

    FullFinalSettlementService(FullFinalSettlementRepository settlements,
                               FullFinalSettlementLineRepository lines,
                               LeaveEncashmentSettingRepository encashmentSettings,
                               AccountRepository accounts, PayrollSettingsRepository payrollSettings,
                               CompanyAuditEventRepository auditEvents, PayrollService payroll,
                               EmployeeService employees, HrService hr, GratuityRules gratuityRules,
                               PayrollExtrasService payrollExtras, PayrollNotifications notifications) {
        this.settlements = settlements;
        this.lines = lines;
        this.encashmentSettings = encashmentSettings;
        this.accounts = accounts;
        this.payrollSettings = payrollSettings;
        this.auditEvents = auditEvents;
        this.payroll = payroll;
        this.employees = employees;
        this.hr = hr;
        this.gratuityRules = gratuityRules;
        this.payrollExtras = payrollExtras;
        this.notifications = notifications;
    }

    @Transactional
    List<Settlement> list(HrService.Person actor) {
        requireOwner(actor);
        return settlements.findAllByCompanyIdOrderByCreatedAtDesc(actor.companyId()).stream().map(this::view).toList();
    }

    @Transactional
    List<Settlement> myPaidSettlements(HrService.Person actor) {
        if (actor.companyId() == null) return List.of();
        return settlements.findAllByCompanyIdAndEmployeeIdAndStatusOrderByLastWorkingDayDesc(
                actor.companyId(), actor.id(), "PAID").stream().map(this::view).toList();
    }

    Settlement paidPayslip(HrService.Person actor, String id) {
        var settlement = actor.role() == HrService.Role.COMPANY_ADMIN
                ? settlements.findByIdAndCompanyId(id, actor.companyId()).filter(item -> "PAID".equals(item.getStatus()))
                : settlements.findByIdAndCompanyIdAndEmployeeIdAndStatus(id, actor.companyId(), actor.id(), "PAID");
        return settlement.map(this::view).orElseThrow(() -> notFound("Final settlement payslip not found."));
    }

    @Transactional
    Settlement createDraft(HrService.Person actor, String employeeId, LocalDate lastWorkingDay,
                           String exitReason, Integer noticePeriodDays, Integer noticeDaysServed,
                           Boolean fixedTerm, String noticeDecision, Integer noticePayDays) {
        requireOwner(actor);
        payroll.settings(actor);
        var employee = accounts.findByIdAndCompanyId(employeeId, actor.companyId())
                .orElseThrow(() -> notFound("Employee not found."));
        if (!"EMPLOYEE".equals(employee.getRole()) || !"OFFBOARDED".equals(employee.getEmploymentStatus()))
            throw badRequest("A settlement can be created after the employee is offboarded.");
        if (lastWorkingDay == null || !lastWorkingDay.equals(employee.getEndDate()))
            throw badRequest("The settlement last working day must match the recorded offboarding date.");
        LocalDate startDate = employee.getStartDate();
        if (startDate == null) throw badRequest("Set the employee’s start date before preparing a final settlement.");
        if (settlements.findByCompanyIdAndEmployeeIdAndLastWorkingDay(actor.companyId(), employeeId, lastWorkingDay).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A final settlement already exists for this employment end date.");
        int noticeDays = nonNegative(noticePeriodDays, "Notice period days");
        int servedDays = nonNegative(noticeDaysServed, "Notice days served");
        int noticePay = nonNegative(noticePayDays, "Notice pay days");
        if (servedDays > noticeDays) throw badRequest("Notice days served cannot exceed the required notice period.");
        String action = noticeDecision == null ? "WAIVE" : noticeDecision.strip().toUpperCase(Locale.ROOT);
        if (!List.of("RECOVER", "WAIVE").contains(action)) throw badRequest("Choose whether to recover or waive the notice shortfall.");
        String reason = exitReason == null ? "OTHER" : exitReason.strip().toUpperCase(Locale.ROOT);
        if (!List.of("RESIGNATION", "TERMINATION", "END_OF_CONTRACT", "OTHER").contains(reason))
            throw badRequest("Choose a valid exit reason.");

        PayrollService.SettlementPayBasis payBasis = payroll.settlementPayBasis(actor.companyId(), employeeId, lastWorkingDay);
        PayrollSettingsEntity config = payrollSettings.findById(actor.companyId())
                .orElseThrow(() -> notFound("Payroll settings not found."));
        String encashmentBasis = config.getLeaveEncashmentBasis() == null ? "BASIC" : config.getLeaveEncashmentBasis();
        Map<String, Boolean> encashable = encashmentSettings.findAllByCompanyId(actor.companyId()).stream()
                .collect(Collectors.toMap(LeaveEncashmentSettingEntity::getLeaveTypeId,
                        row -> Boolean.TRUE.equals(row.getEncashable()), (first, second) -> second));
        Map<String, Boolean> paidLeaveTypes = hr.leaveTypes(actor).stream()
                .collect(Collectors.toMap(HrService.LeaveType::id, HrService.LeaveType::paid, (first, second) -> second));
        BigDecimal encashDays = employees.leaveBalances(actor, employeeId, lastWorkingDay).stream()
                .filter(balance -> Boolean.TRUE.equals(encashable.get(balance.leaveTypeId())))
                .filter(balance -> Boolean.TRUE.equals(paidLeaveTypes.get(balance.leaveTypeId())))
                .map(EmployeeService.LeaveBalance::available).filter(value -> value != null && value.signum() > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal encashBasisMonthly = "BASIC".equals(encashmentBasis) ? payBasis.monthlyBasic() : payBasis.monthlyGross();
        BigDecimal encashRate = money(encashBasisMonthly.divide(payBasis.lopDayDivisor(), 8, RoundingMode.HALF_UP));
        BigDecimal encashAmount = money(encashDays.multiply(encashRate));
        GratuityResult gratuity = calculate(employee, lastWorkingDay, Boolean.TRUE.equals(fixedTerm),
                payBasis.monthlyStatutoryWages(), payBasis.currency());

        FullFinalSettlementEntity settlement = new FullFinalSettlementEntity();
        settlement.setId(id()); settlement.setCompanyId(actor.companyId()); settlement.setEmployeeId(employeeId);
        settlement.setLastWorkingDay(lastWorkingDay); settlement.setEmploymentStartDate(startDate); settlement.setExitReason(reason);
        settlement.setNoticePeriodDays(noticeDays); settlement.setNoticeDaysServed(servedDays); settlement.setNoticeDecision(action);
        settlement.setNoticePayDays(noticePay); settlement.setFixedTerm(Boolean.TRUE.equals(fixedTerm)); settlement.setStatus("DRAFT");
        settlement.setCurrency(payBasis.currency()); settlement.setWorkedCalendarDays(payBasis.workedCalendarDays());
        settlement.setSalaryWorkedAmount(payBasis.salaryWorkedAmount()); settlement.setSalaryLopDays(payBasis.lopDays());
        settlement.setSalaryLopDeduction(payBasis.lopDeduction()); settlement.setSalaryPayable(payBasis.salaryPayable());
        settlement.setLeaveEncashmentBasis(encashmentBasis); settlement.setLeaveEncashmentDays(money(encashDays));
        settlement.setLeaveEncashmentRate(encashRate); settlement.setLeaveEncashmentAmount(encashAmount);
        settlement.setGratuityWageBase(payBasis.monthlyStatutoryWages()); settlement.setGratuityServiceYears(gratuity.completedServiceYears());
        settlement.setGratuityAmount(gratuity.gratuity()); settlement.setGratuityNote(gratuity.note());
        settlement.setCreatedBy(actor.id()); settlement.setCreatedAt(OffsetDateTime.now()); settlement.setUpdatedAt(OffsetDateTime.now());
        settlements.save(settlement);
        int noticeShortfall = Math.max(0, noticeDays - servedDays);
        BigDecimal dailyNoticeRate = money(payBasis.monthlyGross().divide(payBasis.lopDayDivisor(), 8, RoundingMode.HALF_UP));
        if ("RECOVER".equals(action) && noticeShortfall > 0)
            saveLine(actor, settlement, "DEDUCTION", "Notice period shortfall recovery",
                    money(dailyNoticeRate.multiply(BigDecimal.valueOf(noticeShortfall))),
                    "Owner selected recovery for " + noticeShortfall + " unserved notice day(s).");
        if (noticePay > 0)
            saveLine(actor, settlement, "EARNING", "Notice pay",
                    money(dailyNoticeRate.multiply(BigDecimal.valueOf(noticePay))), "Company notice pay for " + noticePay + " day(s).");
        for (PayrollExtrasService.SettlementRecovery recovery : payrollExtras.outstandingRecoveries(actor.companyId(), employeeId))
            saveLine(actor, settlement, "DEDUCTION", recovery.name(), recovery.amount(), recovery.reason(), recovery.advanceId());
        recalculateTotal(settlement);
        settlements.save(settlement);
        audit(actor, HrService.AuditAction.FULL_FINAL_SETTLEMENT_CREATED, settlement,
                "Draft created for " + employee.getName() + "; last working day=" + lastWorkingDay + ".");
        return view(settlement);
    }

    @Transactional(readOnly = true)
    void validateOffboarding(HrService.Person actor, String employeeId, LocalDate lastWorkingDay,
                             String exitReason, Integer noticePeriodDays, Integer noticeDaysServed,
                             Boolean fixedTerm, String noticeDecision, Integer noticePayDays, String offboardingReason) {
        requireOwner(actor);
        var employee = accounts.findByIdAndCompanyId(employeeId, actor.companyId())
                .orElseThrow(() -> notFound("Employee not found."));
        if (!"EMPLOYEE".equals(employee.getRole())
                || !List.of("ACTIVE", "ON_LEAVE").contains(employee.getEmploymentStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an active employee can be offboarded into a settlement.");
        if (lastWorkingDay == null || employee.getStartDate() == null || lastWorkingDay.isBefore(employee.getStartDate()))
            throw badRequest("Set a valid last working day on or after the employee’s start date.");
        if (lastWorkingDay.isAfter(LocalDate.now())) throw badRequest("Offboarding takes effect on or before today.");
        if (offboardingReason == null || offboardingReason.isBlank()) throw badRequest("Provide an offboarding reason.");
        if (settlements.findByCompanyIdAndEmployeeIdAndLastWorkingDay(actor.companyId(), employeeId, lastWorkingDay).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A final settlement already exists for this employment end date.");
        int requiredNotice = nonNegative(noticePeriodDays, "Notice period days");
        int servedNotice = nonNegative(noticeDaysServed, "Notice days served");
        nonNegative(noticePayDays, "Notice pay days");
        if (servedNotice > requiredNotice) throw badRequest("Notice days served cannot exceed the required notice period.");
        String action = noticeDecision == null ? "WAIVE" : noticeDecision.strip().toUpperCase(Locale.ROOT);
        if (!List.of("RECOVER", "WAIVE").contains(action)) throw badRequest("Choose whether to recover or waive the notice shortfall.");
        String reason = exitReason == null ? "OTHER" : exitReason.strip().toUpperCase(Locale.ROOT);
        if (!List.of("RESIGNATION", "TERMINATION", "END_OF_CONTRACT", "OTHER").contains(reason))
            throw badRequest("Choose a valid exit reason.");
        payroll.settings(actor);
        PayrollService.SettlementPayBasis basis = payroll.settlementPayBasis(actor.companyId(), employeeId, lastWorkingDay);
        calculate(employee, lastWorkingDay, Boolean.TRUE.equals(fixedTerm), basis.monthlyStatutoryWages(), basis.currency());
        hr.leaveTypes(actor);
        employees.leaveBalances(actor, employeeId, lastWorkingDay);
    }

    @Transactional
    List<EncashmentSetting> encashmentSettings(HrService.Person actor) {
        requireOwner(actor);
        Map<String, Boolean> saved = encashmentSettings.findAllByCompanyId(actor.companyId()).stream()
                .collect(Collectors.toMap(LeaveEncashmentSettingEntity::getLeaveTypeId,
                        row -> Boolean.TRUE.equals(row.getEncashable()), (first, second) -> second));
        return hr.leaveTypes(actor).stream().map(type -> new EncashmentSetting(type.id(), type.name(), type.paid(),
                type.paid() && Boolean.TRUE.equals(saved.get(type.id())))).toList();
    }

    @Transactional
    EncashmentSetting setEncashable(HrService.Person actor, String leaveTypeId, boolean enabled) {
        requireOwner(actor);
        HrService.LeaveType type = hr.leaveTypes(actor).stream().filter(value -> value.id().equals(leaveTypeId)).findFirst()
                .orElseThrow(() -> badRequest("Choose a leave type configured for your company."));
        if (enabled && !type.paid()) throw badRequest("Unpaid leave cannot be encashed.");
        LeaveEncashmentSettingEntity setting = encashmentSettings.findByCompanyIdAndLeaveTypeId(actor.companyId(), leaveTypeId)
                .orElseGet(LeaveEncashmentSettingEntity::new);
        if (setting.getId() == null) {
            setting.setId(id()); setting.setCompanyId(actor.companyId()); setting.setLeaveTypeId(leaveTypeId);
        }
        setting.setEncashable(enabled); setting.setUpdatedAt(OffsetDateTime.now()); encashmentSettings.save(setting);
        audit(actor, HrService.AuditAction.LEAVE_ENCASHMENT_UPDATED, leaveTypeId, type.name(), "encashable=" + enabled);
        return new EncashmentSetting(type.id(), type.name(), type.paid(), enabled);
    }

    @Transactional
    GratuityConfig gratuityConfig(HrService.Person actor) {
        requireOwner(actor);
        return new GratuityConfig(gratuityRules.minimumCompanyEmployees, gratuityRules.regularMinimumServiceYears,
                gratuityRules.fixedTermMinimumServiceYears, gratuityRules.roundUpAfterMonths,
                gratuityRules.maximumBenefitInr, "STATUTORY_WAGES", "Confirm eligibility years, headcount threshold, wage base and cap with your CA.");
    }

    @Transactional
    GratuityResult calculateGratuity(HrService.Person actor, String employeeId, LocalDate lastWorkingDay, boolean fixedTerm) {
        requireOwner(actor);
        if (lastWorkingDay == null) throw badRequest("Choose a gratuity calculation date.");
        var employee = accounts.findByIdAndCompanyId(employeeId, actor.companyId())
                .orElseThrow(() -> notFound("Employee not found."));
        if (employee.getStartDate() == null) throw badRequest("Set the employee’s start date before calculating gratuity.");
        PayrollService.SettlementPayBasis basis = payroll.settlementPayBasis(actor.companyId(), employeeId, lastWorkingDay);
        return calculate(employee, lastWorkingDay, fixedTerm, basis.monthlyStatutoryWages(), basis.currency());
    }

    @Transactional
    Settlement addLine(HrService.Person actor, String settlementId, LineInput input) {
        requireOwner(actor);
        FullFinalSettlementEntity settlement = findDraft(actor.companyId(), settlementId);
        if (input == null || input.amount() == null || input.amount().signum() <= 0 || input.amount().scale() > 2)
            throw badRequest("Enter a positive settlement line amount with up to two decimal places.");
        String type = input.lineType() == null ? "" : input.lineType().strip().toUpperCase(Locale.ROOT);
        if (!List.of("EARNING", "DEDUCTION").contains(type)) throw badRequest("Choose an earning or deduction line.");
        String name = clean(input.name(), 120); String reason = clean(input.reason(), 500);
        if (name == null || reason == null) throw badRequest("Enter a line name and a reason.");
        saveLine(actor, settlement, type, name, money(input.amount()), reason);
        recalculateTotal(settlement); settlements.save(settlement);
        audit(actor, HrService.AuditAction.FULL_FINAL_SETTLEMENT_LINE_ADDED, settlement, type + " line added: " + name + ".");
        return view(settlement);
    }

    @Transactional
    Settlement removeLine(HrService.Person actor, String settlementId, String lineId) {
        requireOwner(actor);
        FullFinalSettlementEntity settlement = findDraft(actor.companyId(), settlementId);
        FullFinalSettlementLineEntity line = lines.findByIdAndCompanyIdAndSettlementId(lineId, actor.companyId(), settlementId)
                .orElseThrow(() -> notFound("Settlement line not found."));
        if (line.getSourceAdvanceId() != null)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The linked advance recovery must stay on the settlement. Edit its amount instead.");
        lines.delete(line); recalculateTotal(settlement); settlements.save(settlement);
        audit(actor, HrService.AuditAction.FULL_FINAL_SETTLEMENT_LINE_REMOVED, settlement, "Removed a settlement line.");
        return view(settlement);
    }

    @Transactional
    Settlement editLine(HrService.Person actor, String settlementId, String lineId, LineEditInput input) {
        requireOwner(actor);
        FullFinalSettlementEntity settlement = findDraft(actor.companyId(), settlementId);
        FullFinalSettlementLineEntity line = lines.findByIdAndCompanyIdAndSettlementId(lineId, actor.companyId(), settlementId)
                .orElseThrow(() -> notFound("Settlement line not found."));
        if (input == null || input.amount() == null || input.amount().signum() <= 0 || input.amount().scale() > 2)
            throw badRequest("Enter a positive line amount with up to two decimal places.");
        String name = clean(input.name(), 120), reason = clean(input.reason(), 500);
        if (name == null || reason == null) throw badRequest("Enter a line name and a reason.");
        if (line.getSourceAdvanceId() != null
                && input.amount().compareTo(payrollExtras.outstandingAmount(actor.companyId(), line.getSourceAdvanceId())) > 0)
            throw badRequest("The recovery cannot exceed the advance or loan balance currently outstanding.");
        String old = line.getName() + " · " + line.getAmount();
        line.setName(name); line.setAmount(money(input.amount())); line.setReason(reason); lines.save(line);
        recalculateTotal(settlement); settlements.save(settlement);
        audit(actor, HrService.AuditAction.FULL_FINAL_SETTLEMENT_LINE_ADDED, settlement,
                "Settlement line edited: " + old + " → " + name + " · " + line.getAmount() + ".");
        return view(settlement);
    }

    @Transactional
    Settlement approve(HrService.Person actor, String settlementId) {
        requireOwner(actor);
        FullFinalSettlementEntity settlement = findDraft(actor.companyId(), settlementId);
        recalculateTotal(settlement);
        if (settlement.getNetAmount().signum() < 0) throw badRequest("The settlement total is negative. Review recovery and deduction lines before approval.");
        settlement.setStatus("APPROVED"); settlement.setApprovedBy(actor.id()); settlement.setApprovedAt(OffsetDateTime.now());
        settlement.setUpdatedAt(OffsetDateTime.now()); settlements.save(settlement);
        audit(actor, HrService.AuditAction.FULL_FINAL_SETTLEMENT_APPROVED, settlement, "Settlement approved.");
        return view(settlement);
    }

    @Transactional
    Settlement markPaid(HrService.Person actor, String settlementId) {
        requireOwner(actor);
        FullFinalSettlementEntity settlement = settlements.lockByIdAndCompanyId(settlementId, actor.companyId())
                .orElseThrow(() -> notFound("Final settlement not found."));
        if (!"APPROVED".equals(settlement.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Approve this settlement before marking it paid.");
        settlement.setStatus("PAID"); settlement.setPaidBy(actor.id()); settlement.setPaidAt(OffsetDateTime.now());
        settlement.setUpdatedAt(OffsetDateTime.now()); settlements.save(settlement);
        payrollExtras.applySettlementRecoveries(actor.companyId(), settlementId);
        notifications.publishSettlement(actor.companyId(), settlement.getEmployeeId(), settlementId, settlement.getPaidAt());
        audit(actor, HrService.AuditAction.FULL_FINAL_SETTLEMENT_PAID, settlement, "Full and final settlement marked paid.");
        return view(settlement);
    }

    private GratuityResult calculate(com.workharbor.hr.entity.AccountEntity employee, LocalDate lastWorkingDay,
                                     boolean fixedTerm, BigDecimal monthlyStatutoryWages, String currency) {
        if (!"INR".equalsIgnoreCase(currency))
            throw badRequest("Gratuity calculations currently require INR payroll because the configured statutory cap is INR.");
        if (employee.getStartDate() == null) throw badRequest("Set the employee’s start date before calculating gratuity.");
        if (lastWorkingDay.isBefore(employee.getStartDate())) throw badRequest("The gratuity date cannot be before the employee’s start date.");
        Period service = Period.between(employee.getStartDate(), lastWorkingDay);
        int completedYears = service.getYears();
        if (service.getMonths() > gratuityRules.roundUpAfterMonths
                || (service.getMonths() == gratuityRules.roundUpAfterMonths && service.getDays() > 0)) completedYears++;
        long headcount = accounts.findAllByCompanyIdOrderByNameAscIdAsc(actorCompany(employee)).stream()
                .filter(person -> List.of("MANAGER", "EMPLOYEE").contains(person.getRole()))
                .filter(person -> List.of("ACTIVE", "ON_LEAVE").contains(person.getEmploymentStatus())).count();
        int requiredYears = fixedTerm ? gratuityRules.fixedTermMinimumServiceYears : gratuityRules.regularMinimumServiceYears;
        boolean companyEligible = headcount >= gratuityRules.minimumCompanyEmployees;
        // Apply the minimum continuous-service threshold before rounding part-years for the amount.
        boolean serviceEligible = service.getYears() >= requiredYears;
        int yearsForFormula = serviceEligible ? completedYears : service.getYears();
        BigDecimal uncapped = monthlyStatutoryWages.multiply(BigDecimal.valueOf(15))
                .divide(BigDecimal.valueOf(26), 8, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(yearsForFormula));
        BigDecimal cap = gratuityRules.maximumBenefitInr;
        boolean eligible = companyEligible && serviceEligible;
        BigDecimal amount = eligible ? money(uncapped.min(cap)) : ZERO;
        String note = !companyEligible ? "No gratuity line: company headcount is below the configured eligibility threshold. Confirm with your CA."
                : !serviceEligible ? "No gratuity line: completed service is below the configured eligibility threshold. Confirm with your CA."
                : "Calculated on Item 4 statutory wages, subject to the configured cap. Confirm with your CA.";
        return new GratuityResult(employee.getId(), employee.getName(), employee.getStartDate(), lastWorkingDay,
                fixedTerm, headcount, yearsForFormula, requiredYears, money(monthlyStatutoryWages), money(uncapped),
                cap, amount, eligible, note, currency);
    }

    private static String actorCompany(com.workharbor.hr.entity.AccountEntity employee) { return employee.getCompanyId(); }

    private FullFinalSettlementEntity findDraft(String companyId, String id) {
        // Hold the settlement lock until its line edits or approval have committed.
        FullFinalSettlementEntity settlement = settlements.lockByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> notFound("Final settlement not found."));
        if (!"DRAFT".equals(settlement.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a draft settlement can be changed.");
        return settlement;
    }

    private void saveLine(HrService.Person actor, FullFinalSettlementEntity settlement, String type,
                          String name, BigDecimal amount, String reason) {
        saveLine(actor, settlement, type, name, amount, reason, null);
    }

    private void saveLine(HrService.Person actor, FullFinalSettlementEntity settlement, String type,
                          String name, BigDecimal amount, String reason, String sourceAdvanceId) {
        FullFinalSettlementLineEntity line = new FullFinalSettlementLineEntity();
        line.setId(id()); line.setCompanyId(actor.companyId()); line.setSettlementId(settlement.getId());
        line.setSourceAdvanceId(sourceAdvanceId);
        line.setLineType(type); line.setName(name); line.setAmount(amount); line.setReason(reason);
        line.setCreatedBy(actor.id()); line.setCreatedAt(OffsetDateTime.now()); lines.save(line);
    }

    private void recalculateTotal(FullFinalSettlementEntity settlement) {
        BigDecimal positive = settlement.getSalaryPayable().add(settlement.getLeaveEncashmentAmount()).add(settlement.getGratuityAmount());
        BigDecimal net = lines.findAllByCompanyIdAndSettlementIdOrderByCreatedAtAscIdAsc(settlement.getCompanyId(), settlement.getId()).stream()
                .map(line -> "EARNING".equals(line.getLineType()) ? line.getAmount() : line.getAmount().negate())
                .reduce(positive, BigDecimal::add);
        settlement.setNetAmount(money(net)); settlement.setUpdatedAt(OffsetDateTime.now());
    }

    private Settlement view(FullFinalSettlementEntity entity) {
        var employee = accounts.findByIdAndCompanyId(entity.getEmployeeId(), entity.getCompanyId()).orElse(null);
        List<SettlementLine> detail = lines.findAllByCompanyIdAndSettlementIdOrderByCreatedAtAscIdAsc(entity.getCompanyId(), entity.getId()).stream()
                .map(line -> new SettlementLine(line.getId(), line.getLineType(), line.getName(), line.getAmount(), line.getReason(),
                        line.getCreatedAt(), line.getSourceAdvanceId())).toList();
        return new Settlement(entity.getId(), entity.getEmployeeId(), employee == null ? "Former employee" : employee.getName(),
                payrollSettings.findById(entity.getCompanyId()).map(PayrollSettingsEntity::getLegalName).orElse(null),
                entity.getEmploymentStartDate(), entity.getLastWorkingDay(), entity.getExitReason(), entity.getNoticePeriodDays(),
                entity.getNoticeDaysServed(), entity.getNoticeDecision(), entity.getNoticePayDays(), Boolean.TRUE.equals(entity.getFixedTerm()),
                entity.getStatus(), entity.getCurrency(), entity.getWorkedCalendarDays(), entity.getSalaryWorkedAmount(),
                entity.getSalaryLopDays(), entity.getSalaryLopDeduction(), entity.getSalaryPayable(), entity.getLeaveEncashmentBasis(),
                entity.getLeaveEncashmentDays(), entity.getLeaveEncashmentRate(), entity.getLeaveEncashmentAmount(),
                entity.getGratuityWageBase(), entity.getGratuityServiceYears(), entity.getGratuityAmount(), entity.getGratuityNote(),
                entity.getNetAmount(), detail, entity.getCreatedAt(), entity.getApprovedAt(), entity.getPaidAt());
    }

    private void audit(HrService.Person actor, HrService.AuditAction action, FullFinalSettlementEntity settlement, String detail) {
        audit(actor, action, settlement.getId(), "Full and final settlement · " + settlement.getEmployeeId(), detail);
    }

    private void audit(HrService.Person actor, HrService.AuditAction action, String targetId, String label, String detail) {
        // TODO hardening: review audit-event retention and integrity during the final hardening pass.
        CompanyAuditEventEntity event = new CompanyAuditEventEntity();
        event.setId(id()); event.setCompanyId(actor.companyId()); event.setActorId(actor.id()); event.setAction(action.name());
        event.setTargetId(targetId); event.setTargetLabel(label.length() > 120 ? label.substring(0, 120) : label);
        event.setDetails(detail); event.setCreatedAt(OffsetDateTime.now()); auditEvents.save(event);
    }

    private static int nonNegative(Integer value, String label) {
        if (value == null) return 0;
        if (value < 0 || value > 3650) throw badRequest(label + " must be between 0 and 3650.");
        return value;
    }

    private static BigDecimal money(BigDecimal value) { return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP); }
    private static String clean(String value, int max) {
        if (value == null) return null;
        String trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed.substring(0, Math.min(max, trimmed.length()));
    }
    private static String id() { return UUID.randomUUID().toString(); }
    private static void requireOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN || actor.companyId() == null)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can manage full and final settlements.");
    }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }
}
