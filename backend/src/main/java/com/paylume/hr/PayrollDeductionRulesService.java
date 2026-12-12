package com.paylume.hr;

import com.paylume.hr.entity.AccountEntity;
import com.paylume.hr.entity.CompanyAuditEventEntity;
import com.paylume.hr.entity.PayrollDeductionAssignmentEntity;
import com.paylume.hr.entity.PayrollDeductionRuleEntity;
import com.paylume.hr.entity.PayrollRuleLineEntity;
import com.paylume.hr.entity.PayrollRunItemEntity;
import com.paylume.hr.repository.AccountRepository;
import com.paylume.hr.repository.CompanyAuditEventRepository;
import com.paylume.hr.repository.PayrollDeductionAssignmentRepository;
import com.paylume.hr.repository.PayrollDeductionRuleRepository;
import com.paylume.hr.repository.PayrollRuleLineRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class PayrollDeductionRulesService {
    record RuleInput(String name, String category, String kind, String valueType, BigDecimal value,
                     String basedOn, String appliesTo, List<String> employeeIds, String startMonth,
                     String endMonth, BigDecimal maxCap, Boolean prorateFixed, String statutoryCode, String reason) {}
    record Presets(BigDecimal esiEmployeeRate, BigDecimal esiEmployerRate, BigDecimal esiWageCeiling) {}
    record RuleAssignmentView(String employeeId, String employeeName, boolean included, String reason) {}
    record RuleView(String id, String name, String category, String kind, String valueType, BigDecimal value,
                    String basedOn, String appliesTo, String startMonth, String endMonth, BigDecimal maxCap,
                    boolean prorateFixed, boolean active, String statutoryCode, boolean lockedRate,
                    List<RuleAssignmentView> assignments, List<String> warnings) {}
    record AssignmentInput(Boolean included, String reason) {}
    record ActiveInput(Boolean active, String reason) {}
    record LineInput(BigDecimal amount, String reason) {}
    record LineView(String id, String name, String category, String kind, String valueType, BigDecimal value,
                    String basedOn, BigDecimal baseAmount, BigDecimal calculatedAmount, BigDecimal amount,
                    String roundingMode, String adjustmentReason) {}
    record Totals(BigDecimal employeeDeductions, BigDecimal employerContributions) {}

    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final PayrollDeductionRuleRepository rules;
    private final PayrollDeductionAssignmentRepository assignments;
    private final PayrollRuleLineRepository lines;
    private final AccountRepository accounts;
    private final CompanyAuditEventRepository auditEvents;

    PayrollDeductionRulesService(PayrollDeductionRuleRepository rules,
                                 PayrollDeductionAssignmentRepository assignments,
                                 PayrollRuleLineRepository lines,
                                 AccountRepository accounts,
                                 CompanyAuditEventRepository auditEvents) {
        this.rules = rules;
        this.assignments = assignments;
        this.lines = lines;
        this.accounts = accounts;
        this.auditEvents = auditEvents;
    }

    List<RuleView> list(HrService.Person actor) {
        requireOwner(actor);
        return rules.findAllByCompanyIdOrderByCreatedAtDesc(actor.companyId()).stream()
                .filter(rule -> !"PAYLUME_ADVANCE".equals(rule.getStatutoryCode()))
                .map(rule -> view(actor.companyId(), rule)).toList();
    }

    Presets presets(HrService.Person actor) {
        requireOwner(actor);
        return new Presets(StatutoryPayrollRules.ESI_EMPLOYEE_RATE, StatutoryPayrollRules.ESI_EMPLOYER_RATE,
                StatutoryPayrollRules.ESI_MONTHLY_WAGE_CEILING);
    }

    @Transactional
    RuleView create(HrService.Person actor, RuleInput input) {
        requireOwner(actor);
        NormalizedRule normalized = normalize(input, false);
        validateEmployees(actor.companyId(), normalized.employeeIds());
        String reason = clean(input.reason(), 500);
        if (reason == null) throw badRequest("Enter a reason for creating this payroll rule.");
        PayrollDeductionRuleEntity rule = new PayrollDeductionRuleEntity();
        rule.setId(UUID.randomUUID().toString()); rule.setCompanyId(actor.companyId());
        apply(rule, normalized); rule.setActive(true);
        OffsetDateTime now = OffsetDateTime.now(); rule.setCreatedAt(now); rule.setUpdatedAt(now);
        rules.save(rule);
        if (!normalized.employeeIds().isEmpty()) {
            replaceAssignments(actor, rule, normalized.employeeIds(), reason);
            audit(actor, "PAYROLL_RULE_ASSIGNED", rule.getId(), rule.getName(), "old employees=[]; new employees=" + normalized.employeeIds()
                    + "; reason=" + reason);
        }
        audit(actor, "PAYROLL_RULE_CREATED", rule.getId(), rule.getName(), "old=none; new=" + describe(rule) + "; reason=" + reason);
        return view(actor.companyId(), rule);
    }

    @Transactional
    RuleView update(HrService.Person actor, String ruleId, RuleInput input) {
        requireOwner(actor);
        PayrollDeductionRuleEntity rule = ownedRule(actor.companyId(), ruleId);
        String previous = describe(rule);
        String oldMode = rule.getAppliesTo();
        Set<String> oldEmployees = assignedEmployeeIds(actor.companyId(), rule);
        NormalizedRule normalized = normalize(input, true);
        validateEmployees(actor.companyId(), normalized.employeeIds());
        String reason = clean(input.reason(), 500);
        if (reason == null) throw badRequest("Enter a reason for editing this payroll rule.");
        if (StatutoryPayrollRules.rate(rule.getStatutoryCode()) != null
                && !rule.getStatutoryCode().equals(normalized.statutoryCode()))
            throw badRequest("The statutory preset type cannot be changed after it is created.");
        boolean rateChanged = StatutoryPayrollRules.rate(rule.getStatutoryCode()) != null
                && rule.getValue().compareTo(normalized.value()) != 0;
        BigDecimal newPresetRate = StatutoryPayrollRules.rate(normalized.statutoryCode());
        if (newPresetRate != null && !normalized.statutoryCode().equals(rule.getStatutoryCode())
                && normalized.value().compareTo(newPresetRate) != 0)
            throw badRequest("A newly selected statutory preset must start at its configured rate.");
        if (rateChanged && reason == null) throw badRequest("Enter a reason to change a statutory preset rate.");
        apply(rule, normalized); rule.setUpdatedAt(OffsetDateTime.now());
        rules.save(rule);
        Set<String> newEmployees = "all_employees".equals(normalized.appliesTo())
                ? ("all_employees".equals(oldMode) ? assignedEmployeeIds(actor.companyId(), rule) : eligibleEmployeeIds(actor.companyId()))
                : new HashSet<>(normalized.employeeIds());
        boolean assignmentsChanged = !oldMode.equals(normalized.appliesTo()) || !oldEmployees.equals(newEmployees);
        if (!"all_employees".equals(normalized.appliesTo()) && assignmentsChanged)
            replaceAssignments(actor, rule, normalized.employeeIds(), reason);
        else if (!oldMode.equals(normalized.appliesTo()) && "all_employees".equals(normalized.appliesTo()))
            replaceAssignments(actor, rule, List.of(), reason);
        audit(actor, "PAYROLL_RULE_UPDATED", ruleId, rule.getName(), "old=" + previous + "; new=" + describe(rule)
                + "; reason=" + (reason == null ? "Not provided" : reason));
        if (assignmentsChanged) {
            audit(actor, "PAYROLL_RULE_ASSIGNED", ruleId, rule.getName(), "old employees=" + oldEmployees
                    + "; new employees=" + newEmployees + "; reason=" + reason);
        }
        return view(actor.companyId(), rule);
    }

    @Transactional
    RuleView setAssignment(HrService.Person actor, String ruleId, String employeeId, AssignmentInput input) {
        requireOwner(actor);
        PayrollDeductionRuleEntity rule = ownedRule(actor.companyId(), ruleId);
        if (input == null || input.included() == null) throw badRequest("Choose whether this employee is included.");
        String reason = clean(input.reason(), 500);
        if (reason == null) throw badRequest("Enter a reason for this employee assignment change.");
        AccountEntity employee = accounts.findByIdAndCompanyId(employeeId, actor.companyId())
                .filter(person -> List.of("MANAGER", "EMPLOYEE").contains(person.getRole()))
                .orElseThrow(() -> notFound("Employee not found in this company."));
        PayrollDeductionAssignmentEntity row = assignments.findByCompanyIdAndRuleIdAndEmployeeId(actor.companyId(), ruleId, employeeId)
                .orElseGet(PayrollDeductionAssignmentEntity::new);
        String oldValue = row.getId() == null ? ("all_employees".equals(rule.getAppliesTo()) ? "included by default" : "not assigned")
                : Boolean.TRUE.equals(row.getIncluded()) ? "included" : "excluded";
        row.setId(row.getId() == null ? UUID.randomUUID().toString() : row.getId());
        row.setCompanyId(actor.companyId()); row.setRuleId(ruleId); row.setEmployeeId(employeeId);
        row.setIncluded(input.included()); row.setReason(reason); row.setUpdatedBy(actor.id()); row.setUpdatedAt(OffsetDateTime.now());
        assignments.save(row);
        audit(actor, "PAYROLL_RULE_ASSIGNED", ruleId, rule.getName(), "employee=" + employee.getName() + "; old=" + oldValue
                + "; new=" + (input.included() ? "included" : "excluded") + "; reason=" + reason);
        return view(actor.companyId(), rule);
    }

    @Transactional
    RuleView setActive(HrService.Person actor, String ruleId, ActiveInput input) {
        requireOwner(actor);
        PayrollDeductionRuleEntity rule = ownedRule(actor.companyId(), ruleId);
        if (input == null || input.active() == null) throw badRequest("Choose whether the rule is active.");
        if (Boolean.TRUE.equals(rule.getActive()) == input.active()) return view(actor.companyId(), rule);
        String reason = clean(input.reason(), 500);
        if (!input.active() && reason == null) throw badRequest("Enter a reason to disable this payroll rule.");
        String old = describe(rule);
        rule.setActive(input.active()); rule.setUpdatedAt(OffsetDateTime.now()); rules.save(rule);
        audit(actor, input.active() ? "PAYROLL_RULE_UPDATED" : "PAYROLL_RULE_DISABLED", ruleId, rule.getName(),
                "old=" + old + "; new=" + describe(rule) + "; reason=" + (reason == null ? "Rule re-enabled" : reason));
        return view(actor.companyId(), rule);
    }

    /** Called while creating a draft; stores immutable calculation inputs with each resulting payslip line. */
    @Transactional
    Totals createRunLines(String companyId, String runId, PayrollRunItemEntity item, YearMonth period,
                          BigDecimal grossBeforeLop, BigDecimal grossEarned, BigDecimal statutoryWages,
                          LocalDate employmentStart, LocalDate employmentEnd, String statutoryRoundingMode) {
        List<PayrollDeductionRuleEntity> active = rules.findAllByCompanyIdAndActiveTrue(companyId);
        if (active.isEmpty()) return new Totals(ZERO, ZERO);
        Map<String, PayrollDeductionAssignmentEntity> employeeAssignments = new HashMap<>();
        assignments.findAllByCompanyIdAndRuleIdIn(companyId, active.stream().map(PayrollDeductionRuleEntity::getId).toList())
                .stream().filter(row -> item.getEmployeeId().equals(row.getEmployeeId()))
                .forEach(row -> employeeAssignments.put(row.getRuleId(), row));
        for (PayrollDeductionRuleEntity rule : active) {
            if (!inWindow(rule, period) || !applies(rule, employeeAssignments.get(rule.getId()))) continue;
            if (isEsi(rule) && statutoryWages.compareTo(StatutoryPayrollRules.ESI_MONTHLY_WAGE_CEILING) > 0) continue;
            BigDecimal base = base(rule.getBasedOn(), item.getBaseSalary(), grossBeforeLop, grossEarned, statutoryWages);
            String roundingMode = isEsi(rule) ? statutoryRoundingMode : StatutoryPayrollRules.ROUND_HALF_UP_2_DECIMALS;
            BigDecimal amount = calculate(rule.getValueType(), rule.getValue(), base, rule.getMaxCap(),
                    Boolean.TRUE.equals(rule.getProrateFixed()), activeDayRatio(period, employmentStart, employmentEnd), roundingMode);
            PayrollRuleLineEntity line = new PayrollRuleLineEntity();
            line.setId(UUID.randomUUID().toString()); line.setCompanyId(companyId); line.setRunId(runId);
            line.setRunItemId(item.getId()); line.setEmployeeId(item.getEmployeeId()); line.setRuleId(rule.getId());
            line.setStatutoryCode(rule.getStatutoryCode());
            line.setEligibilityCeiling(isEsi(rule) ? StatutoryPayrollRules.ESI_MONTHLY_WAGE_CEILING : null);
            line.setRoundingMode(roundingMode);
            line.setRuleName(rule.getName()); line.setCategory(rule.getCategory()); line.setKind(rule.getKind());
            line.setValueType(rule.getValueType()); line.setRuleValue(rule.getValue()); line.setBasedOn(rule.getBasedOn());
            line.setMaxCap(rule.getMaxCap()); line.setProrateFixed(rule.getProrateFixed());
            line.setProrationRatio(activeDayRatio(period, employmentStart, employmentEnd)); line.setBaseAmount(base);
            line.setCalculatedAmount(amount); line.setAmount(amount); line.setCreatedAt(OffsetDateTime.now()); lines.save(line);
        }
        return totals(companyId, item.getId());
    }

    @Transactional
    void copyRunLines(String companyId, String sourceItemId, String targetRunId, String targetItemId) {
        for (PayrollRuleLineEntity source : lines.findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(companyId, sourceItemId)) {
            PayrollRuleLineEntity copy = new PayrollRuleLineEntity();
            copy.setId(UUID.randomUUID().toString()); copy.setCompanyId(companyId); copy.setRunId(targetRunId);
            copy.setRunItemId(targetItemId); copy.setEmployeeId(source.getEmployeeId()); copy.setRuleId(source.getRuleId());
            copy.setStatutoryCode(source.getStatutoryCode()); copy.setEligibilityCeiling(source.getEligibilityCeiling());
            copy.setRoundingMode(source.getRoundingMode()); copy.setRuleName(source.getRuleName());
            copy.setCategory(source.getCategory()); copy.setKind(source.getKind()); copy.setValueType(source.getValueType());
            copy.setRuleValue(source.getRuleValue()); copy.setBasedOn(source.getBasedOn()); copy.setMaxCap(source.getMaxCap());
            copy.setProrateFixed(source.getProrateFixed()); copy.setProrationRatio(source.getProrationRatio());
            copy.setBaseAmount(source.getBaseAmount()); copy.setCalculatedAmount(source.getCalculatedAmount());
            copy.setAmount(source.getAmount()); copy.setAdjustmentReason(source.getAdjustmentReason());
            copy.setCreatedAt(OffsetDateTime.now()); lines.save(copy);
        }
    }

    /** Recalculates only from the run's saved rule snapshot, never from subsequently edited live rules. */
    @Transactional
    Totals recalculateSnapshot(String companyId, String runId, PayrollRunItemEntity item, YearMonth period,
                               BigDecimal grossBeforeLop, BigDecimal grossEarned, BigDecimal statutoryWages) {
        List<PayrollRuleLineEntity> saved = lines.findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(companyId, item.getId());
        for (PayrollRuleLineEntity line : saved) {
            BigDecimal base = base(line.getBasedOn(), item.getBaseSalary(), grossBeforeLop, grossEarned, statutoryWages);
            BigDecimal recalculated = isEsi(line) && statutoryWages.compareTo(line.getEligibilityCeiling() == null
                    ? StatutoryPayrollRules.ESI_MONTHLY_WAGE_CEILING : line.getEligibilityCeiling()) > 0
                    ? ZERO : calculate(line.getValueType(), line.getRuleValue(), base, line.getMaxCap(),
                    Boolean.TRUE.equals(line.getProrateFixed()), zeroIfNull(line.getProrationRatio()), line.getRoundingMode());
            BigDecimal manualDelta = zeroIfNull(line.getAmount()).subtract(zeroIfNull(line.getCalculatedAmount()));
            line.setBaseAmount(base); line.setCalculatedAmount(recalculated);
            line.setAmount(money(recalculated.add(manualDelta).max(BigDecimal.ZERO)));
            lines.save(line);
        }
        return totals(companyId, item.getId());
    }

    @Transactional
    List<LineView> adjustLine(HrService.Person actor, String runId, String employeeId, String lineId, LineInput input) {
        requireOwner(actor);
        if (input == null || input.amount() == null || input.amount().signum() < 0 || input.amount().scale() > 2)
            throw badRequest("Enter a non-negative amount with up to two decimal places.");
        String reason = clean(input.reason(), 500);
        if (reason == null) throw badRequest("Enter a reason for the payroll line adjustment.");
        PayrollRuleLineEntity line = lines.findByIdAndCompanyIdAndRunIdAndEmployeeId(lineId, actor.companyId(), runId, employeeId)
                .orElseThrow(() -> notFound("Payroll rule line not found."));
        BigDecimal old = line.getAmount(); line.setAmount(money(input.amount())); line.setAdjustmentReason(reason); lines.save(line);
        audit(actor, "PAYROLL_RULE_LINE_ADJUSTED", lineId, line.getRuleName(), "employee=" + employeeId + "; old=" + old
                + "; new=" + line.getAmount() + "; reason=" + reason);
        return lineViews(actor.companyId(), line.getRunItemId(), line.getCategory());
    }

    List<LineView> deductions(String companyId, String runItemId) { return lineViews(companyId, runItemId, "employee_deduction"); }
    List<LineView> employerContributions(String companyId, String runItemId) { return lineViews(companyId, runItemId, "employer_contribution"); }
    Totals totals(String companyId, String runItemId) {
        BigDecimal employee = ZERO, employer = ZERO;
        for (PayrollRuleLineEntity line : lines.findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(companyId, runItemId)) {
            if ("employee_deduction".equals(line.getCategory())) employee = employee.add(zeroIfNull(line.getAmount()));
            else employer = employer.add(zeroIfNull(line.getAmount()));
        }
        return new Totals(money(employee), money(employer));
    }

    private List<LineView> lineViews(String companyId, String itemId, String category) {
        return lines.findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(companyId, itemId).stream()
                .filter(line -> category.equals(line.getCategory())).map(line -> new LineView(line.getId(), line.getRuleName(),
                        line.getCategory(), line.getKind(), line.getValueType(), line.getRuleValue(), line.getBasedOn(),
                        line.getBaseAmount(), line.getCalculatedAmount(), line.getAmount(), line.getRoundingMode(), line.getAdjustmentReason())).toList();
    }

    private RuleView view(String companyId, PayrollDeductionRuleEntity rule) {
        List<RuleAssignmentView> assignmentViews = assignments.findAllByCompanyIdAndRuleId(companyId, rule.getId()).stream()
                .map(row -> accounts.findByIdAndCompanyId(row.getEmployeeId(), companyId)
                        .map(person -> new RuleAssignmentView(person.getId(), person.getName(), Boolean.TRUE.equals(row.getIncluded()), row.getReason()))
                        .orElse(null)).filter(java.util.Objects::nonNull).toList();
        return new RuleView(rule.getId(), rule.getName(), rule.getCategory(), rule.getKind(), rule.getValueType(), rule.getValue(),
                rule.getBasedOn(), rule.getAppliesTo(), month(rule.getStartMonth()), month(rule.getEndMonth()), rule.getMaxCap(),
                Boolean.TRUE.equals(rule.getProrateFixed()), Boolean.TRUE.equals(rule.getActive()), rule.getStatutoryCode(),
                StatutoryPayrollRules.rate(rule.getStatutoryCode()) != null, assignmentViews, duplicateWarnings(companyId, rule));
    }

    private List<String> duplicateWarnings(String companyId, PayrollDeductionRuleEntity rule) {
        if (!Boolean.TRUE.equals(rule.getActive())) return List.of();
        List<String> warnings = new ArrayList<>();
        Set<String> current = assignedEmployeeIds(companyId, rule);
        for (PayrollDeductionRuleEntity other : rules.findAllByCompanyIdAndNameIgnoreCaseAndActiveTrue(companyId, rule.getName())) {
            if (other.getId().equals(rule.getId())) continue;
            Set<String> overlap = assignedEmployeeIds(companyId, other); overlap.retainAll(current);
            if (!overlap.isEmpty()) warnings.add("Another active rule with this name also applies to " + overlap.size() + " employee(s).");
        }
        return warnings.stream().distinct().toList();
    }

    private Set<String> assignedEmployeeIds(String companyId, PayrollDeductionRuleEntity rule) {
        List<AccountEntity> eligiblePeople = eligiblePeople(companyId);
        Map<String, Boolean> overrides = new HashMap<>();
        assignments.findAllByCompanyIdAndRuleId(companyId, rule.getId())
                .forEach(row -> overrides.put(row.getEmployeeId(), Boolean.TRUE.equals(row.getIncluded())));
        Set<String> result = new HashSet<>();
        for (AccountEntity person : eligiblePeople) {
            boolean included = overrides.getOrDefault(person.getId(), "all_employees".equals(rule.getAppliesTo()));
            if (included) result.add(person.getId());
        }
        return result;
    }

    private Set<String> eligibleEmployeeIds(String companyId) {
        return eligiblePeople(companyId).stream().map(AccountEntity::getId).collect(java.util.stream.Collectors.toSet());
    }

    private List<AccountEntity> eligiblePeople(String companyId) {
        return accounts.findAllByCompanyId(companyId).stream()
                .filter(person -> List.of("MANAGER", "EMPLOYEE").contains(person.getRole()))
                .filter(person -> List.of("ACTIVE", "ON_LEAVE").contains(person.getEmploymentStatus())).toList();
    }

    private List<String> includedEmployeeIds(PayrollDeductionRuleEntity rule) {
        return assignments.findAllByCompanyIdAndRuleId(rule.getCompanyId(), rule.getId()).stream()
                .filter(row -> Boolean.TRUE.equals(row.getIncluded())).map(PayrollDeductionAssignmentEntity::getEmployeeId).toList();
    }

    private void replaceAssignments(HrService.Person actor, PayrollDeductionRuleEntity rule, List<String> employeeIds, String reason) {
        List<PayrollDeductionAssignmentEntity> old = assignments.findAllByCompanyIdAndRuleId(actor.companyId(), rule.getId());
        assignments.deleteAll(old);
        if ("selected_employees".equals(rule.getAppliesTo())) {
            for (String employeeId : employeeIds) {
                PayrollDeductionAssignmentEntity row = new PayrollDeductionAssignmentEntity();
                row.setId(UUID.randomUUID().toString()); row.setCompanyId(actor.companyId()); row.setRuleId(rule.getId());
                row.setEmployeeId(employeeId); row.setIncluded(true); row.setReason(reason); row.setUpdatedBy(actor.id());
                row.setUpdatedAt(OffsetDateTime.now()); assignments.save(row);
            }
        }
    }

    private NormalizedRule normalize(RuleInput input, boolean allowRateOverride) {
        if (input == null) throw badRequest("Provide payroll rule details.");
        String name = clean(input.name(), 120);
        if (name == null) throw badRequest("Enter a rule name.");
        String category = lower(input.category()), kind = lower(input.kind()), valueType = lower(input.valueType());
        String basedOn = lowerOrNull(input.basedOn()), appliesTo = lower(input.appliesTo());
        String code = input.statutoryCode() == null ? null : input.statutoryCode().strip().toUpperCase(Locale.ROOT);
        if (!List.of("employee_deduction", "employer_contribution").contains(category)) throw badRequest("Choose an employee deduction or employer contribution.");
        if (!List.of("custom", "statutory_preset").contains(kind)) throw badRequest("Choose a supported payroll rule kind.");
        if (!List.of("percentage", "fixed").contains(valueType)) throw badRequest("Choose a percentage or fixed amount.");
        if (!List.of("all_employees", "selected_employees").contains(appliesTo)) throw badRequest("Choose all employees or selected employees.");
        if (input.value() == null || input.value().signum() <= 0 || input.value().scale() > 4) throw badRequest("Enter a rule value greater than zero with up to four decimal places.");
        if ("percentage".equals(valueType)) {
            if (basedOn == null || !List.of("basic", "gross_earned", "statutory_wages").contains(basedOn)) throw badRequest("Choose a base for percentage rules.");
            if (input.value().compareTo(new BigDecimal("100")) > 0) throw badRequest("Percentage values cannot exceed 100.");
        } else if (basedOn != null) throw badRequest("A fixed rule does not use a calculation base.");
        if ("fixed".equals(valueType) && input.value().scale() > 2) throw badRequest("Fixed amounts support up to two decimal places.");
        LocalDate start = parseMonth(input.startMonth(), true), end = parseMonth(input.endMonth(), false);
        if (start == null || (end != null && end.isBefore(start))) throw badRequest("End month must be the same as or later than start month.");
        BigDecimal cap = input.maxCap();
        if (cap != null && (cap.signum() <= 0 || cap.scale() > 2)) throw badRequest("Maximum cap must be a positive amount with up to two decimal places.");
        List<String> employeeIds = input.employeeIds() == null ? List.of() : input.employeeIds().stream().filter(id -> id != null && !id.isBlank()).distinct().toList();
        if ("all_employees".equals(appliesTo) && !employeeIds.isEmpty()) throw badRequest("Remove selected employees when the rule applies to everyone.");
        if ("selected_employees".equals(appliesTo) && employeeIds.isEmpty()) throw badRequest("Select at least one employee for this rule.");
        Boolean prorate = input.prorateFixed() != null && input.prorateFixed();
        if ("percentage".equals(valueType)) prorate = false;
        if (StatutoryPayrollRules.rate(code) != null) {
            String expectedCategory = StatutoryPayrollRules.ESI_EMPLOYEE.equals(code) ? "employee_deduction" : "employer_contribution";
            if (!"statutory_preset".equals(kind) || !expectedCategory.equals(category) || !"percentage".equals(valueType)
                    || !"statutory_wages".equals(basedOn)) throw badRequest("ESI presets require their locked category and statutory-wage base.");
            if (!"all_employees".equals(appliesTo)) throw badRequest("ESI presets must apply to all employees. Record any employee-specific exclusion with a reason.");
            if (!allowRateOverride && input.value().compareTo(StatutoryPayrollRules.rate(code)) != 0)
                throw badRequest("Create the ESI preset at its configured rate; an Owner can override it later with a reason.");
        } else if ("statutory_preset".equals(kind)) throw badRequest("Choose a supported statutory preset. PF and TDS are manual rules for now.");
        return new NormalizedRule(name, category, kind, valueType, input.value(), basedOn, appliesTo, employeeIds,
                start, end, cap, prorate, code);
    }

    private void apply(PayrollDeductionRuleEntity rule, NormalizedRule value) {
        rule.setName(value.name()); rule.setCategory(value.category()); rule.setKind(value.kind());
        rule.setValueType(value.valueType()); rule.setValue(value.value()); rule.setBasedOn(value.basedOn());
        rule.setAppliesTo(value.appliesTo()); rule.setStartMonth(value.start()); rule.setEndMonth(value.end());
        rule.setMaxCap(value.maxCap()); rule.setProrateFixed(value.prorateFixed()); rule.setStatutoryCode(value.statutoryCode());
    }

    private void validateEmployees(String companyId, List<String> employeeIds) {
        for (String id : employeeIds) accounts.findByIdAndCompanyId(id, companyId)
                .filter(person -> List.of("MANAGER", "EMPLOYEE").contains(person.getRole()))
                .orElseThrow(() -> badRequest("Every selected person must be a Manager or Employee in this company."));
    }

    private static boolean applies(PayrollDeductionRuleEntity rule, PayrollDeductionAssignmentEntity assignment) {
        if (assignment != null) return Boolean.TRUE.equals(assignment.getIncluded());
        return "all_employees".equals(rule.getAppliesTo());
    }

    private static boolean inWindow(PayrollDeductionRuleEntity rule, YearMonth period) {
        LocalDate first = period.atDay(1);
        return !first.isBefore(rule.getStartMonth()) && (rule.getEndMonth() == null || !first.isAfter(rule.getEndMonth()));
    }

    private static BigDecimal base(String basedOn, BigDecimal basic, BigDecimal grossBeforeLop,
                                   BigDecimal grossEarned, BigDecimal statutoryWages) {
        if (basedOn == null) return ZERO;
        return switch (basedOn) {
            case "basic" -> grossBeforeLop.signum() <= 0 ? ZERO : money(zeroIfNull(basic)
                    .multiply(grossEarned.max(BigDecimal.ZERO)).divide(grossBeforeLop, 8, RoundingMode.HALF_UP));
            case "gross_earned" -> money(grossEarned.max(BigDecimal.ZERO));
            case "statutory_wages" -> money(statutoryWages.max(BigDecimal.ZERO));
            default -> ZERO;
        };
    }

    private static BigDecimal calculate(String valueType, BigDecimal value, BigDecimal base, BigDecimal cap,
                                        boolean prorateFixed, BigDecimal activeRatio, String roundingMode) {
        BigDecimal amount;
        if ("percentage".equals(valueType)) amount = base.multiply(value).divide(new BigDecimal("100"), 8, RoundingMode.HALF_UP);
        else amount = prorateFixed ? value.multiply(activeRatio) : value;
        BigDecimal rounded = StatutoryPayrollRules.ROUND_CEILING_RUPEE.equals(roundingMode)
                ? amount.setScale(0, RoundingMode.CEILING).setScale(2, RoundingMode.UNNECESSARY) : money(amount);
        return money(cap == null ? rounded : rounded.min(cap));
    }

    private static BigDecimal activeDayRatio(YearMonth period, LocalDate start, LocalDate end) {
        LocalDate first = period.atDay(1), last = period.atEndOfMonth();
        LocalDate activeStart = start == null || start.isBefore(first) ? first : start;
        LocalDate activeEnd = end == null || end.isAfter(last) ? last : end;
        if (activeEnd.isBefore(activeStart)) return ZERO;
        long activeDays = activeEnd.toEpochDay() - activeStart.toEpochDay() + 1;
        return BigDecimal.valueOf(activeDays).divide(BigDecimal.valueOf(period.lengthOfMonth()), 8, RoundingMode.HALF_UP);
    }

    private static boolean isEsi(PayrollDeductionRuleEntity rule) { return isEsiCode(rule.getStatutoryCode()); }
    private static boolean isEsi(PayrollRuleLineEntity line) { return isEsiCode(line.getStatutoryCode()); }
    private static boolean isEsiCode(String code) { return StatutoryPayrollRules.ESI_EMPLOYEE.equals(code) || StatutoryPayrollRules.ESI_EMPLOYER.equals(code); }

    private PayrollDeductionRuleEntity ownedRule(String companyId, String ruleId) {
        PayrollDeductionRuleEntity rule = rules.findByIdAndCompanyId(ruleId, companyId)
                .orElseThrow(() -> notFound("Payroll rule not found."));
        if ("PAYLUME_ADVANCE".equals(rule.getStatutoryCode()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This managed recovery rule can only be changed through its advance or loan record.");
        return rule;
    }

    private void audit(HrService.Person actor, String action, String targetId, String label, String details) {
        // TODO hardening: review audit-event retention and integrity during the final hardening pass.
        CompanyAuditEventEntity event = new CompanyAuditEventEntity();
        event.setId(UUID.randomUUID().toString()); event.setCompanyId(actor.companyId()); event.setActorId(actor.id());
        event.setAction(action); event.setTargetId(targetId); event.setTargetLabel(label.length() > 120 ? label.substring(0, 120) : label);
        event.setDetails(details); event.setCreatedAt(OffsetDateTime.now()); auditEvents.save(event);
    }

    private static String describe(PayrollDeductionRuleEntity rule) {
        return "name=" + rule.getName() + ", category=" + rule.getCategory() + ", kind=" + rule.getKind()
                + ", value=" + rule.getValue() + " " + rule.getValueType() + ", base=" + rule.getBasedOn()
                + ", appliesTo=" + rule.getAppliesTo() + ", start=" + month(rule.getStartMonth()) + ", end=" + month(rule.getEndMonth())
                + ", cap=" + rule.getMaxCap() + ", prorateFixed=" + rule.getProrateFixed() + ", active=" + rule.getActive();
    }

    private static String month(LocalDate value) { return value == null ? null : YearMonth.from(value).toString(); }
    private static LocalDate parseMonth(String value, boolean required) {
        if (value == null || value.isBlank()) { if (required) throw badRequest("Choose the rule start month."); return null; }
        try { return YearMonth.parse(value.strip()).atDay(1); }
        catch (RuntimeException error) { throw badRequest("Use YYYY-MM for rule start and end months."); }
    }
    private static String lower(String value) { return value == null ? "" : value.strip().toLowerCase(Locale.ROOT); }
    private static String lowerOrNull(String value) { return value == null || value.isBlank() ? null : lower(value); }
    private static String clean(String value, int max) {
        if (value == null || value.isBlank()) return null;
        String result = value.strip(); if (result.length() > max) throw badRequest("A rule text field is longer than allowed."); return result;
    }
    private static BigDecimal money(BigDecimal value) { return (value == null ? ZERO : value).setScale(2, RoundingMode.HALF_UP); }
    private static BigDecimal zeroIfNull(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
    private static void requireOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can manage payroll rules.");
    }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }

    private record NormalizedRule(String name, String category, String kind, String valueType, BigDecimal value,
                                  String basedOn, String appliesTo, List<String> employeeIds, LocalDate start,
                                  LocalDate end, BigDecimal maxCap, Boolean prorateFixed, String statutoryCode) {}
}
