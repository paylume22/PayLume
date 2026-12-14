package com.workharbor.hr;

import com.workharbor.hr.entity.CompanyAuditEventEntity;
import com.workharbor.hr.entity.EmployeeAdvanceEntity;
import com.workharbor.hr.entity.PayrollAdjustmentEntity;
import com.workharbor.hr.entity.PayrollBonusEntity;
import com.workharbor.hr.entity.PayrollDeductionAssignmentEntity;
import com.workharbor.hr.entity.PayrollDeductionRuleEntity;
import com.workharbor.hr.entity.PayrollRunEntity;
import com.workharbor.hr.entity.PayrollRunItemEntity;
import com.workharbor.hr.entity.FullFinalSettlementLineEntity;
import com.workharbor.hr.repository.AccountRepository;
import com.workharbor.hr.repository.CompanyAuditEventRepository;
import com.workharbor.hr.repository.EmployeeAdvanceRepository;
import com.workharbor.hr.repository.FullFinalSettlementLineRepository;
import com.workharbor.hr.repository.PayrollAdjustmentRepository;
import com.workharbor.hr.repository.PayrollBonusRepository;
import com.workharbor.hr.repository.PayrollDeductionAssignmentRepository;
import com.workharbor.hr.repository.PayrollDeductionRuleRepository;
import com.workharbor.hr.repository.PayrollRunItemRepository;
import com.workharbor.hr.repository.PayrollRunRepository;
import com.workharbor.hr.repository.PayrollRuleLineRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class PayrollExtrasService {
    record AdvanceInput(String employeeId, String type, String name, BigDecimal amount,
                        String firstRecoveryMonth, Integer installments) {}
    record AdvanceView(String id, String employeeId, String employeeName, String type, String name,
                       BigDecimal principalAmount, BigDecimal outstandingBalance, BigDecimal monthlyInstallment,
                       int installmentCount, int installmentsRecovered, String firstRecoveryMonth,
                       String nextRecoveryMonth, String status) {}
    record BonusInput(String employeeId, int periodYear, int periodMonth, String name,
                      BigDecimal amount, String reason) {}
    record BonusView(String id, String employeeId, String employeeName, int periodYear, int periodMonth,
                     String name, BigDecimal amount, String reason, String status, OffsetDateTime createdAt) {}
    record SettlementRecovery(String advanceId, String name, BigDecimal amount, String reason) {}

    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final AccountRepository accounts;
    private final EmployeeAdvanceRepository advances;
    private final PayrollDeductionRuleRepository rules;
    private final PayrollDeductionAssignmentRepository assignments;
    private final PayrollBonusRepository bonuses;
    private final PayrollAdjustmentRepository adjustments;
    private final PayrollRuleLineRepository ruleLines;
    private final PayrollRunItemRepository runItems;
    private final PayrollRunRepository runs;
    private final FullFinalSettlementLineRepository settlementLines;
    private final CompanyAuditEventRepository auditEvents;

    PayrollExtrasService(AccountRepository accounts, EmployeeAdvanceRepository advances,
                         PayrollDeductionRuleRepository rules, PayrollDeductionAssignmentRepository assignments,
                         PayrollBonusRepository bonuses, PayrollAdjustmentRepository adjustments,
                         PayrollRuleLineRepository ruleLines, PayrollRunItemRepository runItems,
                         PayrollRunRepository runs, FullFinalSettlementLineRepository settlementLines,
                         CompanyAuditEventRepository auditEvents) {
        this.accounts = accounts; this.advances = advances; this.rules = rules; this.assignments = assignments;
        this.bonuses = bonuses; this.adjustments = adjustments; this.ruleLines = ruleLines; this.runItems = runItems;
        this.runs = runs; this.settlementLines = settlementLines; this.auditEvents = auditEvents;
    }

    @Transactional(readOnly = true)
    List<AdvanceView> listAdvances(HrService.Person actor) {
        requireOwner(actor);
        return advances.findAllByCompanyIdOrderByCreatedAtDesc(actor.companyId()).stream().map(this::advanceView).toList();
    }

    @Transactional
    AdvanceView createAdvance(HrService.Person actor, AdvanceInput input) {
        requireOwner(actor);
        if (input == null || input.amount() == null || input.amount().signum() <= 0 || input.amount().scale() > 2)
            throw badRequest("Enter a positive advance or loan amount with up to two decimals.");
        if (input.installments() == null || input.installments() < 1 || input.installments() > 120)
            throw badRequest("Choose between 1 and 120 monthly installments.");
        YearMonth first = parseMonth(input.firstRecoveryMonth());
        String type = input.type() == null ? "" : input.type().strip().toUpperCase(Locale.ROOT);
        if (!List.of("ADVANCE", "LOAN").contains(type)) throw badRequest("Choose an advance or a loan.");
        String name = clean(input.name(), 120);
        if (name == null) throw badRequest("Enter a name for this advance or loan.");
        var employee = accounts.findByIdAndCompanyId(input.employeeId(), actor.companyId())
                .filter(person -> List.of("MANAGER", "EMPLOYEE").contains(person.getRole())
                        && List.of("ACTIVE", "ON_LEAVE").contains(person.getEmploymentStatus()))
                .orElseThrow(() -> badRequest("Choose an active Manager or Employee in this company."));
        BigDecimal principal = money(input.amount());
        BigDecimal installment = principal.divide(BigDecimal.valueOf(input.installments()), 2, RoundingMode.HALF_UP);
        if (installment.signum() <= 0) throw badRequest("The installment amount must be greater than zero.");
        OffsetDateTime now = OffsetDateTime.now();
        PayrollDeductionRuleEntity rule = new PayrollDeductionRuleEntity();
        rule.setId(id()); rule.setCompanyId(actor.companyId()); rule.setName("" + type + " recovery · " + name);
        rule.setCategory("employee_deduction"); rule.setKind("custom"); rule.setValueType("fixed");
        rule.setValue(installment); rule.setBasedOn(null); rule.setAppliesTo("selected_employees");
        rule.setStartMonth(first.atDay(1)); rule.setEndMonth(first.plusMonths(input.installments() - 1L).atDay(1));
        rule.setMaxCap(null); rule.setProrateFixed(false); rule.setActive(true);
        rule.setStatutoryCode("PAYLUME_ADVANCE"); rule.setCreatedAt(now); rule.setUpdatedAt(now); rules.save(rule);
        PayrollDeductionAssignmentEntity assignment = new PayrollDeductionAssignmentEntity();
        assignment.setId(id()); assignment.setCompanyId(actor.companyId()); assignment.setRuleId(rule.getId());
        assignment.setEmployeeId(employee.getId()); assignment.setIncluded(true); assignment.setReason("Managed installment schedule.");
        assignment.setUpdatedBy(actor.id()); assignment.setUpdatedAt(now); assignments.save(assignment);
        EmployeeAdvanceEntity advance = new EmployeeAdvanceEntity();
        advance.setId(id()); advance.setCompanyId(actor.companyId()); advance.setEmployeeId(employee.getId());
        advance.setName(name); advance.setAdvanceType(type); advance.setPrincipalAmount(principal);
        advance.setOutstandingBalance(principal); advance.setMonthlyInstallment(installment);
        advance.setInstallmentCount(input.installments()); advance.setInstallmentsRecovered(0);
        advance.setFirstRecoveryMonth(first.atDay(1)); advance.setNextRecoveryMonth(first.atDay(1));
        advance.setPayrollRuleId(rule.getId()); advance.setStatus("ACTIVE"); advance.setCreatedBy(actor.id());
        advance.setCreatedAt(now); advance.setUpdatedAt(now); advances.save(advance);
        audit(actor, "PAYROLL_ADVANCE_CREATED", advance.getId(), name,
                "employee=" + employee.getId() + "; type=" + type + "; amount=" + principal
                        + "; firstMonth=" + first + "; installments=" + input.installments());
        return advanceView(advance);
    }

    @Transactional(readOnly = true)
    List<BonusView> listBonuses(HrService.Person actor) {
        requireOwner(actor);
        return bonuses.findAllByCompanyIdOrderByCreatedAtDesc(actor.companyId()).stream().map(this::bonusView).toList();
    }

    @Transactional
    BonusView createBonus(HrService.Person actor, BonusInput input) {
        requireOwner(actor);
        if (input == null || input.amount() == null || input.amount().signum() <= 0 || input.amount().scale() > 2)
            throw badRequest("Enter a positive bonus amount with up to two decimals.");
        YearMonth period;
        try { period = YearMonth.of(input.periodYear(), input.periodMonth()); }
        catch (RuntimeException error) { throw badRequest("Choose a valid bonus month."); }
        if (runs.existsByCompanyIdAndPeriodYearAndPeriodMonth(actor.companyId(), period.getYear(), period.getMonthValue()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This payroll month already has a run. Schedule the bonus before creating its draft.");
        var employee = accounts.findByIdAndCompanyId(input.employeeId(), actor.companyId())
                .filter(person -> List.of("MANAGER", "EMPLOYEE").contains(person.getRole()))
                .orElseThrow(() -> badRequest("Choose a Manager or Employee in this company."));
        String name = clean(input.name(), 120), reason = clean(input.reason(), 500);
        if (name == null || reason == null) throw badRequest("Enter a payslip line name and reason.");
        PayrollBonusEntity bonus = new PayrollBonusEntity();
        bonus.setId(id()); bonus.setCompanyId(actor.companyId()); bonus.setEmployeeId(employee.getId());
        bonus.setPeriodYear(period.getYear()); bonus.setPeriodMonth(period.getMonthValue()); bonus.setName(name);
        bonus.setAmount(money(input.amount())); bonus.setReason(reason); bonus.setStatus("PENDING");
        bonus.setCreatedBy(actor.id()); bonus.setCreatedAt(OffsetDateTime.now()); bonuses.save(bonus);
        audit(actor, "PAYROLL_BONUS_CREATED", bonus.getId(), name,
                "employee=" + employee.getId() + "; period=" + period + "; amount=" + bonus.getAmount()
                        + "; tax treatment: confirm with CA.");
        return bonusView(bonus);
    }

    @Transactional
    void removePendingBonus(HrService.Person actor, String bonusId) {
        requireOwner(actor);
        PayrollBonusEntity bonus = bonuses.findByIdAndCompanyId(bonusId, actor.companyId())
                .orElseThrow(() -> notFound("Bonus not found."));
        if (!"PENDING".equals(bonus.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a bonus not yet applied to payroll can be removed.");
        bonuses.delete(bonus);
        audit(actor, "PAYROLL_BONUS_REMOVED", bonusId, bonus.getName(), "Pending bonus removed before payroll draft creation.");
    }

    @Transactional
    void prepareRecoveryRules(String companyId, YearMonth period) {
        for (EmployeeAdvanceEntity advance : advances.findAllByCompanyIdAndStatusOrderByCreatedAtAsc(companyId, "ACTIVE")) {
            YearMonth next = YearMonth.from(advance.getNextRecoveryMonth());
            if (period.isBefore(next)) continue;
            if (next.isBefore(period)) {
                for (YearMonth missed = next; missed.isBefore(period); missed = missed.plusMonths(1)) {
                    var priorRuns = runs.findAllByCompanyIdAndPeriodYearAndPeriodMonthOrderByRevisionDesc(
                            companyId, missed.getYear(), missed.getMonthValue());
                    if (priorRuns.stream().anyMatch(run -> List.of("DRAFT", "APPROVED").contains(run.getStatus())))
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                "Finish the earlier payroll draft for " + missed + " before creating a later month with scheduled advance recoveries.");
                }
            }
            int installmentsDue = installmentsDue(advance, period);
            BigDecimal amount = scheduledAmount(advance, installmentsDue);
            PayrollDeductionRuleEntity rule = rules.findByIdAndCompanyId(advance.getPayrollRuleId(), companyId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "The managed recovery rule is missing."));
            rule.setValue(amount); rule.setStartMonth(period.atDay(1)); rule.setEndMonth(period.atDay(1)); rule.setActive(true);
            rule.setUpdatedAt(OffsetDateTime.now()); rules.save(rule);
        }
    }

    @Transactional(readOnly = true)
    void validateBonusesForRun(String companyId, YearMonth period, List<String> payrollEmployeeIds) {
        var pending = bonuses.findAllByCompanyIdOrderByCreatedAtDesc(companyId).stream()
                .filter(row -> "PENDING".equals(row.getStatus()) && row.getPeriodYear() == period.getYear()
                        && row.getPeriodMonth() == period.getMonthValue()).toList();
        for (PayrollBonusEntity bonus : pending) {
            if (!payrollEmployeeIds.contains(bonus.getEmployeeId()))
                throw badRequest("Bonus for " + bonus.getEmployeeId() + " cannot be added because that person has no monthly payroll item in " + period + ".");
        }
    }

    @Transactional
    BigDecimal applyBonusesToDraft(HrService.Person actor, PayrollRunEntity run, PayrollRunItemEntity item, YearMonth period) {
        BigDecimal total = ZERO;
        for (PayrollBonusEntity bonus : bonuses.findAllByCompanyIdAndEmployeeIdAndPeriodYearAndPeriodMonthAndStatusOrderByCreatedAtAsc(
                actor.companyId(), item.getEmployeeId(), period.getYear(), period.getMonthValue(), "PENDING")) {
            PayrollAdjustmentEntity line = new PayrollAdjustmentEntity();
            line.setId(id()); line.setCompanyId(actor.companyId()); line.setRunId(run.getId()); line.setRunItemId(item.getId());
            line.setEmployeeId(item.getEmployeeId()); line.setOriginalRunId(null); line.setLineType("BONUS");
            line.setName(bonus.getName()); line.setAmount(bonus.getAmount()); line.setImpact(bonus.getAmount());
            line.setReason(bonus.getReason()); line.setCreatedBy(actor.id()); line.setCreatedAt(OffsetDateTime.now()); adjustments.save(line);
            bonus.setStatus("APPLIED"); bonus.setRunId(run.getId()); bonus.setRunItemId(item.getId()); bonuses.save(bonus);
            total = total.add(bonus.getAmount());
        }
        return money(total);
    }

    @Transactional
    void payrollRunPaid(String companyId, String runId) {
        PayrollRunEntity run = runs.findByIdAndCompanyId(runId, companyId).orElse(null);
        if (run == null) return;
        YearMonth period = YearMonth.of(run.getPeriodYear(), run.getPeriodMonth());
        for (PayrollRunItemEntity item : runItems.findAllByCompanyIdAndRunIdOrderByEmployeeNameAsc(companyId, runId)) {
            for (var line : ruleLines.findAllByCompanyIdAndRunIdAndEmployeeIdOrderByCreatedAtAsc(companyId, runId, item.getEmployeeId())) {
                EmployeeAdvanceEntity advance = advances.findByCompanyIdAndPayrollRuleId(companyId, line.getRuleId()).orElse(null);
                if (advance == null || !"ACTIVE".equals(advance.getStatus())) continue;
                YearMonth next = YearMonth.from(advance.getNextRecoveryMonth());
                if (period.isBefore(next)) continue; // A later revision of an already recovered month must not debit the balance again.
                int due = installmentsDue(advance, period);
                BigDecimal expected = scheduledAmount(advance, due);
                if (line.getAmount() == null || line.getAmount().compareTo(expected) != 0) continue;
                applyAdvanceRecovery(advance, expected, due, period);
            }
        }
    }

    List<SettlementRecovery> outstandingRecoveries(String companyId, String employeeId) {
        return advances.findAllByCompanyIdAndStatusOrderByCreatedAtAsc(companyId, "ACTIVE").stream()
                .filter(advance -> employeeId.equals(advance.getEmployeeId()) && advance.getOutstandingBalance().signum() > 0)
                .map(advance -> new SettlementRecovery(advance.getId(),
                        ("LOAN".equals(advance.getAdvanceType()) ? "Loan repayment · " : "Advance recovery · ") + advance.getName(),
                        money(advance.getOutstandingBalance()), "Outstanding " + advance.getAdvanceType().toLowerCase(Locale.ROOT)
                                + " balance at settlement creation; Owner may edit this recovery amount."))
                .toList();
    }

    BigDecimal outstandingAmount(String companyId, String advanceId) {
        return advances.findByIdAndCompanyId(advanceId, companyId).map(EmployeeAdvanceEntity::getOutstandingBalance)
                .orElseThrow(() -> notFound("Advance or loan not found."));
    }

    @Transactional
    void applySettlementRecoveries(String companyId, String settlementId) {
        for (FullFinalSettlementLineEntity line : settlementLines.findAllByCompanyIdAndSettlementIdOrderByCreatedAtAscIdAsc(companyId, settlementId)) {
            if (line.getSourceAdvanceId() == null || !"DEDUCTION".equals(line.getLineType())) continue;
            EmployeeAdvanceEntity advance = advances.findByIdAndCompanyId(line.getSourceAdvanceId(), companyId).orElse(null);
            if (advance == null || advance.getOutstandingBalance().signum() <= 0) continue;
            BigDecimal recovered = money(line.getAmount().min(advance.getOutstandingBalance()));
            advance.setOutstandingBalance(money(advance.getOutstandingBalance().subtract(recovered)));
            advance.setUpdatedAt(OffsetDateTime.now());
            advance.setStatus(advance.getOutstandingBalance().signum() == 0 ? "SETTLED" : "SETTLEMENT_PAID");
            PayrollDeductionRuleEntity rule = rules.findByIdAndCompanyId(advance.getPayrollRuleId(), companyId).orElse(null);
            if (rule != null) { rule.setActive(false); rule.setUpdatedAt(OffsetDateTime.now()); rules.save(rule); }
            advances.save(advance);
        }
    }

    @Transactional(readOnly = true)
    boolean isManagedAdvanceRuleLine(String companyId, String lineId) {
        return ruleLines.findByIdAndCompanyId(lineId, companyId)
                .flatMap(line -> advances.findByCompanyIdAndPayrollRuleId(companyId, line.getRuleId())).isPresent();
    }

    private void applyAdvanceRecovery(EmployeeAdvanceEntity advance, BigDecimal amount, int count, YearMonth period) {
        advance.setOutstandingBalance(money(advance.getOutstandingBalance().subtract(amount).max(BigDecimal.ZERO)));
        advance.setInstallmentsRecovered(Math.min(advance.getInstallmentCount(), advance.getInstallmentsRecovered() + count));
        advance.setNextRecoveryMonth(period.plusMonths(1).atDay(1)); advance.setUpdatedAt(OffsetDateTime.now());
        if (advance.getOutstandingBalance().signum() == 0 || advance.getInstallmentsRecovered() >= advance.getInstallmentCount()) {
            advance.setOutstandingBalance(ZERO); advance.setStatus("PAID");
            rules.findByIdAndCompanyId(advance.getPayrollRuleId(), advance.getCompanyId()).ifPresent(rule -> {
                rule.setActive(false); rule.setUpdatedAt(OffsetDateTime.now()); rules.save(rule);
            });
        }
        advances.save(advance);
    }

    private static int installmentsDue(EmployeeAdvanceEntity advance, YearMonth period) {
        YearMonth next = YearMonth.from(advance.getNextRecoveryMonth());
        if (period.isBefore(next)) return 0;
        long elapsed = ChronoUnit.MONTHS.between(next, period) + 1;
        return (int) Math.min(advance.getInstallmentCount() - advance.getInstallmentsRecovered(), elapsed);
    }

    private static BigDecimal scheduledAmount(EmployeeAdvanceEntity advance, int count) {
        if (count <= 0) return ZERO;
        int remaining = advance.getInstallmentCount() - advance.getInstallmentsRecovered();
        if (count >= remaining) return money(advance.getOutstandingBalance());
        return money(advance.getMonthlyInstallment().multiply(BigDecimal.valueOf(count)).min(advance.getOutstandingBalance()));
    }

    private AdvanceView advanceView(EmployeeAdvanceEntity advance) {
        String employeeName = accounts.findByIdAndCompanyId(advance.getEmployeeId(), advance.getCompanyId())
                .map(person -> person.getName()).orElse("Former employee");
        return new AdvanceView(advance.getId(), advance.getEmployeeId(), employeeName, advance.getAdvanceType(), advance.getName(),
                advance.getPrincipalAmount(), advance.getOutstandingBalance(), advance.getMonthlyInstallment(),
                advance.getInstallmentCount(), advance.getInstallmentsRecovered(), YearMonth.from(advance.getFirstRecoveryMonth()).toString(),
                YearMonth.from(advance.getNextRecoveryMonth()).toString(), advance.getStatus());
    }

    private BonusView bonusView(PayrollBonusEntity bonus) {
        String employeeName = accounts.findByIdAndCompanyId(bonus.getEmployeeId(), bonus.getCompanyId())
                .map(person -> person.getName()).orElse("Former employee");
        return new BonusView(bonus.getId(), bonus.getEmployeeId(), employeeName, bonus.getPeriodYear(), bonus.getPeriodMonth(),
                bonus.getName(), bonus.getAmount(), bonus.getReason(), bonus.getStatus(), bonus.getCreatedAt());
    }

    private void audit(HrService.Person actor, String action, String targetId, String label, String details) {
        // TODO hardening: review audit-event retention and integrity during the final hardening pass.
        CompanyAuditEventEntity event = new CompanyAuditEventEntity(); event.setId(id()); event.setCompanyId(actor.companyId());
        event.setActorId(actor.id()); event.setAction(action); event.setTargetId(targetId);
        event.setTargetLabel(label.length() > 120 ? label.substring(0, 120) : label); event.setDetails(details);
        event.setCreatedAt(OffsetDateTime.now()); auditEvents.save(event);
    }

    private static YearMonth parseMonth(String input) {
        try { return YearMonth.parse(input); }
        catch (RuntimeException error) { throw badRequest("Choose the first recovery month as YYYY-MM."); }
    }
    private static String clean(String value, int max) {
        if (value == null) return null; String cleaned = value.strip();
        return cleaned.isEmpty() ? null : cleaned.substring(0, Math.min(max, cleaned.length()));
    }
    private static BigDecimal money(BigDecimal value) { return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP); }
    private static String id() { return UUID.randomUUID().toString(); }
    private static void requireOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN || actor.companyId() == null)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can manage payroll bonuses and advances.");
    }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }
}
