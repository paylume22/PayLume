package com.workharbor.hr;

import com.workharbor.hr.entity.CompanyAuditEventEntity;
import com.workharbor.hr.entity.EmployeePayrollDetailsEntity;
import com.workharbor.hr.entity.PayrollRunEntity;
import com.workharbor.hr.entity.PayrollRunItemEntity;
import com.workharbor.hr.entity.PayrollSettingsEntity;
import com.workharbor.hr.entity.PayrollStatutoryLineEntity;
import com.workharbor.hr.repository.AttendanceRecordRepository;
import com.workharbor.hr.repository.CompanyAuditEventRepository;
import com.workharbor.hr.repository.EmployeePayrollDetailsRepository;
import com.workharbor.hr.repository.PayrollRunItemRepository;
import com.workharbor.hr.repository.PayrollRunRepository;
import com.workharbor.hr.repository.PayrollStatutoryLineRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class PayrollStatutoryService {
    record Totals(BigDecimal employeeDeductions, BigDecimal employerContributions) {}
    record ExportFile(String filename, byte[] content) {}

    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final List<String> ESI_CODES = List.of("ESI_EMPLOYEE", "ESI_EMPLOYER");
    private static final List<String> PF_CODES = List.of("PF_EMPLOYEE", "PF_EPF_EMPLOYER", "PF_EPS_EMPLOYER", "PF_EDLI_EMPLOYER", "PF_ADMIN_EMPLOYER");

    private final PayrollStatutoryLineRepository lines;
    private final PayrollRunRepository runs;
    private final PayrollRunItemRepository items;
    private final EmployeePayrollDetailsRepository employeeDetails;
    private final AttendanceRecordRepository attendance;
    private final CompanyAuditEventRepository auditEvents;

    PayrollStatutoryService(PayrollStatutoryLineRepository lines, PayrollRunRepository runs,
            PayrollRunItemRepository items, EmployeePayrollDetailsRepository employeeDetails,
            AttendanceRecordRepository attendance, CompanyAuditEventRepository auditEvents) {
        this.lines = lines;
        this.runs = runs;
        this.items = items;
        this.employeeDetails = employeeDetails;
        this.attendance = attendance;
        this.auditEvents = auditEvents;
    }

    @Transactional
    Totals createRunLines(String companyId, String runId, PayrollRunItemEntity item, YearMonth period,
            PayrollSettingsEntity settings, BigDecimal statutoryWages) {
        BigDecimal wages = money(statutoryWages);
        BigDecimal daysWorked = daysWorked(companyId, item.getEmployeeId(), period);
        EmployeePayrollDetailsEntity personSettings = employeeDetails.findByCompanyIdAndEmployeeId(companyId, item.getEmployeeId()).orElse(null);
        boolean excludedFromEsi = personSettings != null && Boolean.TRUE.equals(personSettings.getEsiExcluded());
        if (Boolean.TRUE.equals(settings.getEsiEnabled()) && !excludedFromEsi) {
            boolean disabilityCeiling = personSettings != null && Boolean.TRUE.equals(personSettings.getEsiDisabledPerson());
            BigDecimal ceiling = disabilityCeiling
                    ? value(settings.getEsiDisabledPersonCeiling(), StatutoryPayrollRules.ESI_DISABLED_PERSON_WAGE_CEILING)
                    : value(settings.getEsiWageCeiling(), StatutoryPayrollRules.ESI_MONTHLY_WAGE_CEILING);
            boolean covered = wages.compareTo(ceiling) <= 0 || hasEsiCoverageInCurrentPeriod(companyId, item.getEmployeeId(), period);
            if (covered) {
                BigDecimal contributionBase = wages;
                BigDecimal dailyExemption = value(settings.getEsiDailyWageExemption(), StatutoryPayrollRules.ESI_DAILY_WAGE_EXEMPTION);
                add(companyId, runId, item, "ESI_EMPLOYEE", "ESI employee contribution", "employee_deduction",
                        value(settings.getEsiEmployeeRate(), StatutoryPayrollRules.ESI_EMPLOYEE_RATE), contributionBase, ceiling, true,
                        daysWorked, settings.getStatutoryRoundingMode(), dailyExemption, StatutoryPayrollRules.ESI_MONTHLY_RATED_DAYS);
                add(companyId, runId, item, "ESI_EMPLOYER", "ESI employer contribution", "employer_contribution",
                        value(settings.getEsiEmployerRate(), StatutoryPayrollRules.ESI_EMPLOYER_RATE), contributionBase, ceiling, true,
                        daysWorked, settings.getStatutoryRoundingMode(), null, 0);
            }
        }

        if (Boolean.TRUE.equals(settings.getPfEnabled())) {
            BigDecimal ceiling = settings.getPfWageCeiling();
            if (ceiling == null || ceiling.signum() <= 0)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Confirm a PF wage ceiling with your CA in Payroll settings before preparing payroll.");
            boolean actual = personSettings != null && Boolean.TRUE.equals(personSettings.getPfOnActualWages());
            BigDecimal pfBase = actual ? wages : wages.min(ceiling);
            BigDecimal epsBase = wages.min(ceiling);
            BigDecimal employeeRate = value(settings.getPfEmployeeRate(), StatutoryPayrollRules.PF_EMPLOYEE_RATE);
            BigDecimal employerRate = value(settings.getPfEmployerRate(), StatutoryPayrollRules.PF_EMPLOYER_RATE);
            BigDecimal epsRate = value(settings.getPfEpsRate(), StatutoryPayrollRules.PF_EPS_RATE);
            String rounding = settings.getStatutoryRoundingMode();
            add(companyId, runId, item, "PF_EMPLOYEE", "Employee provident fund", "employee_deduction",
                    employeeRate, pfBase, ceiling, actual, daysWorked, rounding, null, 0);
            add(companyId, runId, item, "PF_EPS_EMPLOYER", "Employer pension contribution (EPS)", "employer_contribution",
                    epsRate, epsBase, ceiling, false, daysWorked, rounding, null, 0);
            add(companyId, runId, item, "PF_EPF_EMPLOYER", "Employer provident fund (EPF)", "employer_contribution",
                    employerRate, pfBase, ceiling, actual, daysWorked, rounding, null, 0);
            add(companyId, runId, item, "PF_EDLI_EMPLOYER", "Employer EDLI contribution", "employer_contribution",
                    value(settings.getPfEdliRate(), StatutoryPayrollRules.PF_EDLI_RATE), epsBase, ceiling, false, daysWorked, rounding, null, 0);
            add(companyId, runId, item, "PF_ADMIN_EMPLOYER", "PF administration charge", "employer_contribution",
                    value(settings.getPfAdminRate(), StatutoryPayrollRules.PF_ADMIN_RATE), epsBase, ceiling, false, daysWorked, rounding, null, 0);
        }
        return totals(companyId, item.getId());
    }

    @Transactional
    Totals recalculateSnapshot(String companyId, PayrollRunItemEntity item, BigDecimal statutoryWages) {
        BigDecimal wages = money(statutoryWages);
        List<PayrollStatutoryLineEntity> saved = lines.findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(companyId, item.getId());
        Map<String, PayrollStatutoryLineEntity> byCode = new HashMap<>();
        saved.forEach(line -> byCode.put(line.getStatutoryCode(), line));
        BigDecimal epsRate = byCode.containsKey("PF_EPS_EMPLOYER") ? byCode.get("PF_EPS_EMPLOYER").getRate() : ZERO;
        for (PayrollStatutoryLineEntity line : saved) {
            BigDecimal manualDelta = value(line.getAmount(), ZERO).subtract(value(line.getCalculatedAmount(), ZERO));
            BigDecimal ceiling = line.getEligibilityCeiling();
            boolean capped = !Boolean.TRUE.equals(line.getContributionOnActual()) && ceiling != null;
            BigDecimal base = capped ? wages.min(ceiling) : wages;
            BigDecimal amount;
            switch (line.getStatutoryCode()) {
                case "PF_EPF_EMPLOYER" -> {
                    BigDecimal employerTotal = percent(base, line.getRate(), line.getRoundingMode());
                    BigDecimal epsBase = ceiling == null ? wages : wages.min(ceiling);
                    BigDecimal eps = percent(epsBase, epsRate, line.getRoundingMode());
                    amount = employerTotal.subtract(eps).max(ZERO);
                }
                case "PF_EDLI_EMPLOYER", "PF_ADMIN_EMPLOYER", "PF_EPS_EMPLOYER" -> {
                    base = ceiling == null ? wages : wages.min(ceiling);
                    amount = percent(base, line.getRate(), line.getRoundingMode());
                }
                default -> amount = percent(base, line.getRate(), line.getRoundingMode());
            }
            if ("ESI_EMPLOYEE".equals(line.getStatutoryCode()) && line.getEsiDailyWageExemption() != null
                    && line.getPeriodLengthDays() != null && line.getPeriodLengthDays() > 0
                    && wages.divide(BigDecimal.valueOf(line.getPeriodLengthDays()), 8, RoundingMode.HALF_UP)
                    .compareTo(line.getEsiDailyWageExemption()) <= 0) amount = ZERO;
            line.setBaseAmount(money(base));
            line.setCalculatedAmount(amount);
            line.setAmount(money(amount.add(manualDelta).max(ZERO)));
            lines.save(line);
        }
        return totals(companyId, item.getId());
    }

    @Transactional
    void copyRunLines(String companyId, String sourceRunItemId, String targetRunId, String targetRunItemId) {
        OffsetDateTime copiedAt = OffsetDateTime.now();
        for (PayrollStatutoryLineEntity source : lines.findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(companyId, sourceRunItemId)) {
            PayrollStatutoryLineEntity copy = new PayrollStatutoryLineEntity();
            copy.setId(UUID.randomUUID().toString());
            copy.setCompanyId(companyId);
            copy.setRunId(targetRunId);
            copy.setRunItemId(targetRunItemId);
            copy.setEmployeeId(source.getEmployeeId());
            copy.setEmployeeName(source.getEmployeeName());
            copy.setStatutoryCode(source.getStatutoryCode());
            copy.setRuleName(source.getRuleName());
            copy.setCategory(source.getCategory());
            copy.setRate(source.getRate());
            copy.setBasedOn(source.getBasedOn());
            copy.setBaseAmount(source.getBaseAmount());
            copy.setEligibilityCeiling(source.getEligibilityCeiling());
            copy.setContributionOnActual(source.getContributionOnActual());
            copy.setDaysWorked(source.getDaysWorked());
            copy.setEsiDailyWageExemption(source.getEsiDailyWageExemption());
            copy.setPeriodLengthDays(source.getPeriodLengthDays());
            copy.setRoundingMode(source.getRoundingMode());
            copy.setCalculatedAmount(source.getCalculatedAmount());
            copy.setAmount(source.getAmount());
            copy.setAdjustmentReason(source.getAdjustmentReason());
            copy.setCreatedAt(copiedAt);
            lines.save(copy);
        }
    }

    @Transactional
    void adjustLine(HrService.Person actor, String runId, String employeeId, String lineId,
            PayrollDeductionRulesService.LineInput input) {
        requireOwner(actor);
        if (input == null || input.amount() == null || input.amount().signum() < 0 || input.amount().scale() > 2)
            throw badRequest("Enter a non-negative amount with up to two decimal places.");
        String reason = input.reason() == null ? null : input.reason().strip();
        if (reason == null || reason.isBlank() || reason.length() > 500) throw badRequest("Enter a reason for the payroll line adjustment.");
        PayrollStatutoryLineEntity line = lines.findByIdAndCompanyIdAndRunIdAndEmployeeId(lineId, actor.companyId(), runId, employeeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll statutory line not found."));
        BigDecimal old = line.getAmount();
        line.setAmount(money(input.amount()));
        line.setAdjustmentReason(reason);
        lines.save(line);
        CompanyAuditEventEntity event = new CompanyAuditEventEntity();
        event.setId(UUID.randomUUID().toString()); event.setCompanyId(actor.companyId()); event.setActorId(actor.id());
        event.setAction("PAYROLL_STATUTORY_LINE_ADJUSTED"); event.setTargetId(lineId); event.setTargetLabel(line.getRuleName());
        event.setDetails("employee=" + employeeId + "; old=" + old + "; new=" + line.getAmount() + "; reason=" + reason);
        event.setCreatedAt(OffsetDateTime.now()); auditEvents.save(event);
    }

    boolean ownsLine(String companyId, String runId, String employeeId, String lineId) {
        return lines.findByIdAndCompanyIdAndRunIdAndEmployeeId(lineId, companyId, runId, employeeId).isPresent();
    }

    List<PayrollDeductionRulesService.LineView> deductions(String companyId, String itemId) {
        return views(companyId, itemId, "employee_deduction");
    }

    List<PayrollDeductionRulesService.LineView> employerContributions(String companyId, String itemId) {
        return views(companyId, itemId, "employer_contribution");
    }

    Totals totals(String companyId, String itemId) {
        BigDecimal employee = ZERO, employer = ZERO;
        for (PayrollStatutoryLineEntity line : lines.findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(companyId, itemId)) {
            if ("employee_deduction".equals(line.getCategory())) employee = employee.add(value(line.getAmount(), ZERO));
            else employer = employer.add(value(line.getAmount(), ZERO));
        }
        return new Totals(money(employee), money(employer));
    }

    @Transactional
    ExportFile report(HrService.Person actor, String runId, String type) {
        requireOwner(actor);
        PayrollRunEntity run = runs.findByIdAndCompanyId(runId, actor.companyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll run not found."));
        if (!List.of("APPROVED", "PAID").contains(run.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Approve the payroll run before exporting its statutory report.");
        String normalized = type == null ? "" : type.strip().toUpperCase(Locale.ROOT);
        List<String> codes = switch (normalized) {
            case "ESI" -> ESI_CODES;
            case "PF" -> PF_CODES;
            default -> throw badRequest("Choose ESI or PF for the report.");
        };
        List<PayrollStatutoryLineEntity> rows = lines.findAllByCompanyIdAndRunIdAndStatutoryCodeInOrderByEmployeeNameAsc(actor.companyId(), runId, codes);
        String csv = "ESI".equals(normalized) ? esiCsv(actor.companyId(), rows) : pfCsv(actor.companyId(), rows);
        CompanyAuditEventEntity event = new CompanyAuditEventEntity();
        event.setId(UUID.randomUUID().toString()); event.setCompanyId(actor.companyId()); event.setActorId(actor.id());
        event.setAction("STATUTORY_REPORT_EXPORTED"); event.setTargetId(runId); event.setTargetLabel(normalized + " report " + run.getPeriodYear() + "-" + run.getPeriodMonth());
        event.setDetails("type=" + normalized + "; lineCount=" + rows.size() + "; sensitive identifiers omitted from audit details.");
        event.setCreatedAt(OffsetDateTime.now()); auditEvents.save(event);
        String filename = "workharbor-" + normalized.toLowerCase(Locale.ROOT) + "-" + run.getPeriodYear() + "-" + String.format("%02d", run.getPeriodMonth()) + ".csv";
        return new ExportFile(filename, csv.getBytes(StandardCharsets.UTF_8));
    }

    private String esiCsv(String companyId, List<PayrollStatutoryLineEntity> rows) {
        Map<String, List<PayrollStatutoryLineEntity>> grouped = group(rows);
        StringBuilder csv = new StringBuilder("Employee Name,ESI IP Number,Days Worked,Wages,Employee Share,Employer Share\r\n");
        grouped.values().stream().sorted(Comparator.comparing(group -> group.getFirst().getEmployeeName())).forEach(group -> {
            PayrollStatutoryLineEntity first = group.getFirst();
            String ip = employeeDetails.findByCompanyIdAndEmployeeId(companyId, first.getEmployeeId())
                    .map(EmployeePayrollDetailsEntity::getEsiIpNumber).orElse("");
            csv.append(PayrollCsv.text(first.getEmployeeName())).append(',').append(PayrollCsv.identifier(ip, "ESI IP number")).append(',')
                    .append(number(first.getDaysWorked())).append(',').append(number(first.getBaseAmount())).append(',')
                    .append(number(amount(group, "ESI_EMPLOYEE"))).append(',').append(number(amount(group, "ESI_EMPLOYER"))).append("\r\n");
        });
        return csv.toString();
    }

    private String pfCsv(String companyId, List<PayrollStatutoryLineEntity> rows) {
        Map<String, List<PayrollStatutoryLineEntity>> grouped = group(rows);
        StringBuilder csv = new StringBuilder("Employee Name,UAN,Wages,Employee EPF,Employer EPF,Employer EPS,Employer EDLI,PF Admin Charge,Total Employer Share\r\n");
        grouped.values().stream().sorted(Comparator.comparing(group -> group.getFirst().getEmployeeName())).forEach(group -> {
            PayrollStatutoryLineEntity first = group.getFirst();
            String uan = employeeDetails.findByCompanyIdAndEmployeeId(companyId, first.getEmployeeId())
                    .map(EmployeePayrollDetailsEntity::getUan).orElse("");
            BigDecimal employee = amount(group, "PF_EMPLOYEE");
            BigDecimal epf = amount(group, "PF_EPF_EMPLOYER");
            BigDecimal eps = amount(group, "PF_EPS_EMPLOYER");
            BigDecimal edli = amount(group, "PF_EDLI_EMPLOYER");
            BigDecimal admin = amount(group, "PF_ADMIN_EMPLOYER");
            csv.append(PayrollCsv.text(first.getEmployeeName())).append(',').append(PayrollCsv.identifier(uan, "UAN")).append(',').append(number(first.getBaseAmount())).append(',')
                    .append(number(employee)).append(',').append(number(epf)).append(',').append(number(eps)).append(',')
                    .append(number(edli)).append(',').append(number(admin)).append(',').append(number(epf.add(eps).add(edli).add(admin))).append("\r\n");
        });
        return csv.toString();
    }

    private Map<String, List<PayrollStatutoryLineEntity>> group(List<PayrollStatutoryLineEntity> rows) {
        Map<String, List<PayrollStatutoryLineEntity>> grouped = new HashMap<>();
        rows.forEach(line -> grouped.computeIfAbsent(line.getEmployeeId(), ignored -> new ArrayList<>()).add(line));
        return grouped;
    }

    private BigDecimal amount(List<PayrollStatutoryLineEntity> group, String code) {
        return group.stream().filter(line -> code.equals(line.getStatutoryCode())).map(PayrollStatutoryLineEntity::getAmount)
                .map(value -> value == null ? ZERO : value).findFirst().orElse(ZERO);
    }

    private List<PayrollDeductionRulesService.LineView> views(String companyId, String itemId, String category) {
        return lines.findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(companyId, itemId).stream()
                .filter(line -> category.equals(line.getCategory()))
                .map(line -> new PayrollDeductionRulesService.LineView(line.getId(), line.getRuleName(), line.getCategory(),
                        "statutory_preset", "percentage", line.getRate(), line.getBasedOn(), line.getBaseAmount(),
                        line.getCalculatedAmount(), line.getAmount(), line.getRoundingMode(), line.getAdjustmentReason())).toList();
    }

    private void add(String companyId, String runId, PayrollRunItemEntity item, String code, String name,
            String category, BigDecimal rate, BigDecimal base, BigDecimal ceiling, boolean actual,
            BigDecimal daysWorked, String rounding, BigDecimal esiDailyWageExemption, int periodLengthDays) {
        PayrollStatutoryLineEntity line = new PayrollStatutoryLineEntity();
        line.setId(UUID.randomUUID().toString()); line.setCompanyId(companyId); line.setRunId(runId);
        line.setRunItemId(item.getId()); line.setEmployeeId(item.getEmployeeId()); line.setEmployeeName(item.getEmployeeName());
        line.setStatutoryCode(code); line.setRuleName(name); line.setCategory(category); line.setRate(rate);
        line.setBasedOn("statutory_wages"); line.setBaseAmount(money(base)); line.setEligibilityCeiling(ceiling);
        line.setContributionOnActual(actual); line.setDaysWorked(daysWorked);
        line.setEsiDailyWageExemption(esiDailyWageExemption);
        line.setPeriodLengthDays(periodLengthDays > 0 ? periodLengthDays : null);
        line.setRoundingMode(rounding == null ? StatutoryPayrollRules.ROUND_HALF_UP_2_DECIMALS : rounding);
        BigDecimal amount = percent(base, rate, line.getRoundingMode());
        if ("PF_EPF_EMPLOYER".equals(code)) {
            BigDecimal epsBase = ceiling == null ? base : base.min(ceiling);
            BigDecimal eps = percent(epsBase, itemRateForEps(companyId, item.getId()), line.getRoundingMode());
            amount = amount.subtract(eps).max(ZERO);
        }
        if ("ESI_EMPLOYEE".equals(code) && esiDailyWageExemption != null && periodLengthDays > 0
                && base.divide(BigDecimal.valueOf(periodLengthDays), 8, RoundingMode.HALF_UP)
                .compareTo(esiDailyWageExemption) <= 0) amount = ZERO;
        line.setCalculatedAmount(amount); line.setAmount(amount); line.setCreatedAt(OffsetDateTime.now());
        lines.save(line);
    }

    private BigDecimal itemRateForEps(String companyId, String itemId) {
        return lines.findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(companyId, itemId).stream()
                .filter(line -> "PF_EPS_EMPLOYER".equals(line.getStatutoryCode())).map(PayrollStatutoryLineEntity::getRate)
                .findFirst().orElse(ZERO);
    }

    private boolean hasEsiCoverageInCurrentPeriod(String companyId, String employeeId, YearMonth period) {
        YearMonth periodStart = period.getMonthValue() >= 4 && period.getMonthValue() <= 9
                ? YearMonth.of(period.getYear(), 4)
                : period.getMonthValue() >= 10 ? YearMonth.of(period.getYear(), 10) : YearMonth.of(period.getYear() - 1, 10);
        Map<String, PayrollRunEntity> companyRuns = new HashMap<>();
        runs.findAllByCompanyIdOrderByPeriodYearDescPeriodMonthDescRevisionDesc(companyId)
                .forEach(run -> companyRuns.put(run.getId(), run));
        return lines.findAllByCompanyIdAndEmployeeIdAndStatutoryCodeInOrderByCreatedAtAsc(companyId, employeeId, ESI_CODES).stream()
                .filter(line -> "ESI_EMPLOYER".equals(line.getStatutoryCode()))
                .map(line -> companyRuns.get(line.getRunId())).filter(java.util.Objects::nonNull)
                .anyMatch(run -> {
                    YearMonth paidPeriod = YearMonth.of(run.getPeriodYear(), run.getPeriodMonth());
                    return !paidPeriod.isBefore(periodStart) && paidPeriod.isBefore(period);
                });
    }

    private BigDecimal daysWorked(String companyId, String employeeId, YearMonth period) {
        return attendance.findAllByCompanyIdAndEmployeeIdAndWorkDateBetween(companyId, employeeId, period.atDay(1), period.atEndOfMonth()).stream()
                .map(record -> switch (record.getStatus()) {
                    case "PRESENT", "ON_PAID_LEAVE" -> BigDecimal.ONE;
                    case "HALF_DAY" -> new BigDecimal("0.5");
                    default -> ZERO;
                }).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal percent(BigDecimal base, BigDecimal rate, String rounding) {
        BigDecimal amount = value(base, ZERO).multiply(value(rate, ZERO)).divide(new BigDecimal("100"), 8, RoundingMode.HALF_UP);
        return StatutoryPayrollRules.ROUND_CEILING_RUPEE.equals(rounding)
                ? amount.setScale(0, RoundingMode.CEILING).setScale(2, RoundingMode.UNNECESSARY) : money(amount);
    }

    private static BigDecimal value(BigDecimal value, BigDecimal fallback) { return value == null ? fallback : value; }
    private static BigDecimal money(BigDecimal value) { return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP); }
    private String number(BigDecimal value) { return money(value).toPlainString(); }
    private void requireOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN || actor.companyId() == null)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can export statutory payroll reports.");
    }
    private ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}
