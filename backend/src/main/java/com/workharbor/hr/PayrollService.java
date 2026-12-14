package com.workharbor.hr;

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
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.workharbor.hr.entity.AccountEntity;
import com.workharbor.hr.entity.AttendanceRecordEntity;
import com.workharbor.hr.entity.AttendanceMonthEntity;
import com.workharbor.hr.entity.AttendanceEditHistoryEntity;
import com.workharbor.hr.entity.CompanyAuditEventEntity;
import com.workharbor.hr.entity.CompanyEntity;
import com.workharbor.hr.entity.EmployeePayComponentEntity;
import com.workharbor.hr.entity.EmployeeProfileEntity;
import com.workharbor.hr.entity.EmployeeSalaryRevisionEntity;
import com.workharbor.hr.entity.EmployeeSalaryRevisionComponentEntity;
import com.workharbor.hr.entity.EmployeeSalaryRevisionArrearEntity;
import com.workharbor.hr.entity.PayrollRunEntity;
import com.workharbor.hr.entity.PayrollRunItemEntity;
import com.workharbor.hr.entity.PayrollAdjustmentEntity;
import com.workharbor.hr.entity.PayrollSettingsEntity;
import com.workharbor.hr.repository.AccountRepository;
import com.workharbor.hr.repository.AttendanceRecordRepository;
import com.workharbor.hr.repository.AttendanceMonthRepository;
import com.workharbor.hr.repository.AttendanceEditHistoryRepository;
import com.workharbor.hr.repository.CompanyAuditEventRepository;
import com.workharbor.hr.repository.CompanyRepository;
import com.workharbor.hr.repository.EmployeePayComponentRepository;
import com.workharbor.hr.repository.EmployeeProfileRepository;
import com.workharbor.hr.repository.PayrollRunItemRepository;
import com.workharbor.hr.repository.PayrollRunRepository;
import com.workharbor.hr.repository.PayrollSettingsRepository;
import com.workharbor.hr.repository.PayrollAdjustmentRepository;
import com.workharbor.hr.repository.EmployeeSalaryRevisionRepository;
import com.workharbor.hr.repository.EmployeeSalaryRevisionComponentRepository;
import com.workharbor.hr.repository.EmployeeSalaryRevisionArrearRepository;

@Service
class PayrollService {
    record Settings(String legalName, String stateCode, String currency, BigDecimal lopDayDivisor,
                    boolean ptEnabled, BigDecimal ptSalaryThreshold, BigDecimal ptMonthlyAmount,
                    BigDecimal ptFebruaryAmount, boolean lwfEnabled, BigDecimal lwfEmployeeAmount,
                    BigDecimal lwfEmployerAmount, int lwfDeductionMonth, BigDecimal employeeDeductionWarningPercent,
                    String statutoryRoundingMode, String companyPan, String companyTan, String registeredAddress,
                    String pfEstablishmentCode, String esiCode, boolean ownerSalaryEnabled,
                    LocalDate ownerSalaryStartDate, String leaveEncashmentBasis,
                    int formerEmployeeReadOnlyDays, boolean esiEnabled, BigDecimal esiEmployeeRate,
                    BigDecimal esiEmployerRate, BigDecimal esiWageCeiling, BigDecimal esiDisabledPersonCeiling,
                    BigDecimal esiDailyWageExemption,
                    boolean pfEnabled, BigDecimal pfEmployeeRate, BigDecimal pfEmployerRate, BigDecimal pfEpsRate,
                    BigDecimal pfWageCeiling, BigDecimal pfEdliRate, BigDecimal pfAdminRate) {}
    record SettingsInput(String legalName, String stateCode, String currency, BigDecimal lopDayDivisor,
                         Boolean ptEnabled, BigDecimal ptSalaryThreshold, BigDecimal ptMonthlyAmount,
                         BigDecimal ptFebruaryAmount, Boolean lwfEnabled, BigDecimal lwfEmployeeAmount,
                         BigDecimal lwfEmployerAmount, Integer lwfDeductionMonth, BigDecimal employeeDeductionWarningPercent,
                         String statutoryRoundingMode, String companyPan, String companyTan, String registeredAddress,
                         String pfEstablishmentCode, String esiCode, Boolean ownerSalaryEnabled,
                         LocalDate ownerSalaryStartDate, String leaveEncashmentBasis,
                         Integer formerEmployeeReadOnlyDays, Boolean esiEnabled, BigDecimal esiEmployeeRate,
                         BigDecimal esiEmployerRate, BigDecimal esiWageCeiling, BigDecimal esiDisabledPersonCeiling,
                         BigDecimal esiDailyWageExemption,
                         Boolean pfEnabled, BigDecimal pfEmployeeRate, BigDecimal pfEmployerRate, BigDecimal pfEpsRate,
                         BigDecimal pfWageCeiling, BigDecimal pfEdliRate, BigDecimal pfAdminRate,
                         String statutoryChangeReason) {}
    record AttendanceRecord(String id, String employeeId, String employeeName, LocalDate workDate,
                            LocalTime checkIn, LocalTime checkOut, String status, String note,
                            OffsetDateTime updatedAt, String source, String confirmedBy, OffsetDateTime confirmedAt) {}
    record AttendanceMonth(int year, int month, String status, String confirmedBy, OffsetDateTime confirmedAt, OffsetDateTime lockedAt) {}
    record UnconfirmedEmployee(String employeeId, String employeeName, String managerName, String reason) {}
    record AttendanceReadiness(int year, int month, String status, List<UnconfirmedEmployee> unconfirmed, boolean canLock) {}
    record MissingSalaryEmployee(String employeeId, String employeeName, String reason) {}
    record PayrollDraftReadiness(int year, int month, String status, List<UnconfirmedEmployee> unconfirmed,
                                 List<MissingSalaryEmployee> missingSalary, boolean canPrepare) {}
    record AttendanceEdit(String id, String employeeName, LocalDate workDate, String oldStatus, String newStatus,
                         String oldCheckIn, String newCheckIn, String oldCheckOut, String newCheckOut,
                         String oldNote, String newNote, String oldSource, String newSource,
                         String oldConfirmedBy, String newConfirmedBy, OffsetDateTime oldConfirmedAt,
                         OffsetDateTime newConfirmedAt, String editedBy, OffsetDateTime editedAt) {}
    record AttendanceInput(LocalDate workDate, LocalTime checkIn, LocalTime checkOut, String status, String note) {}
    record AttendanceBatchEntry(String employeeId, String status, LocalTime checkIn, LocalTime checkOut, String note) {}
    record PayComponent(String id, String employeeId, String name, String componentType,
                        BigDecimal monthlyAmount, String statutoryCode, boolean countsAsWages, boolean active) {}
    record PayComponentInput(String name, String componentType, BigDecimal monthlyAmount, String statutoryCode,
                             Boolean countsAsWages) {}
    record PayrollRun(String id, int periodYear, int periodMonth, String currency, String status,
                      int employeeCount, BigDecimal grossTotal, BigDecimal netTotal,
                      OffsetDateTime createdAt, OffsetDateTime approvedAt, OffsetDateTime paidAt,
                      boolean needsRecalculation, long deductionWarningCount, int revision,
                      LocalDate revisionDate, String revisionReason, String supersededByRunId,
                      OffsetDateTime supersededAt) {}
    record PayrollItem(String id, String employeeId, String employeeName, String workEmail,
                       BigDecimal baseSalary, BigDecimal recurringEarnings, BigDecimal variableEarnings,
                       BigDecimal lopDays, BigDecimal lopDeduction, BigDecimal professionalTax,
                       BigDecimal lwfEmployee, BigDecimal recurringDeductions, BigDecimal taxWithheld,
                       BigDecimal otherDeductions, BigDecimal employerContributions, BigDecimal grossPay,
                       BigDecimal statutoryWages, BigDecimal employeeRuleDeductions, BigDecimal employerRuleContributions,
                       List<PayrollDeductionRulesService.LineView> deductionLines,
                       List<PayrollDeductionRulesService.LineView> employerContributionLines,
                   List<AdjustmentLine> adjustmentLines, boolean deductionsOverLimit, BigDecimal netPay, String notes,
                       BigDecimal minimumMonthlyWage, BigDecimal earningsAgainstMinimum, boolean minimumWageWarning) {}
    record AdjustmentLine(String id, String employeeId, String originalRunId, int originalPeriodYear,
                          int originalPeriodMonth, String lineType, String name, BigDecimal amount,
                          BigDecimal impact, String reason, OffsetDateTime createdAt) {}
    record AdjustmentInput(String originalRunId, String lineType, String name, BigDecimal amount, String reason) {}
    record SalaryComponent(String id, String name, String componentType, BigDecimal monthlyAmount,
                           String statutoryCode, boolean countsAsWages) {}
    record SalaryRevision(String id, String employeeId, LocalDate effectiveFrom, BigDecimal monthlyAmount,
                          String currency, String payFrequency, String reason, OffsetDateTime createdAt,
                          List<SalaryComponent> components) {}
    record SalaryCurrent(BigDecimal monthlyAmount, String currency, String payFrequency, LocalDate effectiveFrom) {}
    record SalaryArrearPreview(String originalRunId, int periodYear, int periodMonth, int affectedDays,
                              BigDecimal oldMonthlyTotal, BigDecimal revisedMonthlyTotal, BigDecimal impact) {}
    record SalaryRevisionPreview(LocalDate effectiveFrom, BigDecimal previousMonthlyAmount,
                                 BigDecimal proposedMonthlyAmount, String currency, int componentCount,
                                 List<SalaryArrearPreview> arrears, BigDecimal totalArrears) {}
    record SalaryRevisionComponentInput(String name, String componentType, BigDecimal monthlyAmount,
                                        String statutoryCode, Boolean countsAsWages) {}
    record SalaryRevisionInput(LocalDate effectiveFrom, BigDecimal monthlyAmount, String currency,
                               String payFrequency, String reason, BigDecimal previewedArrearsTotal,
                               List<SalaryRevisionComponentInput> components) {}
    record SettlementPayBasis(String currency, BigDecimal monthlyBasic, BigDecimal monthlyGross,
                              BigDecimal monthlyStatutoryWages, int workedCalendarDays,
                              BigDecimal salaryWorkedAmount, BigDecimal lopDays,
                              BigDecimal lopDeduction, BigDecimal salaryPayable,
                              BigDecimal lopDayDivisor) {}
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
                   List<AdjustmentLine> adjustmentLines, OffsetDateTime paidAt, String runStatus,
                   int revision, LocalDate revisionDate, String revisionReason) {}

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
    private final PayrollAdjustmentRepository payrollAdjustments;
    private final EmployeeSalaryRevisionRepository salaryRevisions;
    private final EmployeeSalaryRevisionComponentRepository salaryRevisionComponents;
    private final EmployeeSalaryRevisionArrearRepository salaryRevisionArrears;
    private final PayrollSettingsRepository payrollSettings;
    private final CompanyRepository companies;
    private final HrService hr;
    private final CompanyWorkScheduleService workSchedules;
    private final PayrollDeductionRulesService deductionRules;
    private final PayrollStatutoryService statutoryRules;
    private final PayrollExtrasService payrollExtras;
    private final PayrollNotifications notifications;
    private final EmployeeMinimumWageService minimumWages;

    PayrollService(AccountRepository accounts, AttendanceRecordRepository attendanceRecords,
                   AttendanceMonthRepository attendanceMonths, AttendanceEditHistoryRepository attendanceHistory,
                   CompanyAuditEventRepository auditEvents,
                   EmployeePayComponentRepository payComponents, EmployeeProfileRepository employeeProfiles,
                   PayrollRunRepository payrollRuns, PayrollRunItemRepository payrollRunItems,
                   PayrollSettingsRepository payrollSettings, CompanyRepository companies, HrService hr,
                   CompanyWorkScheduleService workSchedules, PayrollDeductionRulesService deductionRules,
                   PayrollAdjustmentRepository payrollAdjustments,
                   EmployeeSalaryRevisionRepository salaryRevisions,
                   EmployeeSalaryRevisionComponentRepository salaryRevisionComponents,
                   EmployeeSalaryRevisionArrearRepository salaryRevisionArrears,
                   PayrollExtrasService payrollExtras, EmployeeMinimumWageService minimumWages,
                   PayrollStatutoryService statutoryRules, PayrollNotifications notifications) {
        this.accounts = accounts;
        this.notifications = notifications;
        this.attendanceRecords = attendanceRecords;
        this.attendanceMonths = attendanceMonths;
        this.attendanceHistory = attendanceHistory;
        this.auditEvents = auditEvents;
        this.payComponents = payComponents;
        this.employeeProfiles = employeeProfiles;
        this.payrollRuns = payrollRuns;
        this.payrollRunItems = payrollRunItems;
        this.payrollAdjustments = payrollAdjustments;
        this.salaryRevisions = salaryRevisions;
        this.salaryRevisionComponents = salaryRevisionComponents;
        this.salaryRevisionArrears = salaryRevisionArrears;
        this.payrollSettings = payrollSettings;
        this.companies = companies;
        this.hr = hr;
        this.workSchedules = workSchedules;
        this.deductionRules = deductionRules;
        this.statutoryRules = statutoryRules;
        this.payrollExtras = payrollExtras;
        this.minimumWages = minimumWages;
    }

    List<AttendanceRecord> attendance(HrService.Person actor, int year, int month, boolean selfOnly) {
        YearMonth period = period(year, month);
        switch (actor.role()) {
            case COMPANY_ADMIN, MANAGER, EMPLOYEE -> { }
            default -> throw forbidden("Platform Owner cannot access company attendance.");
        }
        Map<String, AccountEntity> people = accounts.findAllByCompanyId(actor.companyId()).stream()
                .collect(java.util.stream.Collectors.toMap(AccountEntity::getId, account -> account));
        // The personal workspace narrows records to the authenticated account in the same company.
        var records = selfOnly
                ? attendanceRecords.findAllByCompanyIdAndEmployeeIdAndWorkDateBetween(
                        actor.companyId(), actor.id(), period.atDay(1), period.atEndOfMonth())
                : attendanceRecords.findAllByCompanyIdAndWorkDateBetween(actor.companyId(), period.atDay(1), period.atEndOfMonth());
        return records.stream()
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
    List<AttendanceRecord> saveAttendanceBatch(HrService.Person actor, LocalDate workDate, List<AttendanceBatchEntry> entries) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN && actor.role() != HrService.Role.MANAGER)
            throw forbidden("Only a Manager or Company Owner can record attendance for a team.");
        if (workDate == null || workDate.isAfter(LocalDate.now(BUSINESS_ZONE)))
            throw badRequest("Attendance date must be today or earlier.");
        if (entries == null || entries.isEmpty() || entries.size() > 500)
            throw badRequest("Select at least one team member and no more than 500 at a time.");
        java.util.Set<String> employeeIds = new java.util.HashSet<>();
        for (AttendanceBatchEntry entry : entries) {
            if (entry == null || entry.employeeId() == null || !employeeIds.add(entry.employeeId()))
                throw badRequest("Each team member can appear only once in a daily attendance batch.");
        }
        List<AttendanceRecord> saved = new java.util.ArrayList<>();
        for (AttendanceBatchEntry entry : entries) {
            saved.add(saveAttendance(actor, entry.employeeId(), new AttendanceInput(workDate, entry.checkIn(),
                    entry.checkOut(), entry.status(), entry.note())));
        }
        return List.copyOf(saved);
    }

    @Transactional
    AttendanceMonth attendanceMonth(HrService.Person actor, int year, int month) {
        rejectPlatformOwner(actor);
        YearMonth period = period(year, month);
        return monthDto(loadOrCreateMonth(actor.companyId(), period), period);
    }

    @Transactional
    PayrollDraftReadiness payrollDraftReadiness(HrService.Person actor, int year, int month) {
        requireCompanyOwner(actor);
        YearMonth period = period(year, month);
        AttendanceReadiness attendance = readiness(actor.companyId(), period);
        List<MissingSalaryEmployee> missingSalary = missingPayrollSalaries(actor.companyId(), period);
        return new PayrollDraftReadiness(year, month, attendance.status(), attendance.unconfirmed(), missingSalary,
                missingSalary.isEmpty());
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

    List<AttendanceEdit> attendanceHistory(HrService.Person actor, int year, int month, boolean selfOnly) {
        rejectPlatformOwner(actor);
        YearMonth period = period(year, month);
        Map<String, AccountEntity> people = accounts.findAllByCompanyId(actor.companyId()).stream()
                .collect(java.util.stream.Collectors.toMap(AccountEntity::getId, person -> person));
        var history = selfOnly
                ? attendanceHistory.findTop200ByCompanyIdAndEmployeeIdAndWorkDateBetweenOrderByEditedAtDesc(
                        actor.companyId(), actor.id(), period.atDay(1), period.atEndOfMonth())
                : attendanceHistory.findTop200ByCompanyIdAndWorkDateBetweenOrderByEditedAtDesc(
                        actor.companyId(), period.atDay(1), period.atEndOfMonth());
        return history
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
        PayrollRunEntity run = payrollRuns.findTopByCompanyIdAndPeriodYearAndPeriodMonthOrderByRevisionDesc(actor.companyId(), year, month).orElse(null);
        if (run != null) run = lockRun(actor.companyId(), run.getId());
        AttendanceMonthEntity state = loadOrCreateMonth(actor.companyId(), period);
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
        PayrollRunEntity run = lockRun(actor.companyId(), runId);
        if (!"DRAFT".equals(run.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a draft payroll run can be recalculated.");
        if (!Boolean.TRUE.equals(run.getNeedsRecalculation())) return run(actor.companyId(), runId);
        YearMonth period = YearMonth.of(run.getPeriodYear(), run.getPeriodMonth());
        AttendanceReadiness readiness = readiness(actor.companyId(), period);
        if (!readiness.unconfirmed().isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Confirm the attendance warning list before recalculating this payroll draft.");
        Settings config = loadSettings(actor.companyId());
        for (PayrollRunItemEntity item : payrollRunItems.findAllByCompanyIdAndRunId(actor.companyId(), runId)) {
            EmployeeProfileEntity profile = legacySalary(actor.companyId(), item.getEmployeeId()).orElse(null);
            SalarySchedule salary = salarySchedule(actor.companyId(), item.getEmployeeId(), period,
                    profile == null ? null : profile.getSalaryAmount(), profile == null ? null : profile.getPayFrequency());
            if (salary.baseSalary().signum() > 0) {
                item.setBaseSalary(salary.baseSalary()); item.setRecurringEarnings(salary.recurringEarnings());
                item.setRecurringDeductions(salary.recurringDeductions());
                item.setWageComponentsBeforeLop(salary.wageComponentsBeforeLop());
                BigDecimal lwfEmployer = zeroIfNull(item.getLwfEmployee()).signum() > 0 ? config.lwfEmployerAmount() : ZERO;
                item.setEmployerContributions(money(salary.employerContributions().add(lwfEmployer)));
            }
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
            PayrollStatutoryService.Totals statutoryTotals = statutoryRules.recalculateSnapshot(actor.companyId(), item, zeroIfNull(statutoryWages));
            BigDecimal net = money(gross.subtract(lopDeduction).subtract(pt).subtract(item.getLwfEmployee())
                    .subtract(item.getRecurringDeductions()).subtract(item.getTaxWithheld()).subtract(item.getOtherDeductions())
                    .subtract(ruleTotals.employeeDeductions()).subtract(statutoryTotals.employeeDeductions())
                    .add(adjustmentImpact(actor.companyId(), item.getId())));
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
        requireUnversionedComponentEditing(actor.companyId(), employeeId);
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
        requireUnversionedComponentEditing(actor.companyId(), component.getEmployeeId());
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
            requireUnversionedComponentEditing(actor.companyId(), component.getEmployeeId());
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
        String companyPan = normalizedOptional(input.companyPan(), 10);
        if (companyPan != null && !companyPan.matches("[A-Z]{5}[0-9]{4}[A-Z]")) throw badRequest("Enter a valid company PAN (for example, ABCDE1234F).");
        String companyTan = normalizedOptional(input.companyTan(), 10);
        if (companyTan != null && !companyTan.matches("[A-Z]{4}[0-9]{5}[A-Z]")) throw badRequest("Enter a valid TAN (4 letters, 5 digits, then 1 letter).");
        String registeredAddress = clean(input.registeredAddress(), 500);
        String pfEstablishmentCode = clean(input.pfEstablishmentCode(), 40);
        String esiCode = clean(input.esiCode(), 40);
        int lwfMonth = input.lwfDeductionMonth() == null ? 12 : input.lwfDeductionMonth();
        if (lwfMonth < 1 || lwfMonth > 12) throw badRequest("Choose a valid Labour Welfare Fund deduction month.");
        if (input.employeeDeductionWarningPercent() == null || input.employeeDeductionWarningPercent().signum() < 0
                || input.employeeDeductionWarningPercent().compareTo(new BigDecimal("100")) > 0)
            throw badRequest("Set the deduction warning percentage between 0 and 100.");
        String roundingMode = input.statutoryRoundingMode() == null ? StatutoryPayrollRules.DEFAULT_ROUNDING_MODE
                : input.statutoryRoundingMode().strip().toUpperCase(Locale.ROOT);
        if (!List.of(StatutoryPayrollRules.ROUND_HALF_UP_2_DECIMALS, StatutoryPayrollRules.ROUND_CEILING_RUPEE).contains(roundingMode))
            throw badRequest("Choose a supported statutory rounding mode.");
        boolean ownerSalaryEnabled = Boolean.TRUE.equals(input.ownerSalaryEnabled());
        if (ownerSalaryEnabled && (input.ownerSalaryStartDate() == null || input.ownerSalaryStartDate().isAfter(LocalDate.now(BUSINESS_ZONE))))
            throw badRequest("Enter a Company Owner salary start date on or before today before enabling Owner salary.");
        String leaveEncashmentBasis = input.leaveEncashmentBasis() == null ? "BASIC"
                : input.leaveEncashmentBasis().strip().toUpperCase(Locale.ROOT);
        if (!List.of("BASIC", "GROSS").contains(leaveEncashmentBasis))
            throw badRequest("Choose Basic or Gross as the leave encashment salary basis.");
        int formerEmployeeReadOnlyDays = input.formerEmployeeReadOnlyDays() == null ? 90 : input.formerEmployeeReadOnlyDays();
        if (formerEmployeeReadOnlyDays < 0 || formerEmployeeReadOnlyDays > 365)
            throw badRequest("Set former employee payslip access between 0 and 365 days.");
        boolean esiEnabled = Boolean.TRUE.equals(input.esiEnabled());
        boolean pfEnabled = Boolean.TRUE.equals(input.pfEnabled());
        BigDecimal esiEmployeeRate = percentage(input.esiEmployeeRate(), "ESI employee rate");
        BigDecimal esiEmployerRate = percentage(input.esiEmployerRate(), "ESI employer rate");
        BigDecimal esiWageCeiling = positive(input.esiWageCeiling(), "ESI wage ceiling");
        BigDecimal esiDisabledPersonCeiling = positive(input.esiDisabledPersonCeiling(), "ESI disability wage ceiling");
        BigDecimal esiDailyWageExemption = nonNegative(input.esiDailyWageExemption(), "ESI daily wage exemption");
        BigDecimal pfEmployeeRate = percentage(input.pfEmployeeRate(), "PF employee rate");
        BigDecimal pfEmployerRate = percentage(input.pfEmployerRate(), "PF employer rate");
        BigDecimal pfEpsRate = percentage(input.pfEpsRate(), "PF EPS rate");
        BigDecimal pfWageCeiling = input.pfWageCeiling();
        if (pfWageCeiling != null && pfWageCeiling.signum() <= 0) throw badRequest("PF wage ceiling must be greater than zero.");
        if (pfEnabled && pfWageCeiling == null)
            throw badRequest("Enter the PF wage ceiling confirmed with your CA before enabling PF.");
        if (pfEpsRate.compareTo(pfEmployerRate) > 0) throw badRequest("The EPS rate cannot exceed the employer PF rate.");
        BigDecimal pfEdliRate = percentage(input.pfEdliRate(), "PF EDLI rate");
        BigDecimal pfAdminRate = percentage(input.pfAdminRate(), "PF administration rate");
        ensureSettings(actor.companyId());
        PayrollSettingsEntity settings = payrollSettings.findById(actor.companyId()).orElseThrow(() -> notFound("Payroll settings not found."));
        Settings previousConfig = loadSettings(actor.companyId());
        boolean ownerSalarySettingChanged = !java.util.Objects.equals(Boolean.TRUE.equals(settings.getOwnerSalaryEnabled()), ownerSalaryEnabled)
                || (input.ownerSalaryStartDate() != null && !java.util.Objects.equals(settings.getOwnerSalaryStartDate(), input.ownerSalaryStartDate()));
        boolean formerAccessChanged = !java.util.Objects.equals(settings.getFormerEmployeeReadOnlyDays() == null ? 90 : settings.getFormerEmployeeReadOnlyDays(), formerEmployeeReadOnlyDays);
        boolean companyDetailsChanged = !java.util.Objects.equals(settings.getLegalName(), clean(input.legalName(), 160))
                || !java.util.Objects.equals(settings.getCompanyPan(), companyPan)
                || !java.util.Objects.equals(settings.getCompanyTan(), companyTan)
                || !java.util.Objects.equals(settings.getRegisteredAddress(), registeredAddress)
                || !java.util.Objects.equals(settings.getStateCode(), state)
                || !java.util.Objects.equals(settings.getPfEstablishmentCode(), pfEstablishmentCode)
                || !java.util.Objects.equals(settings.getEsiCode(), esiCode);
        boolean statutorySettingsChanged = !java.util.Objects.equals(settings.getEsiEnabled(), esiEnabled)
                || !java.util.Objects.equals(settings.getPfEnabled(), pfEnabled)
                || !java.util.Objects.equals(settings.getEsiEmployeeRate(), esiEmployeeRate)
                || !java.util.Objects.equals(settings.getEsiEmployerRate(), esiEmployerRate)
                || !java.util.Objects.equals(settings.getEsiWageCeiling(), esiWageCeiling)
                || !java.util.Objects.equals(settings.getEsiDisabledPersonCeiling(), esiDisabledPersonCeiling)
                || !java.util.Objects.equals(settings.getEsiDailyWageExemption(), esiDailyWageExemption)
                || !java.util.Objects.equals(settings.getPfEmployeeRate(), pfEmployeeRate)
                || !java.util.Objects.equals(settings.getPfEmployerRate(), pfEmployerRate)
                || !java.util.Objects.equals(settings.getPfEpsRate(), pfEpsRate)
                || !java.util.Objects.equals(settings.getPfWageCeiling(), pfWageCeiling)
                || !java.util.Objects.equals(settings.getPfEdliRate(), pfEdliRate)
                || !java.util.Objects.equals(settings.getPfAdminRate(), pfAdminRate)
                || !java.util.Objects.equals(settings.getStatutoryRoundingMode(), roundingMode);
        boolean statutoryApplicabilityChanged = previousConfig.esiEnabled() != esiEnabled
                || previousConfig.pfEnabled() != pfEnabled;
        String statutoryChangeReason = clean(input.statutoryChangeReason(), 500);
        if (statutoryApplicabilityChanged && statutoryChangeReason == null)
            throw badRequest("Enter a reason when changing whether ESI or PF applies to this company.");
        settings.setLegalName(clean(input.legalName(), 160)); settings.setStateCode(state); settings.setCurrency(currency);
        settings.setOwnerSalaryEnabled(ownerSalaryEnabled);
        if (input.ownerSalaryStartDate() != null) settings.setOwnerSalaryStartDate(input.ownerSalaryStartDate());
        settings.setLeaveEncashmentBasis(leaveEncashmentBasis);
        settings.setFormerEmployeeReadOnlyDays(formerEmployeeReadOnlyDays);
        settings.setCompanyPan(companyPan); settings.setCompanyTan(companyTan); settings.setRegisteredAddress(registeredAddress);
        settings.setPfEstablishmentCode(pfEstablishmentCode); settings.setEsiCode(esiCode);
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
        settings.setEsiEnabled(esiEnabled); settings.setEsiEmployeeRate(esiEmployeeRate);
        settings.setEsiEmployerRate(esiEmployerRate); settings.setEsiWageCeiling(esiWageCeiling);
        settings.setEsiDisabledPersonCeiling(esiDisabledPersonCeiling);
        settings.setEsiDailyWageExemption(esiDailyWageExemption); settings.setPfEnabled(pfEnabled);
        settings.setPfEmployeeRate(pfEmployeeRate); settings.setPfEmployerRate(pfEmployerRate);
        settings.setPfEpsRate(pfEpsRate); settings.setPfWageCeiling(pfWageCeiling);
        settings.setPfEdliRate(pfEdliRate); settings.setPfAdminRate(pfAdminRate);
        settings.setUpdatedAt(OffsetDateTime.now());
        payrollSettings.save(settings);
        if (companyDetailsChanged) audit(actor, HrService.AuditAction.PAYROLL_COMPANY_DETAILS_UPDATED,
                actor.companyId(), "Company payroll details", "Company identifiers or registered details updated; sensitive values omitted.");
        if (ownerSalarySettingChanged) audit(actor, HrService.AuditAction.OWNER_SALARY_SETTING_UPDATED,
                actor.id(), "Owner salary participation", "enabled=" + ownerSalaryEnabled + "; start date=" + settings.getOwnerSalaryStartDate());
        if (formerAccessChanged) audit(actor, HrService.AuditAction.PAYROLL_COMPANY_DETAILS_UPDATED,
                actor.companyId(), "Former employee payslip access", "Read-only access window set to " + formerEmployeeReadOnlyDays + " days.");
        if (statutorySettingsChanged) audit(actor, HrService.AuditAction.PAYROLL_COMPANY_DETAILS_UPDATED,
                actor.companyId(), "Statutory payroll settings", "ESI applies: " + previousConfig.esiEnabled() + " -> " + esiEnabled
                        + "; PF applies: " + previousConfig.pfEnabled() + " -> " + pfEnabled
                        + "; rates and thresholds updated; reason=" + (statutoryChangeReason == null ? "rates or thresholds updated" : statutoryChangeReason)
                        + "; confirm settings with your CA.");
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
        List<MissingSalaryEmployee> missingSalary = missingPayrollSalaries(actor.companyId(), period);
        if (!missingSalary.isEmpty()) {
            String names = missingSalary.stream().map(MissingSalaryEmployee::employeeName)
                    .collect(java.util.stream.Collectors.joining(", "));
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Add an effective monthly salary for every listed person before creating payroll: " + names + ".");
        }
        if (payrollRuns.existsByCompanyIdAndPeriodYearAndPeriodMonth(actor.companyId(), year, month))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A payroll run already exists for this month.");
        Settings config = loadSettings(actor.companyId());
        PayrollSettingsEntity statutoryConfig = statutorySettings(actor.companyId(), config);
        Map<String, EmployeeProfileEntity> profiles = employeeProfiles.findAllByCompanyId(actor.companyId()).stream()
                .collect(java.util.stream.Collectors.toMap(EmployeeProfileEntity::getEmployeeId, profile -> profile));
        List<PayEmployee> employees = accounts.findAllByCompanyId(actor.companyId()).stream()
                .filter(employee -> List.of("MANAGER", "EMPLOYEE").contains(employee.getRole())
                        || (config.ownerSalaryEnabled() && "COMPANY_ADMIN".equals(employee.getRole())
                        && actor.id().equals(employee.getId())))
                .filter(employee -> List.of("ACTIVE", "ON_LEAVE").contains(employee.getEmploymentStatus()))
                .filter(employee -> {
                    LocalDate employmentStart = "COMPANY_ADMIN".equals(employee.getRole())
                            ? config.ownerSalaryStartDate() : employee.getStartDate();
                    return employmentStart == null || !employmentStart.isAfter(period.atEndOfMonth());
                })
                .filter(employee -> employee.getEndDate() == null || !employee.getEndDate().isBefore(period.atDay(1)))
                .map(employee -> {
                    EmployeeProfileEntity profile = profiles.get(employee.getId());
                    BigDecimal legacySalary = profile == null ? null : profile.getSalaryAmount();
                    String legacyFrequency = profile == null ? null : profile.getPayFrequency();
                    SalarySchedule schedule = salarySchedule(actor.companyId(), employee.getId(), period, legacySalary, legacyFrequency);
                    LocalDate employmentStart = "COMPANY_ADMIN".equals(employee.getRole())
                            ? config.ownerSalaryStartDate() : employee.getStartDate();
                    return new PayEmployee(employee.getId(), employee.getName(), employee.getEmail(), employee.getEmploymentStatus(),
                            employmentStart, employee.getEndDate(), schedule.baseSalary(), schedule.payFrequency(), schedule);
                }).sorted(java.util.Comparator.comparing(PayEmployee::name)).toList();
        List<PayEmployee> configured = employees.stream().filter(employee -> employee.salaryAmount() != null
                && employee.salaryAmount().signum() > 0 && employee.payFrequency() != null
                && employee.payFrequency().toUpperCase(Locale.ROOT).startsWith("MONTH")).toList();
        boolean ownerSalaryAppliesToPeriod = config.ownerSalaryEnabled()
                && (config.ownerSalaryStartDate() == null || !config.ownerSalaryStartDate().isAfter(period.atEndOfMonth()));
        if (ownerSalaryAppliesToPeriod && configured.stream().noneMatch(employee -> actor.id().equals(employee.id())))
            throw badRequest("Owner salary is enabled. Record the Owner’s first effective-dated salary before creating this payroll draft.");
        if (configured.isEmpty()) throw badRequest("Add a monthly salary to at least one active Employee, Manager, or opted-in Company Owner before creating a payroll run.");
        payrollExtras.validateBonusesForRun(actor.companyId(), period, configured.stream().map(PayEmployee::id).toList());
        String runId = UUID.randomUUID().toString();
        PayrollRunEntity payrollRun = new PayrollRunEntity();
        payrollRun.setId(runId); payrollRun.setCompanyId(actor.companyId()); payrollRun.setPeriodYear(year);
        payrollRun.setPeriodMonth(month); payrollRun.setCurrency(config.currency()); payrollRun.setStatus("DRAFT");
        payrollRun.setCreatedBy(actor.id()); payrollRun.setCreatedAt(OffsetDateTime.now()); payrollRun.setNeedsRecalculation(false);
        payrollRun.setRevision(1); payrollRun.setUpdatedAt(OffsetDateTime.now());
        payrollRuns.save(payrollRun);
        payrollExtras.prepareRecoveryRules(actor.companyId(), period);
        for (PayEmployee employee : configured) {
            SalarySchedule salary = employee.salarySchedule();
            BigDecimal earning = salary.recurringEarnings();
            BigDecimal wageComponentsBeforeLop = salary.wageComponentsBeforeLop();
            BigDecimal employeeDeduction = salary.recurringDeductions();
            BigDecimal employerContribution = salary.employerContributions();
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
            PayrollStatutoryService.Totals statutoryTotals = statutoryRules.createRunLines(actor.companyId(), runId, item,
                    period, statutoryConfig, statutoryWages);
            net = money(net.subtract(ruleTotals.employeeDeductions()).subtract(statutoryTotals.employeeDeductions()));
            if (net.signum() < 0) throw badRequest("Payroll deductions create negative net pay for " + employee.name() + ". Review the rule lines.");
            net = money(net.add(payrollExtras.applyBonusesToDraft(actor, payrollRun, item, period)));
            item.setNetPay(net); payrollRunItems.save(item);
            applyPendingArrearsToRun(actor, payrollRun, item, period);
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
        PayrollRunEntity run = lockDraftForEdit(actor.companyId(), runId);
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
                stored, YearMonth.of(run.getPeriodYear(), run.getPeriodMonth()), gross, gross.subtract(lopDeduction), statutoryWages);
        PayrollStatutoryService.Totals statutoryTotals = statutoryRules.recalculateSnapshot(actor.companyId(), stored, statutoryWages);
        BigDecimal pt = professionalTax(settings, YearMonth.of(run.getPeriodYear(), run.getPeriodMonth()), gross.subtract(lopDeduction));
        BigDecimal lwfEmployee = current.lwfEmployee();
        BigDecimal employeeDeductions = current.recurringDeductions();
        BigDecimal totalDeductions = lopDeduction.add(pt).add(lwfEmployee).add(employeeDeductions)
                .add(input.taxWithheld()).add(input.otherDeductions()).add(ruleTotals.employeeDeductions())
                .add(statutoryTotals.employeeDeductions())
                .subtract(adjustmentImpact(actor.companyId(), stored.getId()));
        BigDecimal net = money(gross.subtract(totalDeductions));
        if (net.signum() < 0) throw badRequest("Total deductions cannot exceed pay after loss-of-pay adjustment.");
        stored.setVariableEarnings(money(input.variableEarnings())); stored.setLopDays(input.lopDays());
        stored.setLopDeduction(lopDeduction); stored.setProfessionalTax(pt); stored.setTaxWithheld(money(input.taxWithheld()));
        stored.setOtherDeductions(money(input.otherDeductions())); stored.setGrossPay(gross);
        stored.setWageComponentsBeforeLop(wageComponentsBeforeLop); stored.setStatutoryWages(statutoryWages); stored.setNetPay(net);
        stored.setNotes(clean(input.notes(), 500));
        payrollRunItems.save(stored);
        touchRun(run);
        return item(actor.companyId(), runId, employeeId);
    }

    @Transactional
    PayrollItem adjustRuleLine(HrService.Person actor, String runId, String employeeId, String lineId,
                               PayrollDeductionRulesService.LineInput input) {
        requireCompanyOwner(actor);
        PayrollRunEntity run = lockDraftForEdit(actor.companyId(), runId);
        PayrollRunItemEntity stored = storedItem(actor.companyId(), runId, employeeId);
        if (payrollExtras.isManagedAdvanceRuleLine(actor.companyId(), lineId))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This deduction line follows the saved advance or loan installment schedule and cannot be manually changed.");
        if (statutoryRules.ownsLine(actor.companyId(), runId, employeeId, lineId)) statutoryRules.adjustLine(actor, runId, employeeId, lineId, input);
        else deductionRules.adjustLine(actor, runId, employeeId, lineId, input);
        PayrollDeductionRulesService.Totals totals = deductionRules.totals(actor.companyId(), stored.getId());
        PayrollStatutoryService.Totals statutoryTotals = statutoryRules.totals(actor.companyId(), stored.getId());
        BigDecimal net = calculateNetAfterRuleDeductions(stored, totals.employeeDeductions().add(statutoryTotals.employeeDeductions()));
        if (net.signum() < 0) throw badRequest("This adjustment would make net pay negative. Reduce the employee deduction amount.");
        stored.setNetPay(net); payrollRunItems.save(stored);
        touchRun(run);
        return item(actor.companyId(), runId, employeeId);
    }

    @Transactional
    PayrollItem addAdjustment(HrService.Person actor, String runId, String employeeId, AdjustmentInput input) {
        requireCompanyOwner(actor);
        PayrollRunEntity targetRun = lockRun(actor.companyId(), runId);
        if (!"DRAFT".equals(targetRun.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Adjustments can be added only to a draft payroll run.");
        if (input == null) throw badRequest("Provide adjustment details.");
        YearMonth targetPeriod = YearMonth.of(targetRun.getPeriodYear(), targetRun.getPeriodMonth());
        String type = input.lineType() == null ? "" : input.lineType().strip().toUpperCase(Locale.ROOT);
        if (!List.of("ARREARS", "RECOVERY", "CORRECTION", "REIMBURSEMENT").contains(type))
            throw badRequest("Choose arrears, recovery, correction, or reimbursement.");
        PayrollRunEntity originalRun = null;
        if (!"REIMBURSEMENT".equals(type)) {
            originalRun = storedRun(actor.companyId(), clean(input.originalRunId(), 36));
            if (!List.of("PAID", "SUPERSEDED").contains(originalRun.getStatus())) throw badRequest("Choose an already paid payroll run as the original reference.");
            YearMonth originalPeriod = YearMonth.of(originalRun.getPeriodYear(), originalRun.getPeriodMonth());
            if (!originalPeriod.isBefore(targetPeriod)) throw badRequest("The original payroll period must be earlier than this adjustment period.");
        }
        if (input.amount() == null || input.amount().signum() == 0 || input.amount().scale() > 2
                || (!"CORRECTION".equals(type) && input.amount().signum() < 0))
            throw badRequest("Enter a non-zero amount with up to two decimal places. Arrears and recovery amounts must be positive.");
        String name = clean(input.name(), 120);
        String reason = clean(input.reason(), 500);
        if (name == null) throw badRequest("Enter a name for the payslip adjustment line.");
        if (reason == null) throw badRequest("Enter a reason for the payslip adjustment.");
        PayrollRunItemEntity targetItem = storedItem(actor.companyId(), runId, employeeId);
        if (originalRun != null) payrollRunItems.findByCompanyIdAndRunIdAndEmployeeId(actor.companyId(), originalRun.getId(), employeeId)
                .orElseThrow(() -> badRequest("The employee must have a payslip in the original payroll run."));
        BigDecimal impact = switch (type) {
            case "ARREARS", "REIMBURSEMENT" -> input.amount();
            case "RECOVERY" -> input.amount().negate();
            default -> input.amount();
        };
        BigDecimal nextNet = money(zeroIfNull(targetItem.getNetPay()).add(impact));
        if (nextNet.signum() < 0) throw badRequest("This recovery would make net pay negative. Reduce the adjustment amount.");
        OffsetDateTime now = OffsetDateTime.now();
        PayrollAdjustmentEntity adjustment = new PayrollAdjustmentEntity();
        adjustment.setId(UUID.randomUUID().toString()); adjustment.setCompanyId(actor.companyId());
        adjustment.setRunId(runId); adjustment.setRunItemId(targetItem.getId()); adjustment.setEmployeeId(employeeId);
        adjustment.setOriginalRunId(originalRun == null ? null : originalRun.getId()); adjustment.setLineType(type); adjustment.setName(name);
        adjustment.setAmount(money(input.amount().abs())); adjustment.setImpact(impact); adjustment.setReason(reason);
        adjustment.setCreatedBy(actor.id()); adjustment.setCreatedAt(now); payrollAdjustments.save(adjustment);
        targetItem.setNetPay(nextNet); payrollRunItems.save(targetItem); touchRun(targetRun);
        audit(actor, HrService.AuditAction.PAYROLL_ADJUSTMENT_ADDED, adjustment.getId(), name,
                "employee=" + employeeId + "; type=" + type + "; amount=" + money(input.amount().abs())
                        + "; impact=" + impact + "; originalRun=" + (originalRun == null ? "none" : originalRun.getId()) + "; reason=" + reason);
        return item(actor.companyId(), runId, employeeId);
    }

    @Transactional
    PayrollRun approve(HrService.Person actor, String runId) {
        requireCompanyOwner(actor);
        PayrollRunEntity stored = lockRun(actor.companyId(), runId);
        PayrollRun run = run(actor.companyId(), runId);
        if (!"DRAFT".equals(stored.getStatus()) || run.employeeCount() == 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a non-empty draft run can be approved.");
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
        PayrollRunEntity stored = lockRun(actor.companyId(), runId);
        if (!"APPROVED".equals(stored.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Approve the payroll run before marking it paid.");
        OffsetDateTime now = OffsetDateTime.now();
        stored.setStatus("PAID"); stored.setPaidAt(now); stored.setUpdatedAt(now);
        payrollRuns.save(stored);
        for (PayrollRunEntity previous : payrollRuns.findAllByCompanyIdAndPeriodYearAndPeriodMonthOrderByRevisionDesc(
                actor.companyId(), stored.getPeriodYear(), stored.getPeriodMonth())) {
            if (!previous.getId().equals(stored.getId()) && "PAID".equals(previous.getStatus())
                    && previous.getRevision() < stored.getRevision()) {
                previous.setStatus("SUPERSEDED"); previous.setSupersededByRunId(stored.getId());
                previous.setSupersededAt(now); previous.setUpdatedAt(now); payrollRuns.save(previous);
            }
        }
        payrollExtras.payrollRunPaid(actor.companyId(), runId);
        notifications.publishPayslips(actor.companyId(), runId, YearMonth.of(stored.getPeriodYear(), stored.getPeriodMonth()),
                stored.getRevision() == null ? 1 : stored.getRevision(), now);
        return run(actor.companyId(), runId);
    }

    @Transactional
    PayrollRun reopenPaidRun(HrService.Person actor, String runId, String reason) {
        requireCompanyOwner(actor);
        String cleanReason = clean(reason, 500);
        if (cleanReason == null) throw badRequest("Enter a reason to revise this paid payroll run.");
        PayrollRunEntity source = storedRun(actor.companyId(), runId);
        if (!"PAID".equals(source.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only the current paid run can be reopened for correction.");
        List<PayrollRunEntity> revisions = payrollRuns.findAllByCompanyIdAndPeriodYearAndPeriodMonthOrderByRevisionDesc(
                actor.companyId(), source.getPeriodYear(), source.getPeriodMonth());
        int nextRevision = revisions.stream().map(PayrollRunEntity::getRevision).filter(java.util.Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(1) + 1;
        OffsetDateTime now = OffsetDateTime.now();
        PayrollRunEntity revised = new PayrollRunEntity();
        revised.setId(UUID.randomUUID().toString()); revised.setCompanyId(actor.companyId());
        revised.setPeriodYear(source.getPeriodYear()); revised.setPeriodMonth(source.getPeriodMonth());
        revised.setCurrency(source.getCurrency()); revised.setStatus("DRAFT"); revised.setCreatedBy(actor.id());
        revised.setCreatedAt(now); revised.setNeedsRecalculation(false); revised.setRevision(nextRevision);
        revised.setRevisionOfRunId(source.getId()); revised.setRevisionReason(cleanReason);
        revised.setRevisionDate(now.toLocalDate()); revised.setUpdatedAt(now);
        payrollRuns.save(revised);
        for (PayrollRunItemEntity oldItem : payrollRunItems.findAllByCompanyIdAndRunIdOrderByEmployeeNameAsc(actor.companyId(), source.getId())) {
            PayrollRunItemEntity copy = copyItem(oldItem, revised.getId(), now);
            payrollRunItems.save(copy);
            deductionRules.copyRunLines(actor.companyId(), oldItem.getId(), revised.getId(), copy.getId());
            statutoryRules.copyRunLines(actor.companyId(), oldItem.getId(), revised.getId(), copy.getId());
            for (PayrollAdjustmentEntity oldAdjustment : payrollAdjustments.findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(actor.companyId(), oldItem.getId())) {
                PayrollAdjustmentEntity adjustment = new PayrollAdjustmentEntity();
                adjustment.setId(UUID.randomUUID().toString()); adjustment.setCompanyId(actor.companyId());
                adjustment.setRunId(revised.getId()); adjustment.setRunItemId(copy.getId());
                adjustment.setEmployeeId(oldAdjustment.getEmployeeId()); adjustment.setOriginalRunId(oldAdjustment.getOriginalRunId());
                adjustment.setLineType(oldAdjustment.getLineType()); adjustment.setName(oldAdjustment.getName());
                adjustment.setAmount(oldAdjustment.getAmount()); adjustment.setImpact(oldAdjustment.getImpact());
                adjustment.setReason(oldAdjustment.getReason()); adjustment.setCreatedBy(oldAdjustment.getCreatedBy());
                adjustment.setCreatedAt(oldAdjustment.getCreatedAt()); payrollAdjustments.save(adjustment);
            }
        }
        audit(actor, HrService.AuditAction.PAYROLL_RUN_REOPENED, revised.getId(),
                YearMonth.of(source.getPeriodYear(), source.getPeriodMonth()).toString(),
                "sourceRun=" + source.getId() + "; revision=" + nextRevision + "; reason=" + cleanReason);
        return run(actor.companyId(), revised.getId());
    }

    private PayrollRunItemEntity copyItem(PayrollRunItemEntity source, String targetRunId, OffsetDateTime now) {
        PayrollRunItemEntity copy = new PayrollRunItemEntity();
        copy.setId(UUID.randomUUID().toString()); copy.setCompanyId(source.getCompanyId()); copy.setRunId(targetRunId);
        copy.setEmployeeId(source.getEmployeeId()); copy.setEmployeeName(source.getEmployeeName()); copy.setWorkEmail(source.getWorkEmail());
        copy.setBaseSalary(source.getBaseSalary()); copy.setRecurringEarnings(source.getRecurringEarnings());
        copy.setVariableEarnings(source.getVariableEarnings()); copy.setLopDays(source.getLopDays());
        copy.setLopDeduction(source.getLopDeduction()); copy.setProfessionalTax(source.getProfessionalTax());
        copy.setLwfEmployee(source.getLwfEmployee()); copy.setRecurringDeductions(source.getRecurringDeductions());
        copy.setTaxWithheld(source.getTaxWithheld()); copy.setOtherDeductions(source.getOtherDeductions());
        copy.setEmployerContributions(source.getEmployerContributions()); copy.setGrossPay(source.getGrossPay());
        copy.setStatutoryWages(source.getStatutoryWages()); copy.setWageComponentsBeforeLop(source.getWageComponentsBeforeLop());
        copy.setNetPay(source.getNetPay()); copy.setNotes(source.getNotes()); copy.setCreatedAt(now);
        return copy;
    }

    List<PayrollRun> runs(HrService.Person actor) {
        requireCompanyOwner(actor);
        return payrollRuns.findAllByCompanyIdOrderByPeriodYearDescPeriodMonthDescRevisionDesc(actor.companyId()).stream()
                .map(run -> toRun(run, payrollRunItems.findAllByCompanyIdAndRunId(actor.companyId(), run.getId()))).toList();
    }

    List<PayrollItem> runItems(HrService.Person actor, String runId) {
        requireCompanyOwner(actor);
        run(actor.companyId(), runId);
        return payrollRunItems.findAllByCompanyIdAndRunIdOrderByEmployeeNameAsc(actor.companyId(), runId).stream()
                .map(this::toItem).toList();
    }

    List<SalaryRevision> salaryRevisions(HrService.Person actor, String employeeId) {
        requireSalaryOwnerOrSelf(actor, employeeId);
        if (!isOwnerSelf(actor, employeeId)) requireCompanyEmployee(actor, employeeId);
        return salaryRevisions.findAllByCompanyIdAndEmployeeIdOrderByEffectiveFromDesc(actor.companyId(), employeeId)
                .stream().map(this::toSalaryRevision).toList();
    }

    SalaryCurrent currentSalary(HrService.Person actor, String employeeId) {
        requireSalaryOwnerOrSelf(actor, employeeId);
        if (!isOwnerSelf(actor, employeeId)) requireCompanyEmployee(actor, employeeId);
        String companyCurrency = payrollSettings.findById(actor.companyId()).map(PayrollSettingsEntity::getCurrency).orElse("INR");
        return salaryRevisions.findTopByCompanyIdAndEmployeeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                        actor.companyId(), employeeId, LocalDate.now(BUSINESS_ZONE))
                .map(revision -> new SalaryCurrent(revision.getMonthlyAmount(), revision.getCurrency(),
                        revision.getPayFrequency(), revision.getEffectiveFrom()))
                .orElseGet(() -> employeeProfiles.findAllByCompanyId(actor.companyId()).stream()
                        .filter(profile -> employeeId.equals(profile.getEmployeeId())).findFirst()
                        .map(profile -> new SalaryCurrent(profile.getSalaryAmount(), profile.getSalaryCurrency() == null
                                ? companyCurrency : profile.getSalaryCurrency(),
                                profile.getPayFrequency(), null))
                        .orElse(new SalaryCurrent(null, companyCurrency, "MONTHLY", null)));
    }

    SalaryRevisionPreview previewSalaryRevision(HrService.Person actor, String employeeId, SalaryRevisionInput input) {
        requireCompanyOwner(actor);
        requireSalaryTarget(actor, employeeId, true);
        return calculateSalaryRevisionPreview(actor.companyId(), employeeId, validateSalaryRevisionInput(actor.companyId(), employeeId, input));
    }

    @Transactional
    SalaryRevision createSalaryRevision(HrService.Person actor, String employeeId, SalaryRevisionInput input) {
        requireCompanyOwner(actor);
        requireSalaryTarget(actor, employeeId, true);
        SalaryRevisionInput normalized = validateSalaryRevisionInput(actor.companyId(), employeeId, input);
        if (salaryRevisions.existsByCompanyIdAndEmployeeIdAndEffectiveFrom(actor.companyId(), employeeId, normalized.effectiveFrom()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A salary revision already exists for this effective date.");
        SalaryRevisionPreview preview = calculateSalaryRevisionPreview(actor.companyId(), employeeId, normalized);
        if (normalized.previewedArrearsTotal() == null
                || money(normalized.previewedArrearsTotal()).compareTo(preview.totalArrears()) != 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payroll history changed after the preview. Preview this salary revision again before confirming.");
        OffsetDateTime now = OffsetDateTime.now();
        EmployeeSalaryRevisionEntity revision = new EmployeeSalaryRevisionEntity();
        revision.setId(UUID.randomUUID().toString()); revision.setCompanyId(actor.companyId()); revision.setEmployeeId(employeeId);
        revision.setEffectiveFrom(normalized.effectiveFrom()); revision.setMonthlyAmount(money(normalized.monthlyAmount()));
        revision.setCurrency(normalized.currency()); revision.setPayFrequency("MONTHLY"); revision.setReason(clean(normalized.reason(), 500));
        revision.setCreatedBy(actor.id()); revision.setCreatedAt(now); salaryRevisions.save(revision);
        for (SalaryRevisionComponentInput component : normalized.components()) {
            EmployeeSalaryRevisionComponentEntity snapshot = new EmployeeSalaryRevisionComponentEntity();
            snapshot.setId(UUID.randomUUID().toString()); snapshot.setCompanyId(actor.companyId());
            snapshot.setRevisionId(revision.getId()); snapshot.setEmployeeId(employeeId); snapshot.setName(component.name());
            snapshot.setComponentType(component.componentType()); snapshot.setMonthlyAmount(component.monthlyAmount());
            snapshot.setStatutoryCode(component.statutoryCode()); snapshot.setCountsAsWages(component.countsAsWages());
            salaryRevisionComponents.save(snapshot);
        }
        for (SalaryArrearPreview arrearPreview : preview.arrears()) {
            if (arrearPreview.impact().signum() == 0) continue;
            EmployeeSalaryRevisionArrearEntity arrear = new EmployeeSalaryRevisionArrearEntity();
            arrear.setId(UUID.randomUUID().toString()); arrear.setCompanyId(actor.companyId());
            arrear.setRevisionId(revision.getId()); arrear.setEmployeeId(employeeId);
            arrear.setOriginalRunId(arrearPreview.originalRunId()); arrear.setOldMonthlyTotal(arrearPreview.oldMonthlyTotal());
            arrear.setNewMonthlyTotal(arrearPreview.revisedMonthlyTotal()); arrear.setImpact(arrearPreview.impact());
            arrear.setAffectedDays(arrearPreview.affectedDays()); arrear.setReason(revision.getReason());
            arrear.setCreatedBy(actor.id()); arrear.setCreatedAt(now); salaryRevisionArrears.save(arrear);
        }
        markDraftRunsForSalaryRecalculation(actor.companyId(), employeeId, normalized.effectiveFrom());
        audit(actor, HrService.AuditAction.SALARY_REVISION_CREATED, revision.getId(),
                "Salary revision · " + employeeId, "effectiveFrom=" + revision.getEffectiveFrom() + "; old="
                        + preview.previousMonthlyAmount() + "; new=" + revision.getMonthlyAmount() + " " + revision.getCurrency()
                        + "; componentCount=" + normalized.components().size() + "; arrears=" + preview.totalArrears()
                        + "; reason=" + revision.getReason());
        applyPendingArrearsToExistingDrafts(actor, employeeId);
        return toSalaryRevision(revision);
    }

    List<Payslip> myPayslips(HrService.Person actor, boolean includeSuperseded) {
        if (actor.companyId() == null) return List.of();
        var runs = payrollRuns.findAllByCompanyIdOrderByPeriodYearDescPeriodMonthDescRevisionDesc(actor.companyId());
        return ownPayslips(actor, runs.stream()
                .filter(run -> "PAID".equals(run.getStatus()) || (includeSuperseded && "SUPERSEDED".equals(run.getStatus())))
                .toList());
    }

    List<Payslip> paidPayslipsThrough(HrService.Person actor, YearMonth through) {
        if (actor.companyId() == null) return List.of();
        var runs = payrollRuns.findAllByCompanyIdAndPeriodYearAndStatusOrderByPeriodMonthDescRevisionDesc(
                actor.companyId(), through.getYear(), "PAID");
        return ownPayslips(actor, runs.stream().filter(run -> run.getPeriodMonth() <= through.getMonthValue()).toList());
    }

    private List<Payslip> ownPayslips(HrService.Person actor, List<PayrollRunEntity> runs) {
        CompanyEntity company = companies.findById(actor.companyId()).orElseThrow(() -> notFound("Company not found."));
        String legalName = payrollSettings.findById(actor.companyId()).map(PayrollSettingsEntity::getLegalName).orElse(null);
        return runs.stream()
                .flatMap(run -> payrollRunItems.findByCompanyIdAndRunIdAndEmployeeId(actor.companyId(), run.getId(), actor.id())
                        .stream().map(item -> toPayslip(item, run, company, legalName)))
                .sorted(java.util.Comparator.comparing(Payslip::periodYear).reversed()
                        .thenComparing(Payslip::periodMonth, java.util.Comparator.reverseOrder())
                        .thenComparing(Payslip::revision, java.util.Comparator.reverseOrder()))
                .toList();
    }

    SettlementPayBasis settlementPayBasis(String companyId, String employeeId, LocalDate lastWorkingDay) {
        AccountEntity employee = accounts.findByIdAndCompanyId(employeeId, companyId)
                .orElseThrow(() -> notFound("Employee not found."));
        LocalDate employmentStart = employee.getStartDate();
        if (employmentStart == null) throw badRequest("Set the employee’s start date before preparing a final settlement.");
        if (lastWorkingDay.isBefore(employmentStart)) throw badRequest("The last working day cannot be before the employee’s start date.");
        YearMonth period = YearMonth.from(lastWorkingDay);
        EmployeeProfileEntity profile = employeeProfiles.findAllByCompanyId(companyId).stream()
                .filter(value -> employeeId.equals(value.getEmployeeId())).findFirst().orElse(null);
        BigDecimal legacySalary = profile == null ? null : profile.getSalaryAmount();
        List<EmployeeSalaryRevisionEntity> revisions = salaryRevisions.findAllByCompanyIdAndEmployeeIdOrderByEffectiveFromDesc(companyId, employeeId);
        List<ComponentRate> liveComponents = legacyComponents(currentPayComponents(companyId, employeeId));
        LocalDate paidStart = employmentStart.isAfter(period.atDay(1)) ? employmentStart : period.atDay(1);
        BigDecimal earnedGross = BigDecimal.ZERO;
        for (LocalDate date = paidStart; !date.isAfter(lastWorkingDay); date = date.plusDays(1)) {
            SalaryDay day = salaryDay(companyId, employeeId, date, revisions, legacySalary, liveComponents);
            if (day != null) earnedGross = earnedGross.add(day.baseSalary().add(day.recurringEarnings())
                    .divide(BigDecimal.valueOf(period.lengthOfMonth()), 10, RoundingMode.HALF_UP));
        }
        SalaryDay lastDay = salaryDay(companyId, employeeId, lastWorkingDay, revisions, legacySalary, liveComponents);
        if (lastDay == null) throw badRequest("Set a salary effective on the employee’s last working day before preparing a final settlement.");
        BigDecimal monthlyBasic = money(lastDay.baseSalary());
        BigDecimal monthlyGross = money(lastDay.baseSalary().add(lastDay.recurringEarnings()));
        BigDecimal monthlyStatutoryWages = calculateStatutoryWages(monthlyGross,
                lastDay.baseSalary().add(lastDay.countedWageEarnings()), ZERO);
        PayrollSettingsEntity payrollConfig = payrollSettings.findById(companyId).orElseThrow(() -> notFound("Payroll settings not found."));
        BigDecimal divisor = payrollConfig.getLopDayDivisor();
        var weeklyOffs = workSchedules.daysFor(companyId);
        BigDecimal lopDays = attendanceRecords.findAllByCompanyIdAndEmployeeIdAndWorkDateBetween(companyId, employeeId,
                        paidStart, lastWorkingDay).stream()
                .filter(record -> !weeklyOffs.contains(record.getWorkDate().getDayOfWeek()))
                .map(record -> switch (record.getStatus()) {
                    case "ABSENT", "ON_UNPAID_LEAVE" -> BigDecimal.ONE;
                    case "HALF_DAY" -> new BigDecimal("0.5");
                    default -> ZERO;
                }).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal lopDeduction = lopAmount(monthlyGross, lopDays, divisor);
        BigDecimal salaryWorkedAmount = money(earnedGross);
        BigDecimal salaryPayable = money(salaryWorkedAmount.subtract(lopDeduction).max(ZERO));
        int workedDays = Math.toIntExact(java.time.temporal.ChronoUnit.DAYS.between(paidStart, lastWorkingDay) + 1);
        String currency = payrollConfig.getCurrency() == null ? "INR" : payrollConfig.getCurrency();
        return new SettlementPayBasis(currency, monthlyBasic, monthlyGross, monthlyStatutoryWages,
                workedDays, salaryWorkedAmount, lopDays, lopDeduction, salaryPayable, divisor);
    }

    Payslip payslip(HrService.Person actor, String itemId) {
        PayrollRunItemEntity item = actor.role() == HrService.Role.COMPANY_ADMIN
                ? payrollRunItems.findByIdAndCompanyId(itemId, actor.companyId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payslip not found."))
                : payrollRunItems.findByIdAndCompanyIdAndEmployeeId(itemId, actor.companyId(), actor.id())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payslip not found."));
        PayrollRunEntity run = payrollRuns.findByIdAndCompanyId(item.getRunId(), actor.companyId())
                .filter(value -> List.of("PAID", "SUPERSEDED").contains(value.getStatus()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payslip not found."));
        CompanyEntity company = companies.findById(actor.companyId()).orElseThrow(() -> notFound("Company not found."));
        String legalName = payrollSettings.findById(actor.companyId()).map(PayrollSettingsEntity::getLegalName).orElse(null);
        return toPayslip(item, run, company, legalName);
    }

    private record PayEmployee(String id, String name, String email, String employmentStatus,
                               LocalDate startDate, LocalDate endDate, BigDecimal salaryAmount, String payFrequency,
                               SalarySchedule salarySchedule) {}
    private record SalarySchedule(BigDecimal baseSalary, BigDecimal recurringEarnings,
                                  BigDecimal wageComponentsBeforeLop, BigDecimal recurringDeductions,
                                  BigDecimal employerContributions, String payFrequency) {}
    private record SalaryDay(BigDecimal baseSalary, BigDecimal recurringEarnings,
                             BigDecimal countedWageEarnings, BigDecimal recurringDeductions,
                             BigDecimal employerContributions, String payFrequency) {}
    private record ComponentRate(String name, String componentType, BigDecimal monthlyAmount,
                                 String statutoryCode, boolean countsAsWages) {}

    private SalaryRevisionInput validateSalaryRevisionInput(String companyId, String employeeId, SalaryRevisionInput input) {
        if (input == null || input.effectiveFrom() == null || input.monthlyAmount() == null
                || input.monthlyAmount().signum() <= 0 || input.monthlyAmount().scale() > 2)
            throw badRequest("Enter an effective date and a positive monthly salary with up to two decimal places.");
        String currency = input.currency() == null ? "" : input.currency().strip().toUpperCase(Locale.ROOT);
        if (!currency.matches("[A-Z]{3}")) throw badRequest("Use a three-letter salary currency code.");
        String companyCurrency = payrollSettings.findById(companyId).map(PayrollSettingsEntity::getCurrency).orElse("INR");
        if (!currency.equalsIgnoreCase(companyCurrency)) throw badRequest("Salary currency must match the company payroll currency (" + companyCurrency + "). Currency conversion is not supported.");
        String frequency = input.payFrequency() == null ? "MONTHLY" : input.payFrequency().strip().toUpperCase(Locale.ROOT);
        if (!List.of("MONTHLY", "MONTH").contains(frequency)) throw badRequest("Effective-dated salary revisions currently support monthly pay only.");
        String reason = clean(input.reason(), 500);
        if (reason == null) throw badRequest("Enter a reason for this salary revision.");
        List<SalaryRevisionComponentInput> requestedComponents = input.components() == null
                ? currentPayComponents(companyId, employeeId).stream().map(component -> new SalaryRevisionComponentInput(component.getName(),
                        component.getComponentType(), component.getMonthlyAmount(), component.getStatutoryCode(), component.getCountsAsWages())).toList()
                : input.components();
        List<SalaryRevisionComponentInput> components = new java.util.ArrayList<>();
        for (SalaryRevisionComponentInput component : requestedComponents) {
            if (component == null || clean(component.name(), 100) == null || component.monthlyAmount() == null
                    || component.monthlyAmount().signum() < 0 || component.monthlyAmount().scale() > 2)
                throw badRequest("Each salary component needs a name and a non-negative monthly amount with up to two decimal places.");
            String type = component.componentType() == null ? "" : component.componentType().strip().toUpperCase(Locale.ROOT);
            if (!List.of("EARNING", "EMPLOYEE_DEDUCTION", "EMPLOYER_CONTRIBUTION").contains(type))
                throw badRequest("Choose an earning, employee deduction, or employer contribution for each salary component.");
            boolean countsAsWages = Boolean.TRUE.equals(component.countsAsWages());
            if (!"EARNING".equals(type) && countsAsWages)
                throw badRequest("Only earning components can count toward statutory wages.");
            String name = clean(component.name(), 100);
            String statutoryCode = clean(component.statutoryCode(), 20);
            if ("EARNING".equals(type) && component.countsAsWages() == null)
                countsAsWages = defaultCountsAsWages(name, statutoryCode);
            components.add(new SalaryRevisionComponentInput(name, type, money(component.monthlyAmount()), statutoryCode, countsAsWages));
        }
        return new SalaryRevisionInput(input.effectiveFrom(), money(input.monthlyAmount()), currency, "MONTHLY", reason,
                input.previewedArrearsTotal() == null ? null : money(input.previewedArrearsTotal()), List.copyOf(components));
    }

    private SalaryRevisionPreview calculateSalaryRevisionPreview(String companyId, String employeeId, SalaryRevisionInput input) {
        if (salaryRevisions.existsByCompanyIdAndEmployeeIdAndEffectiveFrom(companyId, employeeId, input.effectiveFrom()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A salary revision already exists for this effective date.");
        List<EmployeeSalaryRevisionEntity> existing = salaryRevisions.findAllByCompanyIdAndEmployeeIdOrderByEffectiveFromDesc(companyId, employeeId);
        List<EmployeePayComponentEntity> liveComponents = currentPayComponents(companyId, employeeId);
        BigDecimal legacySalary = legacySalary(companyId, employeeId).map(EmployeeProfileEntity::getSalaryAmount).orElse(null);
        SalaryDay previous = salaryDay(companyId, employeeId, input.effectiveFrom().minusDays(1), existing, legacySalary, legacyComponents(liveComponents));
        BigDecimal previousMonthly = previous == null ? legacySalary : previous.baseSalary();
        BigDecimal proposedEarnings = componentRateTotal(input.components().stream().map(component -> new ComponentRate(
                component.name(), component.componentType(), component.monthlyAmount(), component.statutoryCode(),
                Boolean.TRUE.equals(component.countsAsWages()))).toList(), "EARNING");
        LocalDate nextRevisionDate = existing.stream().map(EmployeeSalaryRevisionEntity::getEffectiveFrom)
                .filter(date -> date.isAfter(input.effectiveFrom())).min(LocalDate::compareTo).orElse(null);
        List<SalaryArrearPreview> arrears = new java.util.ArrayList<>();
        for (PayrollRunEntity run : payrollRuns.findAllByCompanyIdOrderByPeriodYearDescPeriodMonthDescRevisionDesc(companyId)) {
            if (!"PAID".equals(run.getStatus())) continue;
            YearMonth period = YearMonth.of(run.getPeriodYear(), run.getPeriodMonth());
            if (period.atEndOfMonth().isBefore(input.effectiveFrom())) continue;
            LocalDate start = input.effectiveFrom().isAfter(period.atDay(1)) ? input.effectiveFrom() : period.atDay(1);
            LocalDate end = nextRevisionDate != null && nextRevisionDate.minusDays(1).isBefore(period.atEndOfMonth())
                    ? nextRevisionDate.minusDays(1) : period.atEndOfMonth();
            if (end.isBefore(start)) continue;
            PayrollRunItemEntity item = payrollRunItems.findByCompanyIdAndRunIdAndEmployeeId(companyId, run.getId(), employeeId).orElse(null);
            if (item == null) continue;
            BigDecimal oldMonthlyTotal = money(zeroIfNull(item.getBaseSalary()).add(zeroIfNull(item.getRecurringEarnings())));
            BigDecimal dailyChange = BigDecimal.ZERO;
            for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
                SalaryDay oldDay = salaryDay(companyId, employeeId, day, existing, legacySalary, legacyComponents(liveComponents));
                BigDecimal oldRate = oldDay == null || existing.isEmpty() ? oldMonthlyTotal
                        : money(oldDay.baseSalary().add(oldDay.recurringEarnings()));
                BigDecimal newRate = money(input.monthlyAmount().add(proposedEarnings));
                dailyChange = dailyChange.add(newRate.subtract(oldRate)
                        .divide(BigDecimal.valueOf(period.lengthOfMonth()), 10, RoundingMode.HALF_UP));
            }
            BigDecimal impact = money(dailyChange);
            if (impact.signum() != 0) arrears.add(new SalaryArrearPreview(run.getId(), period.getYear(), period.getMonthValue(),
                    (int) java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1, oldMonthlyTotal,
                    money(oldMonthlyTotal.add(impact)), impact));
        }
        BigDecimal total = money(arrears.stream().map(SalaryArrearPreview::impact).reduce(BigDecimal.ZERO, BigDecimal::add));
        return new SalaryRevisionPreview(input.effectiveFrom(), previousMonthly, money(input.monthlyAmount()), input.currency(),
                input.components().size(), arrears, total);
    }

    private Optional<EmployeeProfileEntity> legacySalary(String companyId, String employeeId) {
        return employeeProfiles.findAllByCompanyId(companyId).stream()
                .filter(profile -> employeeId.equals(profile.getEmployeeId())).findFirst();
    }

    private List<EmployeePayComponentEntity> currentPayComponents(String companyId, String employeeId) {
        return payComponents.findAllByCompanyIdAndEmployeeIdOrderByComponentTypeAscNameAsc(companyId, employeeId).stream()
                .filter(component -> Boolean.TRUE.equals(component.getActive())).toList();
    }

    private void requireUnversionedComponentEditing(String companyId, String employeeId) {
        if (salaryRevisions.existsByCompanyIdAndEmployeeId(companyId, employeeId))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This employee has effective-dated salary revisions. Change pay components from People, then the employee HR record’s Salary and effective-dated revisions section.");
    }

    private List<ComponentRate> legacyComponents(List<EmployeePayComponentEntity> components) {
        return components.stream().map(component -> new ComponentRate(component.getName(), component.getComponentType(),
                component.getMonthlyAmount(), component.getStatutoryCode(), Boolean.TRUE.equals(component.getCountsAsWages()))).toList();
    }

    private SalaryDay salaryDay(String companyId, String employeeId, LocalDate date,
                                List<EmployeeSalaryRevisionEntity> revisions, BigDecimal legacySalary,
                                List<ComponentRate> legacyComponents) {
        EmployeeSalaryRevisionEntity revision = revisions.stream().filter(row -> !row.getEffectiveFrom().isAfter(date))
                .max(java.util.Comparator.comparing(EmployeeSalaryRevisionEntity::getEffectiveFrom)).orElse(null);
        BigDecimal base = revision == null ? legacySalary : revision.getMonthlyAmount();
        if (base == null) return null;
        List<ComponentRate> components = revision == null ? legacyComponents
                : salaryRevisionComponents.findAllByCompanyIdAndRevisionIdOrderByComponentTypeAscNameAsc(companyId, revision.getId()).stream()
                        .map(row -> new ComponentRate(row.getName(), row.getComponentType(), row.getMonthlyAmount(),
                                row.getStatutoryCode(), Boolean.TRUE.equals(row.getCountsAsWages()))).toList();
        BigDecimal earnings = componentRateTotal(components, "EARNING");
        BigDecimal countedWages = components.stream().filter(row -> "EARNING".equals(row.componentType()) && row.countsAsWages())
                .map(ComponentRate::monthlyAmount).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal deductions = componentRateTotal(components, "EMPLOYEE_DEDUCTION");
        BigDecimal employer = componentRateTotal(components, "EMPLOYER_CONTRIBUTION");
        return new SalaryDay(base, earnings, countedWages, deductions, employer,
                revision == null ? "MONTHLY" : revision.getPayFrequency());
    }

    private BigDecimal componentRateTotal(List<ComponentRate> components, String type) {
        return components.stream().filter(row -> type.equals(row.componentType())).map(ComponentRate::monthlyAmount)
                .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private SalarySchedule salarySchedule(String companyId, String employeeId, YearMonth period,
                                          BigDecimal legacySalary, String legacyFrequency) {
        List<EmployeeSalaryRevisionEntity> revisions = salaryRevisions.findAllByCompanyIdAndEmployeeIdOrderByEffectiveFromDesc(companyId, employeeId);
        List<ComponentRate> liveComponents = legacyComponents(currentPayComponents(companyId, employeeId));
        BigDecimal base = BigDecimal.ZERO, earnings = BigDecimal.ZERO, wages = BigDecimal.ZERO;
        BigDecimal deductions = BigDecimal.ZERO, employer = BigDecimal.ZERO;
        String frequency = legacyFrequency == null ? "MONTHLY" : legacyFrequency;
        for (LocalDate day = period.atDay(1); !day.isAfter(period.atEndOfMonth()); day = day.plusDays(1)) {
            SalaryDay daily = salaryDay(companyId, employeeId, day, revisions, legacySalary, liveComponents);
            if (daily == null) continue;
            BigDecimal divisor = BigDecimal.valueOf(period.lengthOfMonth());
            base = base.add(daily.baseSalary().divide(divisor, 10, RoundingMode.HALF_UP));
            earnings = earnings.add(daily.recurringEarnings().divide(divisor, 10, RoundingMode.HALF_UP));
            wages = wages.add(daily.countedWageEarnings().divide(divisor, 10, RoundingMode.HALF_UP));
            deductions = deductions.add(daily.recurringDeductions().divide(divisor, 10, RoundingMode.HALF_UP));
            employer = employer.add(daily.employerContributions().divide(divisor, 10, RoundingMode.HALF_UP));
            frequency = daily.payFrequency();
        }
        return new SalarySchedule(money(base), money(earnings), money(base.add(wages)), money(deductions),
                money(employer), frequency);
    }

    private SalaryRevision toSalaryRevision(EmployeeSalaryRevisionEntity revision) {
        return new SalaryRevision(revision.getId(), revision.getEmployeeId(), revision.getEffectiveFrom(),
                revision.getMonthlyAmount(), revision.getCurrency(), revision.getPayFrequency(), revision.getReason(),
                revision.getCreatedAt(), salaryRevisionComponents.findAllByCompanyIdAndRevisionIdOrderByComponentTypeAscNameAsc(
                        revision.getCompanyId(), revision.getId()).stream().map(component -> new SalaryComponent(component.getId(),
                        component.getName(), component.getComponentType(), component.getMonthlyAmount(), component.getStatutoryCode(),
                        Boolean.TRUE.equals(component.getCountsAsWages()))).toList());
    }

    private void applyPendingArrearsToExistingDrafts(HrService.Person actor, String employeeId) {
        for (EmployeeSalaryRevisionArrearEntity arrear : salaryRevisionArrears
                .findAllByCompanyIdAndEmployeeIdAndAppliedRunIdIsNullOrderByCreatedAtAsc(actor.companyId(), employeeId)) {
            PayrollRunEntity original = payrollRuns.findByIdAndCompanyId(arrear.getOriginalRunId(), actor.companyId()).orElse(null);
            EmployeeSalaryRevisionEntity revision = salaryRevisions.findByIdAndCompanyId(arrear.getRevisionId(), actor.companyId()).orElse(null);
            if (original == null || revision == null) continue;
            YearMonth originalPeriod = YearMonth.of(original.getPeriodYear(), original.getPeriodMonth());
            YearMonth effectivePeriod = YearMonth.from(revision.getEffectiveFrom());
            List<PayrollRunEntity> laterDrafts = payrollRuns.findAllByCompanyIdOrderByPeriodYearDescPeriodMonthDescRevisionDesc(actor.companyId()).stream()
                    .filter(run -> "DRAFT".equals(run.getStatus()))
                    .filter(run -> YearMonth.of(run.getPeriodYear(), run.getPeriodMonth()).isAfter(originalPeriod))
                    .filter(run -> YearMonth.of(run.getPeriodYear(), run.getPeriodMonth()).isAfter(effectivePeriod))
                    .sorted(java.util.Comparator.comparing((PayrollRunEntity run) -> YearMonth.of(run.getPeriodYear(), run.getPeriodMonth())))
                    .toList();
            for (PayrollRunEntity draft : laterDrafts) {
                PayrollRunEntity locked = lockRun(actor.companyId(), draft.getId());
                if (!"DRAFT".equals(locked.getStatus())) continue;
                PayrollRunItemEntity item = payrollRunItems.findByCompanyIdAndRunIdAndEmployeeId(actor.companyId(), locked.getId(), employeeId).orElse(null);
                if (item != null) {
                    attachSalaryArrear(actor, locked, item, arrear, original);
                    break;
                }
            }
        }
    }

    private void markDraftRunsForSalaryRecalculation(String companyId, String employeeId, LocalDate effectiveFrom) {
        List<EmployeeSalaryRevisionEntity> revisions = salaryRevisions.findAllByCompanyIdAndEmployeeIdOrderByEffectiveFromDesc(companyId, employeeId);
        LocalDate nextRevision = revisions.stream().map(EmployeeSalaryRevisionEntity::getEffectiveFrom)
                .filter(date -> date.isAfter(effectiveFrom)).min(LocalDate::compareTo).orElse(null);
        OffsetDateTime now = OffsetDateTime.now();
        for (PayrollRunEntity run : payrollRuns.findAllByCompanyIdOrderByPeriodYearDescPeriodMonthDescRevisionDesc(companyId)) {
            if (!"DRAFT".equals(run.getStatus())) continue;
            YearMonth period = YearMonth.of(run.getPeriodYear(), run.getPeriodMonth());
            if (period.atEndOfMonth().isBefore(effectiveFrom)
                    || (nextRevision != null && !period.atDay(1).isBefore(nextRevision))) continue;
            if (payrollRunItems.findByCompanyIdAndRunIdAndEmployeeId(companyId, run.getId(), employeeId).isEmpty()) continue;
            run.setNeedsRecalculation(true); run.setUpdatedAt(now); payrollRuns.save(run);
        }
    }

    private void applyPendingArrearsToRun(HrService.Person actor, PayrollRunEntity targetRun,
                                         PayrollRunItemEntity targetItem, YearMonth targetPeriod) {
        for (EmployeeSalaryRevisionArrearEntity arrear : salaryRevisionArrears
                .findAllByCompanyIdAndEmployeeIdAndAppliedRunIdIsNullOrderByCreatedAtAsc(actor.companyId(), targetItem.getEmployeeId())) {
            PayrollRunEntity original = payrollRuns.findByIdAndCompanyId(arrear.getOriginalRunId(), actor.companyId()).orElse(null);
            EmployeeSalaryRevisionEntity revision = salaryRevisions.findByIdAndCompanyId(arrear.getRevisionId(), actor.companyId()).orElse(null);
            if (original == null || revision == null) continue;
            YearMonth originalPeriod = YearMonth.of(original.getPeriodYear(), original.getPeriodMonth());
            YearMonth effectivePeriod = YearMonth.from(revision.getEffectiveFrom());
            if (!originalPeriod.isBefore(targetPeriod) || !effectivePeriod.isBefore(targetPeriod)) continue;
            attachSalaryArrear(actor, targetRun, targetItem, arrear, original);
        }
    }

    private void attachSalaryArrear(HrService.Person actor, PayrollRunEntity targetRun, PayrollRunItemEntity targetItem,
                                    EmployeeSalaryRevisionArrearEntity arrear, PayrollRunEntity originalRun) {
        if (!"DRAFT".equals(targetRun.getStatus())) return;
        BigDecimal impact = money(arrear.getImpact());
        BigDecimal nextNet = money(zeroIfNull(targetItem.getNetPay()).add(impact));
        if (nextNet.signum() < 0) throw badRequest("Salary recovery from " + YearMonth.of(originalRun.getPeriodYear(), originalRun.getPeriodMonth())
                + " would make net pay negative in " + YearMonth.of(targetRun.getPeriodYear(), targetRun.getPeriodMonth())
                + ". Review the recovery before creating or updating this payroll draft.");
        String originalPeriod = YearMonth.of(originalRun.getPeriodYear(), originalRun.getPeriodMonth()).toString();
        String name = (impact.signum() > 0 ? "Salary revision arrears · " : "Salary revision recovery · ") + originalPeriod;
        PayrollAdjustmentEntity adjustment = new PayrollAdjustmentEntity();
        adjustment.setId(UUID.randomUUID().toString()); adjustment.setCompanyId(actor.companyId());
        adjustment.setRunId(targetRun.getId()); adjustment.setRunItemId(targetItem.getId());
        adjustment.setEmployeeId(targetItem.getEmployeeId()); adjustment.setOriginalRunId(originalRun.getId());
        adjustment.setLineType(impact.signum() > 0 ? "ARREARS" : "RECOVERY"); adjustment.setName(name);
        adjustment.setAmount(money(impact.abs())); adjustment.setImpact(impact); adjustment.setReason(arrear.getReason());
        adjustment.setCreatedBy(actor.id()); adjustment.setCreatedAt(OffsetDateTime.now()); payrollAdjustments.save(adjustment);
        targetItem.setNetPay(nextNet); payrollRunItems.save(targetItem); touchRun(targetRun);
        arrear.setAppliedRunId(targetRun.getId()); arrear.setAppliedAt(OffsetDateTime.now()); salaryRevisionArrears.save(arrear);
        audit(actor, HrService.AuditAction.PAYROLL_ADJUSTMENT_ADDED, adjustment.getId(), adjustment.getName(),
                "employee=" + targetItem.getEmployeeId() + "; type=" + adjustment.getLineType() + "; impact=" + impact
                        + "; originalRun=" + originalRun.getId() + "; reason=" + arrear.getReason());
    }

    private Settings loadSettings(String companyId) {
        PayrollSettingsEntity settings = payrollSettings.findById(companyId).orElseThrow(() -> notFound("Payroll settings not found."));
        long activeHeadcount = accounts.findAllByCompanyId(companyId).stream()
                .filter(person -> List.of("MANAGER", "EMPLOYEE").contains(person.getRole()))
                .filter(person -> List.of("ACTIVE", "ON_LEAVE").contains(person.getEmploymentStatus())).count();
        return new Settings(settings.getLegalName(), settings.getStateCode(), settings.getCurrency(), settings.getLopDayDivisor(),
                Boolean.TRUE.equals(settings.getPtEnabled()), settings.getPtSalaryThreshold(), settings.getPtMonthlyAmount(),
                settings.getPtFebruaryAmount(), Boolean.TRUE.equals(settings.getLwfEnabled()), settings.getLwfEmployeeAmount(),
                settings.getLwfEmployerAmount(), settings.getLwfDeductionMonth() == null ? 12 : settings.getLwfDeductionMonth(),
                settings.getEmployeeDeductionWarningPercent() == null ? new BigDecimal("50") : settings.getEmployeeDeductionWarningPercent(),
                settings.getStatutoryRoundingMode() == null ? StatutoryPayrollRules.DEFAULT_ROUNDING_MODE : settings.getStatutoryRoundingMode(),
                settings.getCompanyPan(), settings.getCompanyTan(), settings.getRegisteredAddress(),
                settings.getPfEstablishmentCode(), settings.getEsiCode(),
                Boolean.TRUE.equals(settings.getOwnerSalaryEnabled()), settings.getOwnerSalaryStartDate(),
                settings.getLeaveEncashmentBasis() == null ? "BASIC" : settings.getLeaveEncashmentBasis(),
                settings.getFormerEmployeeReadOnlyDays() == null ? 90 : settings.getFormerEmployeeReadOnlyDays(),
                settings.getEsiEnabled() == null ? activeHeadcount >= 10 : settings.getEsiEnabled(),
                settings.getEsiEmployeeRate() == null ? StatutoryPayrollRules.ESI_EMPLOYEE_RATE : settings.getEsiEmployeeRate(),
                settings.getEsiEmployerRate() == null ? StatutoryPayrollRules.ESI_EMPLOYER_RATE : settings.getEsiEmployerRate(),
                settings.getEsiWageCeiling() == null ? StatutoryPayrollRules.ESI_MONTHLY_WAGE_CEILING : settings.getEsiWageCeiling(),
                settings.getEsiDisabledPersonCeiling() == null ? StatutoryPayrollRules.ESI_DISABLED_PERSON_WAGE_CEILING : settings.getEsiDisabledPersonCeiling(),
                settings.getEsiDailyWageExemption() == null ? StatutoryPayrollRules.ESI_DAILY_WAGE_EXEMPTION : settings.getEsiDailyWageExemption(),
                settings.getPfEnabled() == null ? activeHeadcount >= 20 : settings.getPfEnabled(),
                settings.getPfEmployeeRate() == null ? StatutoryPayrollRules.PF_EMPLOYEE_RATE : settings.getPfEmployeeRate(),
                settings.getPfEmployerRate() == null ? StatutoryPayrollRules.PF_EMPLOYER_RATE : settings.getPfEmployerRate(),
                settings.getPfEpsRate() == null ? StatutoryPayrollRules.PF_EPS_RATE : settings.getPfEpsRate(),
                settings.getPfWageCeiling(),
                settings.getPfEdliRate() == null ? StatutoryPayrollRules.PF_EDLI_RATE : settings.getPfEdliRate(),
                settings.getPfAdminRate() == null ? StatutoryPayrollRules.PF_ADMIN_RATE : settings.getPfAdminRate());
    }

    private PayrollSettingsEntity statutorySettings(String companyId, Settings config) {
        PayrollSettingsEntity settings = payrollSettings.findById(companyId)
                .orElseThrow(() -> notFound("Payroll settings not found."));
        settings.setEsiEnabled(config.esiEnabled());
        settings.setPfEnabled(config.pfEnabled());
        return settings;
    }

    private void ensureSettings(String companyId) {
        if (!payrollSettings.existsById(companyId)) {
            PayrollSettingsEntity settings = new PayrollSettingsEntity();
            settings.setCompanyId(companyId);
            settings.setStateCode("KA");
            settings.setCurrency("INR");
            settings.setLopDayDivisor(new BigDecimal("30"));
            settings.setPtEnabled(true);
            settings.setPtSalaryThreshold(new BigDecimal("25000"));
            settings.setPtMonthlyAmount(new BigDecimal("200"));
            settings.setPtFebruaryAmount(new BigDecimal("300"));
            settings.setLwfEnabled(false);
            settings.setLwfEmployeeAmount(new BigDecimal("50"));
            settings.setLwfEmployerAmount(new BigDecimal("100"));
            settings.setLwfDeductionMonth(12);
            settings.setEmployeeDeductionWarningPercent(new BigDecimal("50"));
            settings.setStatutoryRoundingMode(StatutoryPayrollRules.DEFAULT_ROUNDING_MODE);
            settings.setOwnerSalaryEnabled(false);
            settings.setLeaveEncashmentBasis("BASIC");
            settings.setFormerEmployeeReadOnlyDays(90);
            settings.setEsiEmployeeRate(StatutoryPayrollRules.ESI_EMPLOYEE_RATE);
            settings.setEsiEmployerRate(StatutoryPayrollRules.ESI_EMPLOYER_RATE);
            settings.setEsiWageCeiling(StatutoryPayrollRules.ESI_MONTHLY_WAGE_CEILING);
            settings.setEsiDisabledPersonCeiling(StatutoryPayrollRules.ESI_DISABLED_PERSON_WAGE_CEILING);
            settings.setEsiDailyWageExemption(StatutoryPayrollRules.ESI_DAILY_WAGE_EXEMPTION);
            settings.setPfEmployeeRate(StatutoryPayrollRules.PF_EMPLOYEE_RATE);
            settings.setPfEmployerRate(StatutoryPayrollRules.PF_EMPLOYER_RATE);
            settings.setPfEpsRate(StatutoryPayrollRules.PF_EPS_RATE);
            settings.setPfEdliRate(StatutoryPayrollRules.PF_EDLI_RATE);
            settings.setPfAdminRate(StatutoryPayrollRules.PF_ADMIN_RATE);
            settings.setUpdatedAt(OffsetDateTime.now());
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

    private boolean isOwnerSelf(HrService.Person actor, String employeeId) {
        return actor.role() == HrService.Role.COMPANY_ADMIN && actor.id().equals(employeeId);
    }

    private void requireSalaryTarget(HrService.Person actor, String employeeId, boolean requireOwnerSalaryEnabled) {
        if (isOwnerSelf(actor, employeeId)) {
            if (requireOwnerSalaryEnabled) {
                PayrollSettingsEntity config = payrollSettings.findById(actor.companyId())
                        .orElseThrow(() -> notFound("Payroll settings not found."));
                if (!Boolean.TRUE.equals(config.getOwnerSalaryEnabled()) || config.getOwnerSalaryStartDate() == null)
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Enable “I also receive a salary” and set the salary start date first.");
            }
            return;
        }
        requireCompanyEmployee(actor, employeeId);
    }

    private PayrollRunEntity storedRun(String companyId, String runId) {
        return payrollRuns.findByIdAndCompanyId(runId, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll run not found."));
    }

    // Serialize changes to a run and its items with approval and payment.
    private PayrollRunEntity lockRun(String companyId, String runId) {
        return payrollRuns.lockByIdAndCompanyId(runId, companyId)
                .orElseThrow(() -> notFound("Payroll run not found."));
    }

    private PayrollRunEntity lockDraftForEdit(String companyId, String runId) {
        PayrollRunEntity run = lockRun(companyId, runId);
        if (!"DRAFT".equals(run.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a draft payroll run can be edited.");
        return run;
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
                record.getSource(), record.getConfirmedBy() != null && people.containsKey(record.getConfirmedBy())
                        ? people.get(record.getConfirmedBy()).getName() : null, record.getConfirmedAt());
    }

    private PayComponent toComponent(EmployeePayComponentEntity component) {
        return new PayComponent(component.getId(), component.getEmployeeId(), component.getName(), component.getComponentType(),
                component.getMonthlyAmount(), component.getStatutoryCode(), Boolean.TRUE.equals(component.getCountsAsWages()),
                Boolean.TRUE.equals(component.getActive()));
    }

    private PayrollItem toItem(PayrollRunItemEntity item) {
        PayrollDeductionRulesService.Totals totals = deductionRules.totals(item.getCompanyId(), item.getId());
        PayrollStatutoryService.Totals statutoryTotals = statutoryRules.totals(item.getCompanyId(), item.getId());
        BigDecimal threshold = payrollSettings.findById(item.getCompanyId())
                .map(PayrollSettingsEntity::getEmployeeDeductionWarningPercent).orElse(new BigDecimal("50"));
        BigDecimal grossEarned = zeroIfNull(item.getGrossPay()).subtract(zeroIfNull(item.getLopDeduction())).max(BigDecimal.ZERO);
        BigDecimal otherEmployeeDeductions = zeroIfNull(item.getProfessionalTax()).add(zeroIfNull(item.getLwfEmployee()))
                .add(zeroIfNull(item.getRecurringDeductions())).add(zeroIfNull(item.getTaxWithheld()))
                .add(zeroIfNull(item.getOtherDeductions())).add(totals.employeeDeductions()).add(statutoryTotals.employeeDeductions())
                .add(adjustmentImpact(item.getCompanyId(), item.getId()).negate().max(BigDecimal.ZERO));
        boolean overLimit = grossEarned.signum() > 0 && otherEmployeeDeductions.multiply(new BigDecimal("100"))
                .compareTo(grossEarned.multiply(zeroIfNull(threshold))) > 0;
        BigDecimal minimumWage = minimumWages.configuredMinimum(item.getCompanyId(), item.getEmployeeId());
        BigDecimal wageEarnings = money(grossEarned);
        boolean minimumWageWarning = minimumWage != null && wageEarnings.compareTo(minimumWage) < 0;
        return new PayrollItem(item.getId(), item.getEmployeeId(), item.getEmployeeName(), item.getWorkEmail(), item.getBaseSalary(),
                item.getRecurringEarnings(), item.getVariableEarnings(), item.getLopDays(), item.getLopDeduction(),
                item.getProfessionalTax(), item.getLwfEmployee(), item.getRecurringDeductions(), item.getTaxWithheld(),
                item.getOtherDeductions(), item.getEmployerContributions(), item.getGrossPay(), item.getStatutoryWages(),
                totals.employeeDeductions().add(statutoryTotals.employeeDeductions()),
                totals.employerContributions().add(statutoryTotals.employerContributions()),
                employeeDeductionLines(item.getCompanyId(), item.getId()), employerContributionLines(item.getCompanyId(), item.getId()),
                adjustmentLines(item.getCompanyId(), item),
                overLimit, item.getNetPay(), item.getNotes(), minimumWage, wageEarnings, minimumWageWarning);
    }

    private List<PayrollDeductionRulesService.LineView> employeeDeductionLines(String companyId, String itemId) {
        java.util.ArrayList<PayrollDeductionRulesService.LineView> result = new java.util.ArrayList<>(deductionRules.deductions(companyId, itemId));
        result.addAll(statutoryRules.deductions(companyId, itemId));
        return List.copyOf(result);
    }

    private List<PayrollDeductionRulesService.LineView> employerContributionLines(String companyId, String itemId) {
        java.util.ArrayList<PayrollDeductionRulesService.LineView> result = new java.util.ArrayList<>(deductionRules.employerContributions(companyId, itemId));
        result.addAll(statutoryRules.employerContributions(companyId, itemId));
        return List.copyOf(result);
    }

    private BigDecimal calculateNetAfterRuleDeductions(PayrollRunItemEntity item, BigDecimal ruleDeductions) {
        return money(zeroIfNull(item.getGrossPay()).subtract(zeroIfNull(item.getLopDeduction()))
                .subtract(zeroIfNull(item.getProfessionalTax())).subtract(zeroIfNull(item.getLwfEmployee()))
                .subtract(zeroIfNull(item.getRecurringDeductions())).subtract(zeroIfNull(item.getTaxWithheld()))
                .subtract(zeroIfNull(item.getOtherDeductions())).subtract(zeroIfNull(ruleDeductions))
                .add(adjustmentImpact(item.getCompanyId(), item.getId())));
    }

    private PayrollRun toRun(PayrollRunEntity run, List<PayrollRunItemEntity> items) {
        BigDecimal gross = items.stream().map(PayrollRunItemEntity::getGrossPay).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal net = items.stream().map(PayrollRunItemEntity::getNetPay).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PayrollRun(run.getId(), run.getPeriodYear(), run.getPeriodMonth(), run.getCurrency(), run.getStatus(),
                items.size(), money(gross), money(net), run.getCreatedAt(), run.getApprovedAt(), run.getPaidAt(),
                Boolean.TRUE.equals(run.getNeedsRecalculation()), items.stream().filter(item -> toItem(item).deductionsOverLimit()).count(),
                run.getRevision() == null ? 1 : run.getRevision(), run.getRevisionDate(), run.getRevisionReason(),
                run.getSupersededByRunId(), run.getSupersededAt());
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

    private List<MissingSalaryEmployee> missingPayrollSalaries(String companyId, YearMonth period) {
        ensureSettings(companyId);
        Settings config = loadSettings(companyId);
        Map<String, EmployeeProfileEntity> profiles = employeeProfiles.findAllByCompanyId(companyId).stream()
                .collect(java.util.stream.Collectors.toMap(EmployeeProfileEntity::getEmployeeId, profile -> profile));
        return accounts.findAllByCompanyId(companyId).stream()
                .filter(person -> List.of("MANAGER", "EMPLOYEE").contains(person.getRole())
                        || (config.ownerSalaryEnabled() && "COMPANY_ADMIN".equals(person.getRole())))
                .filter(person -> List.of("ACTIVE", "ON_LEAVE").contains(person.getEmploymentStatus()))
                .filter(person -> {
                    LocalDate employmentStart = "COMPANY_ADMIN".equals(person.getRole())
                            ? config.ownerSalaryStartDate() : person.getStartDate();
                    return employmentStart == null || !employmentStart.isAfter(period.atEndOfMonth());
                })
                .filter(person -> person.getEndDate() == null || !person.getEndDate().isBefore(period.atDay(1)))
                .map(person -> {
                    EmployeeProfileEntity profile = profiles.get(person.getId());
                    BigDecimal legacySalary = profile == null ? null : profile.getSalaryAmount();
                    String legacyFrequency = profile == null ? null : profile.getPayFrequency();
                    SalarySchedule schedule = salarySchedule(companyId, person.getId(), period, legacySalary, legacyFrequency);
                    boolean monthlySalaryConfigured = schedule.baseSalary() != null && schedule.baseSalary().signum() > 0
                            && schedule.payFrequency() != null
                            && schedule.payFrequency().toUpperCase(Locale.ROOT).startsWith("MONTH");
                    return monthlySalaryConfigured ? null : new MissingSalaryEmployee(person.getId(), person.getName(),
                            schedule.baseSalary() == null || schedule.baseSalary().signum() <= 0
                                    ? "No effective monthly salary for this pay period."
                                    : "Pay frequency is not monthly.");
                })
                .filter(java.util.Objects::nonNull)
                .sorted(java.util.Comparator.comparing(MissingSalaryEmployee::employeeName))
                .toList();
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
                    PayrollRunEntity priorRun = payrollRuns.findTopByCompanyIdAndPeriodYearAndPeriodMonthOrderByRevisionDesc(companyId, period.getYear(), period.getMonthValue()).orElse(null);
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
                item.getEmployerContributions(), employeeDeductionLines(item.getCompanyId(), item.getId()),
                employerContributionLines(item.getCompanyId(), item.getId()), adjustmentLines(item.getCompanyId(), item),
                run.getPaidAt(), run.getStatus(), run.getRevision() == null ? 1 : run.getRevision(),
                run.getRevisionDate(), run.getRevisionReason());
    }

    private BigDecimal adjustmentImpact(String companyId, String runItemId) {
        return money(payrollAdjustments.findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(companyId, runItemId).stream()
                .map(PayrollAdjustmentEntity::getImpact).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private List<AdjustmentLine> adjustmentLines(String companyId, PayrollRunItemEntity item) {
        return payrollAdjustments.findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(companyId, item.getId()).stream()
                .map(adjustment -> {
                    PayrollRunEntity original = adjustment.getOriginalRunId() == null ? null
                            : payrollRuns.findByIdAndCompanyId(adjustment.getOriginalRunId(), companyId).orElse(null);
                    return new AdjustmentLine(adjustment.getId(), adjustment.getEmployeeId(), adjustment.getOriginalRunId(),
                            original == null ? 0 : original.getPeriodYear(), original == null ? 0 : original.getPeriodMonth(),
                            adjustment.getLineType(), adjustment.getName(), adjustment.getAmount(), adjustment.getImpact(),
                            adjustment.getReason(), adjustment.getCreatedAt());
                }).toList();
    }

    private void touchRun(PayrollRunEntity run) {
        run.setUpdatedAt(OffsetDateTime.now()); payrollRuns.save(run);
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

    private static BigDecimal positive(BigDecimal amount, String label) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2) throw badRequest("Enter a valid " + label + ".");
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal percentage(BigDecimal amount, String label) {
        if (amount == null || amount.signum() < 0 || amount.compareTo(new BigDecimal("100")) > 0 || amount.scale() > 4)
            throw badRequest("Enter a " + label + " between 0 and 100 with up to four decimals.");
        return amount;
    }

    private static String clean(String value, int max) {
        if (value == null || value.isBlank()) return null;
        String result = value.strip();
        if (result.length() > max) throw badRequest("A text field is longer than allowed.");
        return result;
    }

    private static String normalizedOptional(String value, int max) {
        String result = clean(value, max);
        return result == null ? null : result.toUpperCase(Locale.ROOT);
    }

    private static void requireCompanyOwner(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN) throw forbidden("Only the Company Owner can manage payroll.");
    }

    private static void requireSalaryOwnerOrSelf(HrService.Person actor, String employeeId) {
        if (actor.companyId() == null || (actor.role() != HrService.Role.COMPANY_ADMIN && !actor.id().equals(employeeId)))
            throw forbidden("Salary details are available only to the Company Owner and the employee.");
    }

    private static ResponseStatusException forbidden(String message) { return new ResponseStatusException(HttpStatus.FORBIDDEN, message); }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}
