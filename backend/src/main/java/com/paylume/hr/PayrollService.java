package com.paylume.hr;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.paylume.hr.entity.AccountEntity;
import com.paylume.hr.entity.AttendanceRecordEntity;
import com.paylume.hr.entity.AttendanceMonthEntity;
import com.paylume.hr.entity.AttendanceEditHistoryEntity;
import com.paylume.hr.entity.CompanyAuditEventEntity;
import com.paylume.hr.entity.CompanyEntity;
import com.paylume.hr.entity.EmployeePayComponentEntity;
import com.paylume.hr.entity.EmployeeProfileEntity;
import com.paylume.hr.entity.PayrollRunEntity;
import com.paylume.hr.entity.PayrollRunItemEntity;
import com.paylume.hr.entity.PayrollSettingsEntity;
import com.paylume.hr.repository.AccountRepository;
import com.paylume.hr.repository.AttendanceRecordRepository;
import com.paylume.hr.repository.AttendanceMonthRepository;
import com.paylume.hr.repository.AttendanceEditHistoryRepository;
import com.paylume.hr.repository.CompanyAuditEventRepository;
import com.paylume.hr.repository.CompanyRepository;
import com.paylume.hr.repository.EmployeePayComponentRepository;
import com.paylume.hr.repository.EmployeeProfileRepository;
import com.paylume.hr.repository.PayrollRunItemRepository;
import com.paylume.hr.repository.PayrollRunRepository;
import com.paylume.hr.repository.PayrollSettingsRepository;

@Service
class PayrollService {
    record Settings(String legalName, String stateCode, String currency, BigDecimal lopDayDivisor,
                    boolean ptEnabled, BigDecimal ptSalaryThreshold, BigDecimal ptMonthlyAmount,
                    BigDecimal ptFebruaryAmount, boolean lwfEnabled, BigDecimal lwfEmployeeAmount,
                    BigDecimal lwfEmployerAmount, int lwfDeductionMonth, BigDecimal employeeDeductionWarningPercent,
                    String statutoryRoundingMode) {}
    record SettingsInput(String legalName, String stateCode, String currency, BigDecimal lopDayDivisor,
                         Boolean ptEnabled, BigDecimal ptSalaryThreshold, BigDecimal ptMonthlyAmount,
                         BigDecimal ptFebruaryAmount, Boolean lwfEnabled, BigDecimal lwfEmployeeAmount,
                         BigDecimal lwfEmployerAmount, Integer lwfDeductionMonth, BigDecimal employeeDeductionWarningPercent,
                         String statutoryRoundingMode) {}
    record AttendanceRecord(String id, String employeeId, String employeeName, LocalDate workDate,
                            LocalTime checkIn, LocalTime checkOut, String status, String note,
                            OffsetDateTime updatedAt, String source, String confirmedBy, OffsetDateTime confirmedAt) {}
    record AttendanceMonth(int year, int month, String status, String confirmedBy, OffsetDateTime confirmedAt, OffsetDateTime lockedAt) {}
    record UnconfirmedEmployee(String employeeId, String employeeName, String managerName, String reason) {}
    record AttendanceReadiness(int year, int month, String status, List<UnconfirmedEmployee> unconfirmed, boolean canLock) {}
    record AttendanceEdit(String id, String employeeName, LocalDate workDate, String oldStatus, String newStatus,
                         String oldCheckIn, String newCheckIn, String oldCheckOut, String newCheckOut,
                         String oldNote, String newNote, String oldSource, String newSource,
                         String oldConfirmedBy, String newConfirmedBy, OffsetDateTime oldConfirmedAt,
                         OffsetDateTime newConfirmedAt, String editedBy, OffsetDateTime editedAt) {}
    record AttendanceInput(LocalDate workDate, LocalTime checkIn, LocalTime checkOut, String status, String note) {}
    record PayComponent(String id, String employeeId, String name, String componentType,
                        BigDecimal monthlyAmount, String statutoryCode, boolean countsAsWages, boolean active) {}
    record PayComponentInput(String name, String componentType, BigDecimal monthlyAmount, String statutoryCode,
                             Boolean countsAsWages) {}
    record PayrollRun(String id, int periodYear, int periodMonth, String currency, String status,
                      int employeeCount, BigDecimal grossTotal, BigDecimal netTotal,
                      OffsetDateTime createdAt, OffsetDateTime approvedAt, OffsetDateTime paidAt,
                      boolean needsRecalculation, long deductionWarningCount) {}
    record PayrollItem(String id, String employeeId, String employeeName, String workEmail,
                       BigDecimal baseSalary, BigDecimal recurringEarnings, BigDecimal variableEarnings,
                       BigDecimal lopDays, BigDecimal lopDeduction, BigDecimal professionalTax,
                       BigDecimal lwfEmployee, BigDecimal recurringDeductions, BigDecimal taxWithheld,
                       BigDecimal otherDeductions, BigDecimal employerContributions, BigDecimal grossPay,
                       BigDecimal statutoryWages, BigDecimal employeeRuleDeductions, BigDecimal employerRuleContributions,
                       List<PayrollDeductionRulesService.LineView> deductionLines,
                       List<PayrollDeductionRulesService.LineView> employerContributionLines,
                       boolean deductionsOverLimit, BigDecimal netPay, String notes) {}
    record PayrollAdjustment(BigDecimal variableEarnings, BigDecimal lopDays,
                             BigDecimal taxWithheld, BigDecimal otherDeductions, String notes) {}
    record Payslip(String id, String employeeId, String employeeName, String workEmail,
                   String companyName, String legalName, String currency, int periodYear, int periodMonth,
                   BigDecimal baseSalary, BigDecimal recurringEarnings, BigDecimal variableEarnings,
                   BigDecimal grossPay, BigDecimal statutoryWages, BigDecimal lopDays, BigDecimal lopDeduction, BigDecimal professionalTax,
                   BigDecimal lwfEmployee, BigDecimal recurringDeductions, BigDecimal taxWithheld,
                   BigDecimal otherDeductions, BigDecimal netPay, BigDecimal employerContributions,
                   List<PayrollDeductionRulesService.LineView> deductionLines,
                   List<PayrollDeductionRulesService.LineView> employerContributionLines,
                   OffsetDateTime paidAt) {}

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");
    private final AccountRepository accounts;
    private final AttendanceRecordRepository attendanceRecords;
    private final AttendanceMonthRepository attendanceMonths;
    private final AttendanceEditHistoryRepository attendanceHistory;
    private final CompanyAuditEventRepository auditEvents;
    private final EmployeePayComponentRepository payComponents;
    private final EmployeeProfileRepository employeeProfiles;
    private final PayrollRunRepository payrollRuns;
    private final PayrollRunItemRepository payrollRunItems;
    private final PayrollSettingsRepository payrollSettings;
    private final CompanyRepository companies;
    private final HrService hr;
    private final CompanyWorkScheduleService workSchedules;
    private final PayrollDeductionRulesService deductionRules;

    PayrollService(AccountRepository accounts, AttendanceRecordRepository attendanceRecords,
                   AttendanceMonthRepository attendanceMonths, AttendanceEditHistoryRepository attendanceHistory,
                   CompanyAuditEventRepository auditEvents,
                   EmployeePayComponentRepository payComponents, EmployeeProfileRepository employeeProfiles,
                   PayrollRunRepository payrollRuns, PayrollRunItemRepository payrollRunItems,
                   PayrollSettingsRepository payrollSettings, CompanyRepository companies, HrService hr,
                   CompanyWorkScheduleService workSchedules, PayrollDeductionRulesService deductionRules) {
        this.accounts = accounts;
        this.attendanceRecords = attendanceRecords;
        this.attendanceMonths = attendanceMonths;
        this.attendanceHistory = attendanceHistory;
        this.auditEvents = auditEvents;
        this.payComponents = payComponents;
        this.employeeProfiles = employeeProfiles;
        this.payrollRuns = payrollRuns;
        this.payrollRunItems = payrollRunItems;
        this.payrollSettings = payrollSettings;
        this.companies = companies;
        this.hr = hr;
        this.workSchedules = workSchedules;
        this.deductionRules = deductionRules;
    }

    List<AttendanceRecord> attendance(HrService.Person actor, int year, int month) {
        YearMonth period = period(year, month);
        switch (actor.role()) {
            case COMPANY_ADMIN, MANAGER, EMPLOYEE -> { }
            default -> throw forbidden("Platform Owner cannot access company attendance.");
        }
        Map<String, AccountEntity> people = accounts.findAllByCompanyId(actor.companyId()).stream()
                .collect(java.util.stream.Collectors.toMap(AccountEntity::getId, account -> account));
        return attendanceRecords.findAllByCompanyIdAndWorkDateBetween(actor.companyId(), period.atDay(1), period.atEndOfMonth()).stream()
                .filter(record -> visibleAttendance(actor, record, people))
                .filter(record -> people.containsKey(record.getEmployeeId()))
                .map(record -> toAttendance(record, people.get(record.getEmployeeId()), people))
                .sorted(java.util.Comparator.comparing(AttendanceRecord::employeeName).thenComparing(AttendanceRecord::workDate))
                .toList();
    }

    @Transactional
    AttendanceRecord saveAttendance(HrService.Person actor, String employeeId, AttendanceInput input) {
        if (actor.role() == HrService.Role.OWNER) throw forbidden("Platform Owner cannot access company attendance.");
        if (input.workDate() == null || input.workDate().isAfter(LocalDate.now(BUSINESS_ZONE))) throw badRequest("Attendance date must be today or earlier.");
        YearMonth period = YearMonth.from(input.workDate());
        AttendanceMonthEntity month = writableMonth(actor.companyId(), period);
        String status = input.status() == null ? "PRESENT" : input.status().strip().toUpperCase(Locale.ROOT);
        if (!List.of("PRESENT", "ABSENT", "HALF_DAY", "ON_PAID_LEAVE", "ON_UNPAID_LEAVE", "HOLIDAY", "WEEKLY_OFF").contains(status))
            throw badRequest("Choose a supported attendance status.");
        boolean self = actor.id().equals(employeeId);
        if (!self) {
            if (actor.role() == HrService.Role.EMPLOYEE) throw forbidden("Employees can only update their own attendance.");
            AccountEntity employee = accounts.findByIdAndCompanyId(employeeId, actor.companyId()).orElse(null);
            if (employee == null || !List.of("MANAGER", "EMPLOYEE").contains(employee.getRole())
                    || (actor.role() == HrService.Role.MANAGER && !actor.id().equals(employee.getManagerId()))) {
                throw forbidden("You can update attendance only for your own direct reports.");
            }
        }
        if (self && !"OPEN".equals(month.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "You can edit your attendance only while the month is open.");
        if ("PRESENT".equals(status) && input.checkIn() != null && input.checkOut() != null && input.checkOut().isBefore(input.checkIn())) {
            throw badRequest("Check-out time must be after check-in time.");
        }
        if (!"PRESENT".equals(status) && (input.checkIn() != null || input.checkOut() != null)) {
            throw badRequest("Check-in times are only used for a present day.");
        }
        if (self && actor.employmentStatus() != HrService.EmploymentStatus.ACTIVE) throw forbidden("Only active employees can record attendance.");
        AttendanceRecordEntity record = attendanceRecords.findByCompanyIdAndEmployeeIdAndWorkDate(actor.companyId(), employeeId, input.workDate())
                .orElseGet(AttendanceRecordEntity::new);
        if (record.getId() == null) {
            record.setId(UUID.randomUUID().toString());
            record.setCompanyId(actor.companyId());
            record.setEmployeeId(employeeId);
            record.setWorkDate(input.workDate());
        }
        rememberAttendanceEdit(actor, record, status, input);
        record.setCheckIn(input.checkIn()); record.setCheckOut(input.checkOut()); record.setStatus(status);
        record.setNote(clean(input.note(), 500)); record.setUpdatedBy(actor.id()); record.setUpdatedAt(OffsetDateTime.now());
        record.setSource(self ? "SELF" : actor.role() == HrService.Role.MANAGER ? "MANAGER" : "OWNER");
        record.setConfirmedBy(null); record.setConfirmedAt(null);
        attendanceRecords.save(record);
        month.setStatus("OPEN"); month.setConfirmedBy(null); month.setConfirmedAt(null); month.setUpdatedAt(OffsetDateTime.now());
        attendanceMonths.save(month);
        AccountEntity employee = accounts.findByIdAndCompanyId(employeeId, actor.companyId()).orElseThrow(() -> notFound("Employee not found."));
        return toAttendance(record, employee, Map.of());
    }

    @Transactional
    AttendanceMonth attendanceMonth(HrService.Person actor, int year, int month) {
        rejectPlatformOwner(actor);
        YearMonth period = period(year, month);
        return monthDto(loadOrCreateMonth(actor.companyId(), period), period);
    }

    @Transactional
    AttendanceReadiness attendanceReadiness(HrService.Person actor, int year, int month) {
        requireCompanyOwner(actor);
        YearMonth period = period(year, month);
        return readiness(actor.companyId(), period);
    }

    @Transactional
    AttendanceReadiness attendanceTeamReadiness(HrService.Person actor, int year, int month) {
        if (actor.role() != HrService.Role.MANAGER && actor.role() != HrService.Role.COMPANY_ADMIN)
            throw forbidden("Only a Manager or Company Owner can view the attendance confirmation list.");
        YearMonth period = period(year, month);
        AttendanceReadiness companyReadiness = readiness(actor.companyId(), period);
        if (actor.role() == HrService.Role.COMPANY_ADMIN) return companyReadiness;
        List<UnconfirmedEmployee> team = companyReadiness.unconfirmed().stream()
                .filter(person -> accounts.findByIdAndCompanyId(person.employeeId(), actor.companyId())
                        .map(employee -> actor.id().equals(employee.getManagerId())).orElse(false))
                .toList();
        return new AttendanceReadiness(year, month, companyReadiness.status(), team, team.isEmpty());
    }

    @Transactional
    AttendanceMonth confirmAttendance(HrService.Person actor, int year, int month) {
        rejectPlatformOwner(actor);
        if (actor.role() != HrService.Role.MANAGER && actor.role() != HrService.Role.COMPANY_ADMIN)
            throw forbidden("Only a Manager can confirm their team’s attendance.");
        YearMonth period = period(year, month);
        AttendanceMonthEntity state = writableMonth(actor.companyId(), period);
        List<AccountEntity> people = accounts.findAllByCompanyId(actor.companyId());
        Map<String, AccountEntity> byId = people.stream().collect(java.util.stream.Collectors.toMap(AccountEntity::getId, p -> p));
        List<AttendanceRecordEntity> rows = attendanceRecords.findAllByCompanyIdAndWorkDateBetween(actor.companyId(), period.atDay(1), period.atEndOfMonth());
        OffsetDateTime now = OffsetDateTime.now();
        List<AttendanceRecordEntity> scopedRows = new java.util.ArrayList<>();
        for (AttendanceRecordEntity row : rows) {
            AccountEntity employee = byId.get(row.getEmployeeId());
            if (employee == null || (actor.role() == HrService.Role.MANAGER && !actor.id().equals(employee.getManagerId()))) continue;
            row.setConfirmedBy(actor.id()); row.setConfirmedAt(now);
            scopedRows.add(row);
        }
        attendanceRecords.saveAll(scopedRows);
        AttendanceReadiness readiness = readiness(actor.companyId(), period);
        state.setStatus(readiness.unconfirmed().isEmpty() ? "CONFIRMED" : "OPEN");
        state.setConfirmedBy(readiness.unconfirmed().isEmpty() ? actor.id() : null);
        state.setConfirmedAt(readiness.unconfirmed().isEmpty() ? now : null);
        state.setUpdatedAt(now);
        attendanceMonths.save(state);
        return monthDto(state, period);
    }

    List<AttendanceEdit> attendanceHistory(HrService.Person actor, int year, int month) {
        rejectPlatformOwner(actor);
        YearMonth period = period(year, month);
        Map<String, AccountEntity> people = accounts.findAllByCompanyId(actor.companyId()).stream()
                .collect(java.util.stream.Collectors.toMap(AccountEntity::getId, person -> person));
        return attendanceHistory.findTop200ByCompanyIdAndWorkDateBetweenOrderByEditedAtDesc(actor.companyId(), period.atDay(1), period.atEndOfMonth())
                .stream().filter(change -> {
                    AccountEntity employee = people.get(change.getEmployeeId());
                    return employee != null && (actor.role() == HrService.Role.COMPANY_ADMIN
                            || (actor.role() == HrService.Role.MANAGER && (actor.id().equals(employee.getManagerId()) || actor.id().equals(employee.getId())))
                            || actor.id().equals(employee.getId()));
                }).map(change -> new AttendanceEdit(change.getId(), people.get(change.getEmployeeId()).getName(), change.getWorkDate(),
                        change.getOldStatus(), change.getNewStatus(), text(change.getOldCheckIn()), text(change.getNewCheckIn()),
                        text(change.getOldCheckOut()), text(change.getNewCheckOut()), change.getOldNote(), change.getNewNote(),
                        change.getOldSource(), change.getNewSource(),
                        people.containsKey(change.getOldConfirmedBy()) ? people.get(change.getOldConfirmedBy()).getName() : null,
                        people.containsKey(change.getNewConfirmedBy()) ? people.get(change.getNewConfirmedBy()).getName() : null,
                        change.getOldConfirmedAt(), change.getNewConfirmedAt(),
                        people.containsKey(change.getEditedBy()) ? people.get(change.getEditedBy()).getName() : "Unknown user",
                        change.getEditedAt())).toList();
    }

    @Transactional
    AttendanceMonth reopenAttendance(HrService.Person actor, int year, int month, String reason) {
        requireCompanyOwner(actor);
        String cleanReason = clean(reason, 500);
        if (cleanReason == null) throw badRequest("Enter a reason to reopen attendance.");
        YearMonth period = period(year, month);
        AttendanceMonthEntity state = loadOrCreateMonth(actor.companyId(), period);
        PayrollRunEntity run = payrollRuns.findByCompanyIdAndPeriodYearAndPeriodMonth(actor.companyId(), year, month).orElse(null);
        if (!"LOCKED".equals(state.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only locked attendance can be reopened.");
        if (run != null && !"DRAFT".equals(run.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a draft payroll month can be reopened and recalculated.");
        if (run != null) { run.setNeedsRecalculation(true); payrollRuns.save(run); }
        state.setStatus("OPEN"); state.setConfirmedBy(null); state.setConfirmedAt(null); state.setLockedAt(null); state.setUpdatedAt(OffsetDateTime.now());
        attendanceMonths.save(state);
        audit(actor, HrService.AuditAction.ATTENDANCE_MONTH_REOPENED, state.getId(), period.toString(), cleanReason);
        return monthDto(state, period);
    }

    @Transactional
    PayrollRun recalculateRun(HrService.Person actor, String runId) {
        requireCompanyOwner(actor);
        PayrollRunEntity run = storedRun(actor.companyId(), runId);
        if (!"DRAFT".equals(run.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a draft payroll run can be recalculated.");
        if (!Boolean.TRUE.equals(run.getNeedsRecalculation())) return run(actor.companyId(), runId);
        YearMonth period = YearMonth.of(run.getPeriodYear(), run.getPeriodMonth());
        AttendanceReadiness readiness = readiness(actor.companyId(), period);
        if (!readiness.unconfirmed().isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Confirm the attendance warning list before recalculating this payroll draft.");
        Settings config = loadSettings(actor.companyId());
        for (PayrollRunItemEntity item : payrollRunItems.findAllByCompanyIdAndRunId(actor.companyId(), runId)) {
            BigDecimal lop = attendanceLop(actor.companyId(), item.getEmployeeId(), period);
            BigDecimal gross = money(item.getBaseSalary().add(item.getRecurringEarnings()).add(item.getVariableEarnings()));
            BigDecimal lopDeduction = lopAmount(gross, lop, config.lopDayDivisor());
            BigDecimal statutoryWages = item.getStatutoryWages();
            if (statutoryWages != null) {
                BigDecimal wageComponents = zeroIfNull(item.getWageComponentsBeforeLop()).add(item.getVariableEarnings());
                statutoryWages = calculateStatutoryWages(gross, wageComponents, lopDeduction);
                item.setStatutoryWages(statutoryWages);
            }
            BigDecimal pt = professionalTax(config, period, gross.subtract(lopDeduction));
            PayrollDeductionRulesService.Totals ruleTotals = deductionRules.recalculateSnapshot(actor.companyId(), runId,
                    item, period, gross, gross.subtract(lopDeduction), zeroIfNull(statutoryWages));
            BigDecimal net = money(gross.subtract(lopDeduction).subtract(pt).subtract(item.getLwfEmployee())
                    .subtract(item.getRecurringDeductions()).subtract(item.getTaxWithheld()).subtract(item.getOtherDeductions())
                    .subtract(ruleTotals.employeeDeductions()));
            if (net.signum() < 0) throw badRequest("Recalculation creates a negative net pay for " + item.getEmployeeName() + ". Review the payroll row.");
            item.setLopDays(lop); item.setLopDeduction(lopDeduction); item.setProfessionalTax(pt); item.setGrossPay(gross); item.setNetPay(net);
        }
        run.setNeedsRecalculation(false); payrollRuns.save(run);
        AttendanceMonthEntity state = writableMonth(actor.companyId(), period);
        state.setStatus("LOCKED"); state.setLockedAt(OffsetDateTime.now()); state.setUpdatedAt(OffsetDateTime.now()); attendanceMonths.save(state);
        return run(actor.companyId(), runId);
    }

    List<PayComponent> components(HrService.Person actor, String employeeId) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN && !actor.id().equals(employeeId)) {
            throw forbidden("You can view only your own pay components.");
        }
        return payComponents.findAllByCompanyIdAndEmployeeIdOrderByComponentTypeAscNameAsc(actor.companyId(), employeeId).stream()
                .map(this::toComponent).toList();
    }

    @Transactional
    PayComponent addComponent(HrService.Person actor, String employeeId, PayComponentInput input) {
        requireCompanyOwner(actor);
        String type = input.componentType() == null ? "" : input.componentType().strip().toUpperCase(Locale.ROOT);
        if (!List.of("EARNING", "EMPLOYEE_DEDUCTION", "EMPLOYER_CONTRIBUTION").contains(type)) throw badRequest("Choose an earning, employee deduction, or employer contribution.");
        if (!"EARNING".equals(type) && Boolean.TRUE.equals(input.countsAsWages())) throw badRequest("Only earning components can count toward statutory wages.");
        if (input.monthlyAmount() == null || input.monthlyAmount().signum() < 0 || input.monthlyAmount().scale() > 2) throw badRequest("Enter a monthly amount with up to two decimal places.");
        if (clean(input.name(), 100) == null) throw badRequest("Enter a component name.");
        requireCompanyEmployee(actor, employeeId);
        String id = UUID.randomUUID().toString();
        String code = clean(input.statutoryCode(), 20);
        EmployeePayComponentEntity component = new EmployeePayComponentEntity();
        component.setId(id); component.setCompanyId(actor.companyId()); component.setEmployeeId(employeeId);
        component.setName(clean(input.name(), 100)); component.setComponentType(type); component.setMonthlyAmount(money(input.monthlyAmount()));
        component.setStatutoryCode(code); component.setActive(true);
        component.setCountsAsWages("EARNING".equals(type) && (input.countsAsWages() == null
                ? defaultCountsAsWages(component.getName(), code) : input.countsAsWages()));
        return toComponent(payComponents.save(component));
    }

    @Transactional
    void updateComponentWageClassification(HrService.Person actor, String componentId, Boolean countsAsWages) {
        requireCompanyOwner(actor);
        if (countsAsWages == null) throw badRequest("Choose whether this component counts as wages.");
        EmployeePayComponentEntity component = payComponents.findByIdAndCompanyId(componentId, actor.companyId())
                .orElseThrow(() -> notFound("Pay component not found."));
        if (!"EARNING".equals(component.getComponentType()) && countsAsWages) throw badRequest("Only earning components can count toward statutory wages.");
        boolean previous = Boolean.TRUE.equals(component.getCountsAsWages());
        component.setCountsAsWages(countsAsWages);
        payComponents.save(component);
        if (previous != countsAsWages) {
            audit(actor, HrService.AuditAction.PAY_COMPONENT_WAGE_FLAG_CHANGED, componentId, component.getName(),
                    "Counts as wages changed from " + previous + " to " + countsAsWages + ". New payroll drafts will use this classification.");
        }
    }

    @Transactional
    void removeComponent(HrService.Person actor, String componentId) {
        requireCompanyOwner(actor);
        payComponents.findByIdAndCompanyId(componentId, actor.companyId()).ifPresent(component -> {
            component.setActive(false); payComponents.save(component);
        });
    }

    @Transactional
    Settings settings(HrService.Person actor) {
        requireCompanyOwner(actor);
        ensureSettings(actor.companyId());
        return loadSettings(actor.companyId());
    }

    @Transactional
    Settings updateSettings(HrService.Person actor, SettingsInput input) {
        requireCompanyOwner(actor);
        if (input == null || input.lopDayDivisor() == null || input.lopDayDivisor().signum() <= 0 || input.lopDayDivisor().compareTo(new BigDecimal("31")) > 0)
            throw badRequest("Choose a loss-of-pay divisor between 1 and 31 days.");
        String state = input.stateCode() == null ? "KA" : input.stateCode().strip().toUpperCase(Locale.ROOT);
        if (!state.matches("[A-Z]{2}")) throw badRequest("Use a two-letter state code, such as KA.");
        String currency = input.currency() == null ? "INR" : input.currency().strip().toUpperCase(Locale.ROOT);
        if (!currency.matches("[A-Z]{3}")) throw badRequest("Enter a three-letter currency code.");
        int lwfMonth = input.lwfDeductionMonth() == null ? 12 : input.lwfDeductionMonth();
        if (lwfMonth < 1 || lwfMonth > 12) throw badRequest("Choose a valid Labour Welfare Fund deduction month.");
        if (input.employeeDeductionWarningPercent() == null || input.employeeDeductionWarningPercent().signum() < 0
                || input.employeeDeductionWarningPercent().compareTo(new BigDecimal("100")) > 0)
            throw badRequest("Set the deduction warning percentage between 0 and 100.");
        String roundingMode = input.statutoryRoundingMode() == null ? StatutoryPayrollRules.ROUND_HALF_UP_2_DECIMALS
                : input.statutoryRoundingMode().strip().toUpperCase(Locale.ROOT);
        if (!List.of(StatutoryPayrollRules.ROUND_HALF_UP_2_DECIMALS, StatutoryPayrollRules.ROUND_CEILING_RUPEE).contains(roundingMode))
            throw badRequest("Choose a supported statutory rounding mode.");
        ensureSettings(actor.companyId());
        PayrollSettingsEntity settings = payrollSettings.findById(actor.companyId()).orElseThrow(() -> notFound("Payroll settings not found."));
        settings.setLegalName(clean(input.legalName(), 160)); settings.setStateCode(state); settings.setCurrency(currency);
        settings.setLopDayDivisor(input.lopDayDivisor()); settings.setPtEnabled(Boolean.TRUE.equals(input.ptEnabled()));
        settings.setPtSalaryThreshold(nonNegative(input.ptSalaryThreshold(), "PT salary threshold"));
        settings.setPtMonthlyAmount(nonNegative(input.ptMonthlyAmount(), "Monthly PT amount"));
        settings.setPtFebruaryAmount(nonNegative(input.ptFebruaryAmount(), "February PT amount"));
        settings.setLwfEnabled(Boolean.TRUE.equals(input.lwfEnabled()));
        settings.setLwfEmployeeAmount(nonNegative(input.lwfEmployeeAmount(), "Employee LWF contribution"));
        settings.setLwfEmployerAmount(nonNegative(input.lwfEmployerAmount(), "Employer LWF contribution"));
        settings.setLwfDeductionMonth(lwfMonth);
        settings.setEmployeeDeductionWarningPercent(nonNegative(input.employeeDeductionWarningPercent(), "Employee deduction warning percentage"));
        settings.setStatutoryRoundingMode(roundingMode);
        settings.setUpdatedAt(OffsetDateTime.now());
        payrollSettings.save(settings);
        return loadSettings(actor.companyId());
    }

    @Transactional
    PayrollRun createRun(HrService.Person actor, int year, int month, boolean acknowledgeUnconfirmedAttendance) {
        requireCompanyOwner(actor);
        YearMonth period = period(year, month);
        if (period.isAfter(YearMonth.now(BUSINESS_ZONE))) throw badRequest("A payroll run cannot be created for a future month.");
        AttendanceReadiness readiness = readiness(actor.companyId(), period);
        if (!readiness.unconfirmed().isEmpty() && !acknowledgeUnconfirmedAttendance)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Attendance is not fully confirmed. Review the warning and acknowledge it before continuing.");
        ensureSettings(actor.companyId());
        if (payrollRuns.existsByCompanyIdAndPeriodYearAndPeriodMonth(actor.companyId(), year, month))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A payroll run already exists for this month.");
        Map<String, EmployeeProfileEntity> profiles = employeeProfiles.findAllByCompanyId(actor.companyId()).stream()
                .collect(java.util.stream.Collectors.toMap(EmployeeProfileEntity::getEmployeeId, profile -> profile));
        List<PayEmployee> employees = accounts.findAllByCompanyId(actor.companyId()).stream()
                .filter(employee -> List.of("MANAGER", "EMPLOYEE").contains(employee.getRole()))
                .filter(employee -> List.of("ACTIVE", "ON_LEAVE").contains(employee.getEmploymentStatus()))
                .filter(employee -> employee.getStartDate() == null || !employee.getStartDate().isAfter(period.atEndOfMonth()))
                .filter(employee -> employee.getEndDate() == null || !employee.getEndDate().isBefore(period.atDay(1)))
                .map(employee -> {
                    EmployeeProfileEntity profile = profiles.get(employee.getId());
                    return new PayEmployee(employee.getId(), employee.getName(), employee.getEmail(), employee.getEmploymentStatus(),
                            employee.getStartDate(), employee.getEndDate(), profile == null ? null : profile.getSalaryAmount(),
                            profile == null ? null : profile.getPayFrequency());
                }).sorted(java.util.Comparator.comparing(PayEmployee::name)).toList();
        List<PayEmployee> configured = employees.stream().filter(employee -> employee.salaryAmount() != null
                && employee.salaryAmount().signum() > 0 && employee.payFrequency() != null
                && employee.payFrequency().toUpperCase(Locale.ROOT).startsWith("MONTH")).toList();
        if (configured.isEmpty()) throw badRequest("Add a monthly salary to at least one active Employee or Manager before creating a payroll run.");
        Settings config = loadSettings(actor.companyId());
        String runId = UUID.randomUUID().toString();
        PayrollRunEntity payrollRun = new PayrollRunEntity();
        payrollRun.setId(runId); payrollRun.setCompanyId(actor.companyId()); payrollRun.setPeriodYear(year);
        payrollRun.setPeriodMonth(month); payrollRun.setCurrency(config.currency()); payrollRun.setStatus("DRAFT");
        payrollRun.setCreatedBy(actor.id()); payrollRun.setCreatedAt(OffsetDateTime.now()); payrollRun.setNeedsRecalculation(false);
        payrollRuns.save(payrollRun);
        for (PayEmployee employee : configured) {
            BigDecimal earning = componentTotal(actor.companyId(), employee.id(), "EARNING");
            BigDecimal wageComponentsBeforeLop = money(employee.salaryAmount()
                    .add(componentWageTotal(actor.companyId(), employee.id())));
            BigDecimal employeeDeduction = componentTotal(actor.companyId(), employee.id(), "EMPLOYEE_DEDUCTION");
            BigDecimal employerContribution = componentTotal(actor.companyId(), employee.id(), "EMPLOYER_CONTRIBUTION");
            BigDecimal gross = money(employee.salaryAmount().add(earning));
            BigDecimal lop = attendanceLop(actor.companyId(), employee.id(), period);
            BigDecimal lopDeduction = lopAmount(gross, lop, config.lopDayDivisor());
            BigDecimal statutoryWages = calculateStatutoryWages(gross, wageComponentsBeforeLop, lopDeduction);
            BigDecimal pt = professionalTax(config, period, gross.subtract(lopDeduction));
            BigDecimal lwfEmployee = Boolean.TRUE.equals(config.lwfEnabled()) && month == config.lwfDeductionMonth()
                    && employeeActiveOn(employee, period.atEndOfMonth()) ? config.lwfEmployeeAmount() : ZERO;
            BigDecimal lwfEmployer = lwfEmployee.signum() > 0 ? config.lwfEmployerAmount() : ZERO;
            BigDecimal net = money(gross.subtract(lopDeduction).subtract(pt).subtract(lwfEmployee).subtract(employeeDeduction));
            if (net.signum() < 0) throw badRequest("A payroll deduction exceeds gross pay for " + employee.name() + ". Review the employee’s monthly components.");
            PayrollRunItemEntity item = new PayrollRunItemEntity();
            item.setId(UUID.randomUUID().toString()); item.setCompanyId(actor.companyId()); item.setRunId(runId);
            item.setEmployeeId(employee.id()); item.setEmployeeName(employee.name()); item.setWorkEmail(employee.email());
            item.setBaseSalary(money(employee.salaryAmount())); item.setRecurringEarnings(earning); item.setVariableEarnings(ZERO);
            item.setLopDays(lop); item.setLopDeduction(lopDeduction); item.setProfessionalTax(pt); item.setLwfEmployee(lwfEmployee);
            item.setRecurringDeductions(employeeDeduction); item.setTaxWithheld(ZERO); item.setOtherDeductions(ZERO);
            item.setEmployerContributions(money(employerContribution.add(lwfEmployer))); item.setGrossPay(gross);
            item.setStatutoryWages(statutoryWages); item.setWageComponentsBeforeLop(wageComponentsBeforeLop); item.setNetPay(net);
            item.setCreatedAt(OffsetDateTime.now());
            payrollRunItems.save(item);
            PayrollDeductionRulesService.Totals ruleTotals = deductionRules.createRunLines(actor.companyId(), runId, item,
                    period, gross, gross.subtract(lopDeduction), statutoryWages, employee.startDate(), employee.endDate(),
                    config.statutoryRoundingMode());
            net = money(net.subtract(ruleTotals.employeeDeductions()));
            if (net.signum() < 0) throw badRequest("Payroll deductions create negative net pay for " + employee.name() + ". Review the rule lines.");
            item.setNetPay(net); payrollRunItems.save(item);
        }
        AttendanceMonthEntity monthState = loadOrCreateMonth(actor.companyId(), period);
        monthState.setStatus("LOCKED"); monthState.setLockedAt(OffsetDateTime.now()); monthState.setUpdatedAt(OffsetDateTime.now());
        attendanceMonths.save(monthState);
        if (!readiness.unconfirmed().isEmpty()) {
            audit(actor, HrService.AuditAction.ATTENDANCE_WARNING_ACKNOWLEDGED, runId, period.toString(),
                    "Owner acknowledged " + readiness.unconfirmed().size() + " unconfirmed employees before creating payroll.");
        }
        return run(actor.companyId(), runId);
    }

    @Transactional
    PayrollItem adjustItem(HrService.Person actor, String runId, String employeeId, PayrollAdjustment input) {
        requireCompanyOwner(actor);
        PayrollRun run = run(actor.companyId(), runId);
        if (!"DRAFT".equals(run.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a draft payroll run can be edited.");
        if (input == null || input.variableEarnings() == null || input.lopDays() == null || input.taxWithheld() == null || input.otherDeductions() == null)
            throw badRequest("Provide variable earnings, loss-of-pay days, tax withheld, and other deductions.");
        if (input.variableEarnings().signum() < 0 || input.lopDays().signum() < 0 || input.taxWithheld().signum() < 0 || input.otherDeductions().signum() < 0)
            throw badRequest("Payroll values cannot be negative.");
        Settings settings = loadSettings(actor.companyId());
        PayrollRunItemEntity stored = storedItem(actor.companyId(), runId, employeeId);
        PayrollItem current = toItem(stored);
        if (input.lopDays().compareTo(settings.lopDayDivisor()) > 0) throw badRequest("Loss-of-pay days cannot exceed the configured divisor.");
        BigDecimal gross = money(current.baseSalary().add(current.recurringEarnings()).add(input.variableEarnings()));
        BigDecimal lopDeduction = lopAmount(gross, input.lopDays(), settings.lopDayDivisor());
        BigDecimal wageComponentsBeforeLop = zeroIfNull(stored.getWageComponentsBeforeLop());
        if (stored.getStatutoryWages() == null && wageComponentsBeforeLop.signum() == 0) {
            wageComponentsBeforeLop = money(stored.getBaseSalary().add(componentWageTotal(actor.companyId(), employeeId)));
        }
        BigDecimal statutoryWages = calculateStatutoryWages(gross,
                money(wageComponentsBeforeLop.add(input.variableEarnings())), lopDeduction);
        PayrollDeductionRulesService.Totals ruleTotals = deductionRules.recalculateSnapshot(actor.companyId(), runId,
                stored, YearMonth.of(run.periodYear(), run.periodMonth()), gross, gross.subtract(lopDeduction), statutoryWages);
        BigDecimal pt = professionalTax(settings, YearMonth.of(run.periodYear(), run.periodMonth()), gross.subtract(lopDeduction));
        BigDecimal lwfEmployee = current.lwfEmployee();
        BigDecimal employeeDeductions = current.recurringDeductions();
        BigDecimal totalDeductions = lopDeduction.add(pt).add(lwfEmployee).add(employeeDeductions)
                .add(input.taxWithheld()).add(input.otherDeductions()).add(ruleTotals.employeeDeductions());
        BigDecimal net = money(gross.subtract(totalDeductions));
        if (net.signum() < 0) throw badRequest("Total deductions cannot exceed pay after loss-of-pay adjustment.");
        stored.setVariableEarnings(money(input.variableEarnings())); stored.setLopDays(input.lopDays());
        stored.setLopDeduction(lopDeduction); stored.setProfessionalTax(pt); stored.setTaxWithheld(money(input.taxWithheld()));
        stored.setOtherDeductions(money(input.otherDeductions())); stored.setGrossPay(gross);
        stored.setWageComponentsBeforeLop(wageComponentsBeforeLop); stored.setStatutoryWages(statutoryWages); stored.setNetPay(net);
        stored.setNotes(clean(input.notes(), 500));
        payrollRunItems.save(stored);
        return item(actor.companyId(), runId, employeeId);
    }

    @Transactional
    PayrollItem adjustRuleLine(HrService.Person actor, String runId, String employeeId, String lineId,
                               PayrollDeductionRulesService.LineInput input) {
        requireCompanyOwner(actor);
        PayrollRun run = run(actor.companyId(), runId);
        if (!"DRAFT".equals(run.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a draft payroll run can be edited.");
        PayrollRunItemEntity stored = storedItem(actor.companyId(), runId, employeeId);
        deductionRules.adjustLine(actor, runId, employeeId, lineId, input);
        PayrollDeductionRulesService.Totals totals = deductionRules.totals(actor.companyId(), stored.getId());
        BigDecimal net = calculateNetAfterRuleDeductions(stored, totals.employeeDeductions());
        if (net.signum() < 0) throw badRequest("This adjustment would make net pay negative. Reduce the employee deduction amount.");
        stored.setNetPay(net); payrollRunItems.save(stored);
        return item(actor.companyId(), runId, employeeId);
    }

    @Transactional
    PayrollRun approve(HrService.Person actor, String runId) {
        requireCompanyOwner(actor);
        PayrollRun run = run(actor.companyId(), runId);
        PayrollRunEntity stored = storedRun(actor.companyId(), runId);
        if (!"DRAFT".equals(run.status()) || run.employeeCount() == 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a non-empty draft run can be approved.");
        if (Boolean.TRUE.equals(stored.getNeedsRecalculation())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Recalculate this payroll draft after the attendance changes before approval.");
        if (payrollRunItems.findAllByCompanyIdAndRunId(actor.companyId(), runId).stream()
                .anyMatch(item -> item.getNetPay() == null || item.getNetPay().signum() < 0))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Resolve negative employee net pay before approving this payroll run.");
        stored.setStatus("APPROVED"); stored.setApprovedBy(actor.id()); stored.setApprovedAt(OffsetDateTime.now());
        payrollRuns.save(stored);
        return run(actor.companyId(), runId);
    }

    @Transactional
    PayrollRun markPaid(HrService.Person actor, String runId) {
        requireCompanyOwner(actor);
        PayrollRun run = run(actor.companyId(), runId);
        if (!"APPROVED".equals(run.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Approve the payroll run before marking it paid.");
        PayrollRunEntity stored = storedRun(actor.companyId(), runId);
        stored.setStatus("PAID"); stored.setPaidAt(OffsetDateTime.now());
        payrollRuns.save(stored);
        return run(actor.companyId(), runId);
    }

    List<PayrollRun> runs(HrService.Person actor) {
        requireCompanyOwner(actor);
        return payrollRuns.findAllByCompanyIdOrderByPeriodYearDescPeriodMonthDesc(actor.companyId()).stream()
                .map(run -> toRun(run, payrollRunItems.findAllByCompanyIdAndRunId(actor.companyId(), run.getId()))).toList();
    }

    List<PayrollItem> runItems(HrService.Person actor, String runId) {
        requireCompanyOwner(actor);
        run(actor.companyId(), runId);
        return payrollRunItems.findAllByCompanyIdAndRunIdOrderByEmployeeNameAsc(actor.companyId(), runId).stream()
                .map(this::toItem).toList();
    }

    List<Payslip> myPayslips(HrService.Person actor) {
        if (actor.companyId() == null) return List.of();
        CompanyEntity company = companies.findById(actor.companyId()).orElseThrow(() -> notFound("Company not found."));
        String legalName = payrollSettings.findById(actor.companyId()).map(PayrollSettingsEntity::getLegalName).orElse(null);
        return payrollRuns.findAllByCompanyIdOrderByPeriodYearDescPeriodMonthDesc(actor.companyId()).stream()
                .filter(run -> "PAID".equals(run.getStatus()))
                .flatMap(run -> payrollRunItems.findAllByCompanyIdAndRunId(actor.companyId(), run.getId()).stream()
                        .filter(item -> actor.id().equals(item.getEmployeeId())).map(item -> toPayslip(item, run, company, legalName)))
                .toList();
    }

    Payslip payslip(HrService.Person actor, String itemId) {
        PayrollRunItemEntity item = actor.role() == HrService.Role.COMPANY_ADMIN
                ? payrollRunItems.findByIdAndCompanyId(itemId, actor.companyId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payslip not found."))
                : payrollRunItems.findByIdAndCompanyIdAndEmployeeId(itemId, actor.companyId(), actor.id())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payslip not found."));
        PayrollRunEntity run = payrollRuns.findByIdAndCompanyId(item.getRunId(), actor.companyId())
                .filter(value -> "PAID".equals(value.getStatus()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payslip not found."));
        CompanyEntity company = companies.findById(actor.companyId()).orElseThrow(() -> notFound("Company not found."));
        String legalName = payrollSettings.findById(actor.companyId()).map(PayrollSettingsEntity::getLegalName).orElse(null);
        return toPayslip(item, run, company, legalName);
    }

    private record PayEmployee(String id, String name, String email, String employmentStatus,
                               LocalDate startDate, LocalDate endDate, BigDecimal salaryAmount, String payFrequency) {}

    private Settings loadSettings(String companyId) {
        PayrollSettingsEntity settings = payrollSettings.findById(companyId).orElseThrow(() -> notFound("Payroll settings not found."));
        return new Settings(settings.getLegalName(), settings.getStateCode(), settings.getCurrency(), settings.getLopDayDivisor(),
                Boolean.TRUE.equals(settings.getPtEnabled()), settings.getPtSalaryThreshold(), settings.getPtMonthlyAmount(),
                settings.getPtFebruaryAmount(), Boolean.TRUE.equals(settings.getLwfEnabled()), settings.getLwfEmployeeAmount(),
                settings.getLwfEmployerAmount(), settings.getLwfDeductionMonth(),
                settings.getEmployeeDeductionWarningPercent() == null ? new BigDecimal("50") : settings.getEmployeeDeductionWarningPercent(),
                settings.getStatutoryRoundingMode() == null ? StatutoryPayrollRules.ROUND_HALF_UP_2_DECIMALS : settings.getStatutoryRoundingMode());
    }

    private void ensureSettings(String companyId) {
        if (!payrollSettings.existsById(companyId)) {
            PayrollSettingsEntity settings = new PayrollSettingsEntity();
            settings.setCompanyId(companyId);
            payrollSettings.save(settings);
        }
    }

    private BigDecimal componentTotal(String companyId, String employeeId, String type) {
        BigDecimal amount = payComponents.findAllByCompanyIdAndEmployeeIdAndActiveTrueAndComponentType(companyId, employeeId, type)
                .stream().map(EmployeePayComponentEntity::getMonthlyAmount).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return money(amount);
    }

    private BigDecimal componentWageTotal(String companyId, String employeeId) {
        return money(payComponents.findAllByCompanyIdAndEmployeeIdAndActiveTrueAndComponentType(companyId, employeeId, "EARNING")
                .stream().filter(component -> Boolean.TRUE.equals(component.getCountsAsWages()))
                .map(EmployeePayComponentEntity::getMonthlyAmount).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private static boolean defaultCountsAsWages(String name, String statutoryCode) {
        String normalizedName = name == null ? "" : name.strip().toLowerCase(Locale.ROOT);
        String normalizedCode = statutoryCode == null ? "" : statutoryCode.strip().toUpperCase(Locale.ROOT);
        return List.of("basic", "basic pay", "basic salary", "dearness allowance", "da").contains(normalizedName)
                || List.of("BASIC", "DA").contains(normalizedCode);
    }

    private static BigDecimal calculateStatutoryWages(BigDecimal remunerationBeforeLop,
                                                       BigDecimal wageComponentsBeforeLop,
                                                       BigDecimal lopDeduction) {
        // Statutory wage-base formula; confirm with CA before relying on it for statutory filing.
        BigDecimal total = money(remunerationBeforeLop);
        BigDecimal earned = money(total.subtract(zeroIfNull(lopDeduction)).max(BigDecimal.ZERO));
        if (total.signum() <= 0 || earned.signum() <= 0) return ZERO;
        BigDecimal earnedWageComponents = money(zeroIfNull(wageComponentsBeforeLop)
                .multiply(earned).divide(total, 8, RoundingMode.HALF_UP));
        BigDecimal minimumWageBase = money(earned.multiply(new BigDecimal("0.50")));
        return money(earnedWageComponents.max(minimumWageBase));
    }

    private BigDecimal attendanceLop(String companyId, String employeeId, YearMonth period) {
        var weeklyOffDays = workSchedules.daysFor(companyId);
        BigDecimal days = attendanceRecords.findAllByCompanyIdAndEmployeeIdAndWorkDateBetween(companyId, employeeId,
                        period.atDay(1), period.atEndOfMonth()).stream()
                .filter(record -> !weeklyOffDays.contains(record.getWorkDate().getDayOfWeek()))
                .map(record -> switch (record.getStatus()) {
                    case "ABSENT", "ON_UNPAID_LEAVE" -> BigDecimal.ONE;
                    case "HALF_DAY" -> new BigDecimal("0.5");
                    default -> BigDecimal.ZERO;
                }).reduce(BigDecimal.ZERO, BigDecimal::add);
        return days.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal professionalTax(Settings settings, YearMonth period, BigDecimal salary) {
        if (!settings.ptEnabled() || !"KA".equalsIgnoreCase(settings.stateCode()) || salary.compareTo(settings.ptSalaryThreshold()) < 0) return ZERO;
        return money(period.getMonthValue() == 2 ? settings.ptFebruaryAmount() : settings.ptMonthlyAmount());
    }

    private boolean employeeActiveOn(PayEmployee employee, LocalDate date) {
        return (employee.startDate() == null || !employee.startDate().isAfter(date))
                && (employee.endDate() == null || !employee.endDate().isBefore(date));
    }

    private BigDecimal lopAmount(BigDecimal gross, BigDecimal days, BigDecimal divisor) {
        if (days.signum() == 0) return ZERO;
        return money(gross.multiply(days).divide(divisor, 2, RoundingMode.HALF_UP));
    }

    private PayrollRun run(String company, String id) {
        PayrollRunEntity stored = payrollRuns.findByIdAndCompanyId(id, company)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll run not found."));
        return toRun(stored, payrollRunItems.findAllByCompanyIdAndRunId(company, id));
    }

    private PayrollItem item(String company, String run, String employee) {
        return toItem(storedItem(company, run, employee));
    }

    private void requireCompanyEmployee(HrService.Person actor, String employeeId) {
        AccountEntity employee = accounts.findByIdAndCompanyId(employeeId, actor.companyId()).orElse(null);
        if (employee == null || !List.of("MANAGER", "EMPLOYEE").contains(employee.getRole()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found.");
    }

    private PayrollRunEntity storedRun(String companyId, String runId) {
        return payrollRuns.findByIdAndCompanyId(runId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll run not found."));
    }

    private PayrollRunItemEntity storedItem(String companyId, String runId, String employeeId) {
        return payrollRunItems.findByCompanyIdAndRunIdAndEmployeeId(companyId, runId, employeeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee payroll row not found."));
    }

    private boolean visibleAttendance(HrService.Person actor, AttendanceRecordEntity record, Map<String, AccountEntity> people) {
        if (actor.role() == HrService.Role.COMPANY_ADMIN) return true;
        AccountEntity employee = people.get(record.getEmployeeId());
        if (employee == null) return false;
        if (actor.role() == HrService.Role.MANAGER) return actor.id().equals(employee.getId()) || actor.id().equals(employee.getManagerId());
        return actor.role() == HrService.Role.EMPLOYEE && actor.id().equals(employee.getId());
    }

    private AttendanceRecord toAttendance(AttendanceRecordEntity record, AccountEntity employee, Map<String, AccountEntity> people) {
        return new AttendanceRecord(record.getId(), record.getEmployeeId(), employee.getName(), record.getWorkDate(),
                record.getCheckIn(), record.getCheckOut(), record.getStatus(), record.getNote(), record.getUpdatedAt(),
                record.getSource(), people.containsKey(record.getConfirmedBy())
                        ? people.get(record.getConfirmedBy()).getName() : null, record.getConfirmedAt());
    }

    private PayComponent toComponent(EmployeePayComponentEntity component) {
        return new PayComponent(component.getId(), component.getEmployeeId(), component.getName(), component.getComponentType(),
                component.getMonthlyAmount(), component.getStatutoryCode(), Boolean.TRUE.equals(component.getCountsAsWages()),
                Boolean.TRUE.equals(component.getActive()));
    }

    private PayrollItem toItem(PayrollRunItemEntity item) {
        PayrollDeductionRulesService.Totals totals = deductionRules.totals(item.getCompanyId(), item.getId());
        BigDecimal threshold = payrollSettings.findById(item.getCompanyId())
                .map(PayrollSettingsEntity::getEmployeeDeductionWarningPercent).orElse(new BigDecimal("50"));
        BigDecimal grossEarned = zeroIfNull(item.getGrossPay()).subtract(zeroIfNull(item.getLopDeduction())).max(BigDecimal.ZERO);
        BigDecimal otherEmployeeDeductions = zeroIfNull(item.getProfessionalTax()).add(zeroIfNull(item.getLwfEmployee()))
                .add(zeroIfNull(item.getRecurringDeductions())).add(zeroIfNull(item.getTaxWithheld()))
                .add(zeroIfNull(item.getOtherDeductions())).add(totals.employeeDeductions());
        boolean overLimit = grossEarned.signum() > 0 && otherEmployeeDeductions.multiply(new BigDecimal("100"))
                .compareTo(grossEarned.multiply(zeroIfNull(threshold))) > 0;
        return new PayrollItem(item.getId(), item.getEmployeeId(), item.getEmployeeName(), item.getWorkEmail(), item.getBaseSalary(),
                item.getRecurringEarnings(), item.getVariableEarnings(), item.getLopDays(), item.getLopDeduction(),
                item.getProfessionalTax(), item.getLwfEmployee(), item.getRecurringDeductions(), item.getTaxWithheld(),
                item.getOtherDeductions(), item.getEmployerContributions(), item.getGrossPay(), item.getStatutoryWages(),
                totals.employeeDeductions(), totals.employerContributions(), deductionRules.deductions(item.getCompanyId(), item.getId()),
                deductionRules.employerContributions(item.getCompanyId(), item.getId()), overLimit, item.getNetPay(), item.getNotes());
    }

    private BigDecimal calculateNetAfterRuleDeductions(PayrollRunItemEntity item, BigDecimal ruleDeductions) {
        return money(zeroIfNull(item.getGrossPay()).subtract(zeroIfNull(item.getLopDeduction()))
                .subtract(zeroIfNull(item.getProfessionalTax())).subtract(zeroIfNull(item.getLwfEmployee()))
                .subtract(zeroIfNull(item.getRecurringDeductions())).subtract(zeroIfNull(item.getTaxWithheld()))
                .subtract(zeroIfNull(item.getOtherDeductions())).subtract(zeroIfNull(ruleDeductions)));
    }

    private PayrollRun toRun(PayrollRunEntity run, List<PayrollRunItemEntity> items) {
        BigDecimal gross = items.stream().map(PayrollRunItemEntity::getGrossPay).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal net = items.stream().map(PayrollRunItemEntity::getNetPay).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PayrollRun(run.getId(), run.getPeriodYear(), run.getPeriodMonth(), run.getCurrency(), run.getStatus(),
                items.size(), money(gross), money(net), run.getCreatedAt(), run.getApprovedAt(), run.getPaidAt(),
                Boolean.TRUE.equals(run.getNeedsRecalculation()), items.stream().filter(item -> toItem(item).deductionsOverLimit()).count());
    }

    private AttendanceReadiness readiness(String companyId, YearMonth period) {
        List<AccountEntity> companyPeople = accounts.findAllByCompanyId(companyId);
        Map<String, AccountEntity> byId = companyPeople.stream().collect(java.util.stream.Collectors.toMap(AccountEntity::getId, person -> person));
        Map<String, List<AttendanceRecordEntity>> byEmployee = attendanceRecords.findAllByCompanyIdAndWorkDateBetween(
                        companyId, period.atDay(1), period.atEndOfMonth()).stream()
                .collect(java.util.stream.Collectors.groupingBy(AttendanceRecordEntity::getEmployeeId));
        List<UnconfirmedEmployee> unconfirmed = companyPeople.stream()
                .filter(person -> List.of("MANAGER", "EMPLOYEE").contains(person.getRole()))
                .filter(person -> List.of("ACTIVE", "ON_LEAVE").contains(person.getEmploymentStatus()))
                .filter(person -> person.getStartDate() == null || !person.getStartDate().isAfter(period.atEndOfMonth()))
                .filter(person -> person.getEndDate() == null || !person.getEndDate().isBefore(period.atDay(1)))
                .filter(person -> {
                    List<AttendanceRecordEntity> rows = byEmployee.getOrDefault(person.getId(), List.of());
                    return rows.isEmpty() || rows.stream().anyMatch(row -> row.getConfirmedAt() == null || row.getConfirmedBy() == null);
                })
                .map(person -> new UnconfirmedEmployee(person.getId(), person.getName(),
                        byId.containsKey(person.getManagerId()) ? byId.get(person.getManagerId()).getName() : "—",
                        byEmployee.getOrDefault(person.getId(), List.of()).isEmpty() ? "No attendance recorded" : "Attendance needs confirmation"))
                .sorted(java.util.Comparator.comparing(UnconfirmedEmployee::employeeName)).toList();
        AttendanceMonthEntity state = attendanceMonths.findByCompanyIdAndPeriodYearAndPeriodMonth(companyId, period.getYear(), period.getMonthValue()).orElse(null);
        return new AttendanceReadiness(period.getYear(), period.getMonthValue(), state == null ? "OPEN" : state.getStatus(), unconfirmed, unconfirmed.isEmpty());
    }

    private AttendanceMonthEntity writableMonth(String companyId, YearMonth period) {
        AttendanceMonthEntity state = loadOrCreateMonth(companyId, period);
        if ("LOCKED".equals(state.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Attendance is locked because a payroll draft exists for this month.");
        return state;
    }

    private AttendanceMonthEntity loadOrCreateMonth(String companyId, YearMonth period) {
        return attendanceMonths.findByCompanyIdAndPeriodYearAndPeriodMonth(companyId, period.getYear(), period.getMonthValue())
                .orElseGet(() -> {
                    AttendanceMonthEntity state = new AttendanceMonthEntity();
                    state.setId(UUID.randomUUID().toString()); state.setCompanyId(companyId);
                    state.setPeriodYear(period.getYear()); state.setPeriodMonth(period.getMonthValue());
                    PayrollRunEntity priorRun = payrollRuns.findByCompanyIdAndPeriodYearAndPeriodMonth(companyId, period.getYear(), period.getMonthValue()).orElse(null);
                    state.setStatus(priorRun == null ? "OPEN" : "LOCKED");
                    if (priorRun != null) state.setLockedAt(priorRun.getCreatedAt());
                    state.setUpdatedAt(OffsetDateTime.now());
                    return attendanceMonths.save(state);
                });
    }

    private AttendanceMonth monthDto(AttendanceMonthEntity state, YearMonth period) {
        return state == null
                ? new AttendanceMonth(period.getYear(), period.getMonthValue(), "OPEN", null, null, null)
                : new AttendanceMonth(period.getYear(), period.getMonthValue(), state.getStatus(),
                        state.getConfirmedBy() == null ? null : accounts.findByIdAndCompanyId(state.getConfirmedBy(), state.getCompanyId())
                                .map(AccountEntity::getName).orElse(null),
                        state.getConfirmedAt(), state.getLockedAt());
    }

    private void rememberAttendanceEdit(HrService.Person actor, AttendanceRecordEntity old, String newStatus, AttendanceInput input) {
        AttendanceEditHistoryEntity change = new AttendanceEditHistoryEntity();
        change.setId(UUID.randomUUID().toString()); change.setCompanyId(actor.companyId()); change.setAttendanceRecordId(old.getId());
        change.setEmployeeId(old.getEmployeeId()); change.setWorkDate(old.getWorkDate()); change.setOldStatus(old.getStatus());
        change.setNewStatus(newStatus); change.setOldCheckIn(old.getCheckIn()); change.setNewCheckIn(input.checkIn());
        change.setOldCheckOut(old.getCheckOut()); change.setNewCheckOut(input.checkOut()); change.setOldNote(old.getNote());
        change.setNewNote(clean(input.note(), 500)); change.setOldSource(old.getSource());
        change.setNewSource(actor.id().equals(old.getEmployeeId()) ? "SELF" : actor.role() == HrService.Role.MANAGER ? "MANAGER" : "OWNER");
        change.setOldConfirmedBy(old.getConfirmedBy()); change.setNewConfirmedBy(null);
        change.setOldConfirmedAt(old.getConfirmedAt()); change.setNewConfirmedAt(null);
        change.setEditedBy(actor.id()); change.setEditedAt(OffsetDateTime.now()); attendanceHistory.save(change);
    }

    private void audit(HrService.Person actor, HrService.AuditAction action, String targetId, String targetLabel, String details) {
        // TODO hardening: review audit-event retention and integrity during the final hardening pass.
        CompanyAuditEventEntity event = new CompanyAuditEventEntity();
        event.setId(UUID.randomUUID().toString()); event.setCompanyId(actor.companyId()); event.setActorId(actor.id());
        event.setAction(action.name()); event.setTargetId(targetId); event.setTargetLabel(targetLabel.length() > 120 ? targetLabel.substring(0, 120) : targetLabel);
        event.setDetails(details); event.setCreatedAt(OffsetDateTime.now()); auditEvents.save(event);
    }

    private static String text(LocalTime value) { return value == null ? null : value.toString(); }

    private static void rejectPlatformOwner(HrService.Person actor) {
        if (actor.role() == HrService.Role.OWNER) throw forbidden("Platform Owner cannot access company attendance.");
    }

    private Payslip toPayslip(PayrollRunItemEntity item, PayrollRunEntity run, CompanyEntity company, String legalName) {
        return new Payslip(item.getId(), item.getEmployeeId(), item.getEmployeeName(), item.getWorkEmail(), company.getName(),
                legalName == null ? company.getName() : legalName, run.getCurrency(), run.getPeriodYear(),
                run.getPeriodMonth(), item.getBaseSalary(), item.getRecurringEarnings(), item.getVariableEarnings(), item.getGrossPay(),
                item.getStatutoryWages(),
                item.getLopDays(), item.getLopDeduction(), item.getProfessionalTax(), item.getLwfEmployee(),
                item.getRecurringDeductions(), item.getTaxWithheld(), item.getOtherDeductions(), item.getNetPay(),
                item.getEmployerContributions(), deductionRules.deductions(item.getCompanyId(), item.getId()),
                deductionRules.employerContributions(item.getCompanyId(), item.getId()), run.getPaidAt());
    }

    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }

    private static YearMonth period(int year, int month) {
        try { return YearMonth.of(year, month); }
        catch (RuntimeException error) { throw badRequest("Choose a valid payroll month and year."); }
    }

    private static BigDecimal money(BigDecimal amount) {
        return (amount == null ? ZERO : amount).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal zeroIfNull(BigDecimal amount) { return amount == null ? BigDecimal.ZERO : amount; }

    private static BigDecimal nonNegative(BigDecimal amount, String label) {
        if (amount == null || amount.signum() < 0 || amount.scale() > 2) throw badRequest("Enter a valid " + label + ".");
        return money(amount);
    }

    private static String clean(String value, int max) {
        if (value == null || value.isBlank()) return null;
        String result = value.strip();
        if (result.length() > max) throw badRequest("A text field is longer than allowed.");
        return result;
    }

    private static void requireCompanyOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN) throw forbidden("Only the Company Owner can manage payroll.");
    }

    private static ResponseStatusException forbidden(String message) { return new ResponseStatusException(HttpStatus.FORBIDDEN, message); }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}
