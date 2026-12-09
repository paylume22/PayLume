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
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class PayrollService {
    record Settings(String legalName, String stateCode, String currency, BigDecimal lopDayDivisor,
                    boolean ptEnabled, BigDecimal ptSalaryThreshold, BigDecimal ptMonthlyAmount,
                    BigDecimal ptFebruaryAmount, boolean lwfEnabled, BigDecimal lwfEmployeeAmount,
                    BigDecimal lwfEmployerAmount, int lwfDeductionMonth) {}
    record SettingsInput(String legalName, String stateCode, String currency, BigDecimal lopDayDivisor,
                         Boolean ptEnabled, BigDecimal ptSalaryThreshold, BigDecimal ptMonthlyAmount,
                         BigDecimal ptFebruaryAmount, Boolean lwfEnabled, BigDecimal lwfEmployeeAmount,
                         BigDecimal lwfEmployerAmount, Integer lwfDeductionMonth) {}
    record AttendanceRecord(String id, String employeeId, String employeeName, LocalDate workDate,
                            LocalTime checkIn, LocalTime checkOut, String status, String note,
                            OffsetDateTime updatedAt) {}
    record AttendanceInput(LocalDate workDate, LocalTime checkIn, LocalTime checkOut, String status, String note) {}
    record PayComponent(String id, String employeeId, String name, String componentType,
                        BigDecimal monthlyAmount, String statutoryCode, boolean active) {}
    record PayComponentInput(String name, String componentType, BigDecimal monthlyAmount, String statutoryCode) {}
    record PayrollRun(String id, int periodYear, int periodMonth, String currency, String status,
                      int employeeCount, BigDecimal grossTotal, BigDecimal netTotal,
                      OffsetDateTime createdAt, OffsetDateTime approvedAt, OffsetDateTime paidAt) {}
    record PayrollItem(String id, String employeeId, String employeeName, String workEmail,
                       BigDecimal baseSalary, BigDecimal recurringEarnings, BigDecimal variableEarnings,
                       BigDecimal lopDays, BigDecimal lopDeduction, BigDecimal professionalTax,
                       BigDecimal lwfEmployee, BigDecimal recurringDeductions, BigDecimal taxWithheld,
                       BigDecimal otherDeductions, BigDecimal employerContributions, BigDecimal grossPay,
                       BigDecimal netPay, String notes) {}
    record PayrollAdjustment(BigDecimal variableEarnings, BigDecimal lopDays,
                             BigDecimal taxWithheld, BigDecimal otherDeductions, String notes) {}
    record Payslip(String id, String employeeId, String employeeName, String workEmail,
                   String companyName, String legalName, String currency, int periodYear, int periodMonth,
                   BigDecimal baseSalary, BigDecimal recurringEarnings, BigDecimal variableEarnings,
                   BigDecimal grossPay, BigDecimal lopDays, BigDecimal lopDeduction, BigDecimal professionalTax,
                   BigDecimal lwfEmployee, BigDecimal recurringDeductions, BigDecimal taxWithheld,
                   BigDecimal otherDeductions, BigDecimal netPay, BigDecimal employerContributions,
                   OffsetDateTime paidAt) {}

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");
    private final JdbcClient jdbc;
    private final HrService hr;

    PayrollService(JdbcClient jdbc, HrService hr) {
        this.jdbc = jdbc;
        this.hr = hr;
    }

    List<AttendanceRecord> attendance(HrService.Person actor, int year, int month) {
        YearMonth period = period(year, month);
        String scope = switch (actor.role()) {
            case COMPANY_ADMIN -> "";
            case MANAGER -> "AND (a.id = :actor OR a.manager_id = :actor)";
            case EMPLOYEE -> "AND a.id = :actor";
            default -> throw forbidden("Platform Owner cannot access company attendance.");
        };
        var query = jdbc.sql("""
                SELECT r.id, r.employee_id, a.name AS employee_name, r.work_date,
                       r.check_in, r.check_out, r.status, r.note, r.updated_at
                FROM attendance_records r JOIN accounts a ON a.id = r.employee_id AND a.company_id = r.company_id
                WHERE r.company_id = :company AND r.work_date BETWEEN :start AND :end
                """ + scope + " ORDER BY a.name, r.work_date")
                .param("company", actor.companyId()).param("start", period.atDay(1)).param("end", period.atEndOfMonth());
        if (!actor.role().equals(HrService.Role.COMPANY_ADMIN)) query = query.param("actor", actor.id());
        return query.query(AttendanceRecord.class).list();
    }

    @Transactional
    AttendanceRecord saveAttendance(HrService.Person actor, String employeeId, AttendanceInput input) {
        if (actor.role() == HrService.Role.OWNER) throw forbidden("Platform Owner cannot access company attendance.");
        if (input.workDate() == null || input.workDate().isAfter(LocalDate.now(BUSINESS_ZONE))) throw badRequest("Attendance date must be today or earlier.");
        String status = input.status() == null ? "PRESENT" : input.status().strip().toUpperCase(Locale.ROOT);
        if (!List.of("PRESENT", "ABSENT", "HALF_DAY").contains(status)) throw badRequest("Choose present, absent, or half day.");
        boolean self = actor.id().equals(employeeId);
        if (!self) {
            if (actor.role() == HrService.Role.EMPLOYEE) throw forbidden("Employees can only update their own attendance.");
            String sql = "SELECT COUNT(*) FROM accounts WHERE id = :employee AND company_id = :company AND role IN ('MANAGER','EMPLOYEE')";
            if (actor.role() == HrService.Role.MANAGER) sql += " AND manager_id = :actor";
            var check = jdbc.sql(sql).param("employee", employeeId).param("company", actor.companyId());
            if (actor.role() == HrService.Role.MANAGER) check = check.param("actor", actor.id());
            if (check.query(Long.class).single() != 1) throw forbidden("You can update attendance only for your own direct reports.");
        }
        if ("PRESENT".equals(status) && input.checkIn() != null && input.checkOut() != null && input.checkOut().isBefore(input.checkIn())) {
            throw badRequest("Check-out time must be after check-in time.");
        }
        if (!"PRESENT".equals(status) && (input.checkIn() != null || input.checkOut() != null)) {
            throw badRequest("Check-in times are only used for a present day.");
        }
        if (self && actor.employmentStatus() != HrService.EmploymentStatus.ACTIVE) throw forbidden("Only active employees can record attendance.");
        long existing = jdbc.sql("SELECT COUNT(*) FROM attendance_records WHERE company_id = :company AND employee_id = :employee AND work_date = :date")
                .param("company", actor.companyId()).param("employee", employeeId).param("date", input.workDate()).query(Long.class).single();
        if (existing == 0) {
            jdbc.sql("INSERT INTO attendance_records (id, company_id, employee_id, work_date, check_in, check_out, status, note, updated_by) VALUES (:id,:company,:employee,:date,:checkIn,:checkOut,:status,:note,:actor)")
                    .param("id", UUID.randomUUID().toString()).param("company", actor.companyId()).param("employee", employeeId)
                    .param("date", input.workDate()).param("checkIn", input.checkIn()).param("checkOut", input.checkOut())
                    .param("status", status).param("note", clean(input.note(), 500)).param("actor", actor.id()).update();
        } else {
            jdbc.sql("UPDATE attendance_records SET check_in = :checkIn, check_out = :checkOut, status = :status, note = :note, updated_by = :actor, updated_at = CURRENT_TIMESTAMP WHERE company_id = :company AND employee_id = :employee AND work_date = :date")
                    .param("checkIn", input.checkIn()).param("checkOut", input.checkOut()).param("status", status)
                    .param("note", clean(input.note(), 500)).param("actor", actor.id()).param("company", actor.companyId())
                    .param("employee", employeeId).param("date", input.workDate()).update();
        }
        return jdbc.sql("""
                SELECT r.id, r.employee_id, a.name AS employee_name, r.work_date,
                       r.check_in, r.check_out, r.status, r.note, r.updated_at
                FROM attendance_records r JOIN accounts a ON a.id = r.employee_id AND a.company_id = r.company_id
                WHERE r.company_id = :company AND r.employee_id = :employee AND r.work_date = :date
                """).param("company", actor.companyId()).param("employee", employeeId).param("date", input.workDate())
                .query(AttendanceRecord.class).single();
    }

    List<PayComponent> components(HrService.Person actor, String employeeId) {
        assertOwnerOrSelfOrManager(actor, employeeId);
        return jdbc.sql("""
                SELECT id, employee_id, name, component_type, monthly_amount, statutory_code, active
                FROM employee_pay_components WHERE company_id = :company AND employee_id = :employee
                ORDER BY component_type, name
                """).param("company", actor.companyId()).param("employee", employeeId).query(PayComponent.class).list();
    }

    @Transactional
    PayComponent addComponent(HrService.Person actor, String employeeId, PayComponentInput input) {
        requireCompanyOwner(actor);
        String type = input.componentType() == null ? "" : input.componentType().strip().toUpperCase(Locale.ROOT);
        if (!List.of("EARNING", "EMPLOYEE_DEDUCTION", "EMPLOYER_CONTRIBUTION").contains(type)) throw badRequest("Choose an earning, employee deduction, or employer contribution.");
        if (input.monthlyAmount() == null || input.monthlyAmount().signum() < 0 || input.monthlyAmount().scale() > 2) throw badRequest("Enter a monthly amount with up to two decimal places.");
        if (clean(input.name(), 100) == null) throw badRequest("Enter a component name.");
        requireCompanyEmployee(actor, employeeId);
        String id = UUID.randomUUID().toString();
        String code = clean(input.statutoryCode(), 20);
        jdbc.sql("INSERT INTO employee_pay_components (id, company_id, employee_id, name, component_type, monthly_amount, statutory_code) VALUES (:id,:company,:employee,:name,:type,:amount,:code)")
                .param("id", id).param("company", actor.companyId()).param("employee", employeeId)
                .param("name", clean(input.name(), 100)).param("type", type).param("amount", money(input.monthlyAmount()))
                .param("code", code).update();
        return jdbc.sql("SELECT id, employee_id, name, component_type, monthly_amount, statutory_code, active FROM employee_pay_components WHERE id = :id")
                .param("id", id).query(PayComponent.class).single();
    }

    @Transactional
    void removeComponent(HrService.Person actor, String componentId) {
        requireCompanyOwner(actor);
        jdbc.sql("UPDATE employee_pay_components SET active = FALSE WHERE company_id = :company AND id = :id")
                .param("company", actor.companyId()).param("id", componentId).update();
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
        ensureSettings(actor.companyId());
        jdbc.sql("""
                UPDATE payroll_settings SET legal_name = :legal, state_code = :state, currency = :currency,
                    lop_day_divisor = :divisor, pt_enabled = :ptEnabled, pt_salary_threshold = :ptThreshold,
                    pt_monthly_amount = :ptMonthly, pt_february_amount = :ptFebruary, lwf_enabled = :lwfEnabled,
                    lwf_employee_amount = :lwfEmployee, lwf_employer_amount = :lwfEmployer,
                    lwf_deduction_month = :lwfMonth, updated_at = CURRENT_TIMESTAMP WHERE company_id = :company
                """).param("legal", clean(input.legalName(), 160)).param("state", state).param("currency", currency)
                .param("divisor", input.lopDayDivisor()).param("ptEnabled", Boolean.TRUE.equals(input.ptEnabled()))
                .param("ptThreshold", nonNegative(input.ptSalaryThreshold(), "PT salary threshold"))
                .param("ptMonthly", nonNegative(input.ptMonthlyAmount(), "Monthly PT amount"))
                .param("ptFebruary", nonNegative(input.ptFebruaryAmount(), "February PT amount"))
                .param("lwfEnabled", Boolean.TRUE.equals(input.lwfEnabled()))
                .param("lwfEmployee", nonNegative(input.lwfEmployeeAmount(), "Employee LWF contribution"))
                .param("lwfEmployer", nonNegative(input.lwfEmployerAmount(), "Employer LWF contribution"))
                .param("lwfMonth", lwfMonth).param("company", actor.companyId()).update();
        return loadSettings(actor.companyId());
    }

    @Transactional
    PayrollRun createRun(HrService.Person actor, int year, int month) {
        requireCompanyOwner(actor);
        YearMonth period = period(year, month);
        if (period.isAfter(YearMonth.now(BUSINESS_ZONE))) throw badRequest("A payroll run cannot be created for a future month.");
        ensureSettings(actor.companyId());
        if (jdbc.sql("SELECT COUNT(*) FROM payroll_runs WHERE company_id = :company AND period_year = :year AND period_month = :month")
                .param("company", actor.companyId()).param("year", year).param("month", month).query(Long.class).single() > 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A payroll run already exists for this month.");
        List<PayEmployee> employees = jdbc.sql("""
                SELECT a.id, a.name, a.email, a.employment_status, a.start_date, a.end_date,
                       p.salary_amount, p.pay_frequency
                FROM accounts a LEFT JOIN employee_profiles p ON p.employee_id = a.id AND p.company_id = a.company_id
                WHERE a.company_id = :company AND a.role IN ('MANAGER','EMPLOYEE')
                  AND a.employment_status IN ('ACTIVE','ON_LEAVE')
                  AND (a.start_date IS NULL OR a.start_date <= :periodEnd)
                  AND (a.end_date IS NULL OR a.end_date >= :periodStart)
                ORDER BY a.name
                """).param("company", actor.companyId()).param("periodStart", period.atDay(1)).param("periodEnd", period.atEndOfMonth())
                .query(PayEmployee.class).list();
        List<PayEmployee> configured = employees.stream().filter(employee -> employee.salaryAmount() != null
                && employee.salaryAmount().signum() > 0 && employee.payFrequency() != null
                && employee.payFrequency().toUpperCase(Locale.ROOT).startsWith("MONTH")).toList();
        if (configured.isEmpty()) throw badRequest("Add a monthly salary to at least one active Employee or Manager before creating a payroll run.");
        Settings config = loadSettings(actor.companyId());
        String runId = UUID.randomUUID().toString();
        jdbc.sql("INSERT INTO payroll_runs (id, company_id, period_year, period_month, currency, created_by) VALUES (:id,:company,:year,:month,:currency,:actor)")
                .param("id", runId).param("company", actor.companyId()).param("year", year).param("month", month)
                .param("currency", config.currency()).param("actor", actor.id()).update();
        for (PayEmployee employee : configured) {
            BigDecimal earning = componentTotal(actor.companyId(), employee.id(), "EARNING");
            BigDecimal employeeDeduction = componentTotal(actor.companyId(), employee.id(), "EMPLOYEE_DEDUCTION");
            BigDecimal employerContribution = componentTotal(actor.companyId(), employee.id(), "EMPLOYER_CONTRIBUTION");
            BigDecimal gross = money(employee.salaryAmount().add(earning));
            BigDecimal lop = attendanceLop(actor.companyId(), employee.id(), period);
            BigDecimal lopDeduction = lopAmount(gross, lop, config.lopDayDivisor());
            BigDecimal pt = professionalTax(config, period, gross.subtract(lopDeduction));
            BigDecimal lwfEmployee = Boolean.TRUE.equals(config.lwfEnabled()) && month == config.lwfDeductionMonth()
                    && employeeActiveOn(employee, period.atEndOfMonth()) ? config.lwfEmployeeAmount() : ZERO;
            BigDecimal lwfEmployer = lwfEmployee.signum() > 0 ? config.lwfEmployerAmount() : ZERO;
            BigDecimal net = money(gross.subtract(lopDeduction).subtract(pt).subtract(lwfEmployee).subtract(employeeDeduction));
            if (net.signum() < 0) throw badRequest("A payroll deduction exceeds gross pay for " + employee.name() + ". Review the employee’s monthly components.");
            jdbc.sql("""
                    INSERT INTO payroll_run_items (id, company_id, run_id, employee_id, employee_name, work_email,
                        base_salary, recurring_earnings, lop_days, lop_deduction, professional_tax, lwf_employee,
                        recurring_deductions, employer_contributions, gross_pay, net_pay)
                    VALUES (:id,:company,:run,:employee,:name,:email,:base,:earnings,:lop,:lopDeduction,:pt,:lwf,
                        :deductions,:employer,:gross,:net)
                    """).param("id", UUID.randomUUID().toString()).param("company", actor.companyId()).param("run", runId)
                    .param("employee", employee.id()).param("name", employee.name()).param("email", employee.email())
                    .param("base", money(employee.salaryAmount())).param("earnings", earning).param("lop", lop)
                    .param("lopDeduction", lopDeduction).param("pt", pt).param("lwf", lwfEmployee)
                    .param("deductions", employeeDeduction).param("employer", money(employerContribution.add(lwfEmployer)))
                    .param("gross", gross).param("net", net).update();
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
        PayrollItem current = item(actor.companyId(), runId, employeeId);
        if (input.lopDays().compareTo(settings.lopDayDivisor()) > 0) throw badRequest("Loss-of-pay days cannot exceed the configured divisor.");
        BigDecimal gross = money(current.baseSalary().add(current.recurringEarnings()).add(input.variableEarnings()));
        BigDecimal lopDeduction = lopAmount(gross, input.lopDays(), settings.lopDayDivisor());
        BigDecimal pt = professionalTax(settings, YearMonth.of(run.periodYear(), run.periodMonth()), gross.subtract(lopDeduction));
        BigDecimal lwfEmployee = current.lwfEmployee();
        BigDecimal employeeDeductions = current.recurringDeductions();
        BigDecimal totalDeductions = lopDeduction.add(pt).add(lwfEmployee).add(employeeDeductions).add(input.taxWithheld()).add(input.otherDeductions());
        BigDecimal net = money(gross.subtract(totalDeductions));
        if (net.signum() < 0) throw badRequest("Total deductions cannot exceed pay after loss-of-pay adjustment.");
        jdbc.sql("""
                UPDATE payroll_run_items SET variable_earnings = :variable, lop_days = :lop, lop_deduction = :lopDeduction,
                    professional_tax = :pt, tax_withheld = :tax, other_deductions = :other, gross_pay = :gross,
                    net_pay = :net, notes = :notes
                WHERE company_id = :company AND run_id = :run AND employee_id = :employee
                """).param("variable", money(input.variableEarnings())).param("lop", input.lopDays())
                .param("lopDeduction", lopDeduction).param("pt", pt).param("tax", money(input.taxWithheld()))
                .param("other", money(input.otherDeductions())).param("gross", gross).param("net", net)
                .param("notes", clean(input.notes(), 500)).param("company", actor.companyId()).param("run", runId).param("employee", employeeId).update();
        return item(actor.companyId(), runId, employeeId);
    }

    @Transactional
    PayrollRun approve(HrService.Person actor, String runId) {
        requireCompanyOwner(actor);
        PayrollRun run = run(actor.companyId(), runId);
        if (!"DRAFT".equals(run.status()) || run.employeeCount() == 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a non-empty draft run can be approved.");
        jdbc.sql("UPDATE payroll_runs SET status = 'APPROVED', approved_by = :actor, approved_at = CURRENT_TIMESTAMP WHERE company_id = :company AND id = :id AND status = 'DRAFT'")
                .param("actor", actor.id()).param("company", actor.companyId()).param("id", runId).update();
        return run(actor.companyId(), runId);
    }

    @Transactional
    PayrollRun markPaid(HrService.Person actor, String runId) {
        requireCompanyOwner(actor);
        PayrollRun run = run(actor.companyId(), runId);
        if (!"APPROVED".equals(run.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Approve the payroll run before marking it paid.");
        jdbc.sql("UPDATE payroll_runs SET status = 'PAID', paid_at = CURRENT_TIMESTAMP WHERE company_id = :company AND id = :id AND status = 'APPROVED'")
                .param("company", actor.companyId()).param("id", runId).update();
        return run(actor.companyId(), runId);
    }

    List<PayrollRun> runs(HrService.Person actor) {
        requireCompanyOwner(actor);
        return jdbc.sql("""
                SELECT r.id, r.period_year, r.period_month, r.currency, r.status, COUNT(i.id) AS employee_count,
                       COALESCE(SUM(i.gross_pay),0) AS gross_total, COALESCE(SUM(i.net_pay),0) AS net_total,
                       r.created_at, r.approved_at, r.paid_at
                FROM payroll_runs r LEFT JOIN payroll_run_items i ON i.company_id = r.company_id AND i.run_id = r.id
                WHERE r.company_id = :company GROUP BY r.id, r.period_year, r.period_month, r.currency, r.status,
                       r.created_at, r.approved_at, r.paid_at ORDER BY r.period_year DESC, r.period_month DESC
                """).param("company", actor.companyId()).query(PayrollRun.class).list();
    }

    List<PayrollItem> runItems(HrService.Person actor, String runId) {
        requireCompanyOwner(actor);
        run(actor.companyId(), runId);
        return jdbc.sql("""
                SELECT id, employee_id, employee_name, work_email, base_salary, recurring_earnings, variable_earnings,
                       lop_days, lop_deduction, professional_tax, lwf_employee, recurring_deductions, tax_withheld,
                       other_deductions, employer_contributions, gross_pay, net_pay, notes
                FROM payroll_run_items WHERE company_id = :company AND run_id = :run ORDER BY employee_name
                """).param("company", actor.companyId()).param("run", runId).query(PayrollItem.class).list();
    }

    List<Payslip> myPayslips(HrService.Person actor) {
        return jdbc.sql(payslipQuery() + " WHERE i.company_id = :company AND i.employee_id = :employee AND r.status = 'PAID' ORDER BY r.period_year DESC, r.period_month DESC")
                .param("company", actor.companyId()).param("employee", actor.id()).query(Payslip.class).list();
    }

    Payslip payslip(HrService.Person actor, String itemId) {
        var query = jdbc.sql(payslipQuery() + " WHERE i.company_id = :company AND i.id = :item AND r.status = 'PAID' "
                + (actor.role() == HrService.Role.COMPANY_ADMIN ? "" : "AND i.employee_id = :employee"))
                .param("company", actor.companyId()).param("item", itemId);
        if (actor.role() != HrService.Role.COMPANY_ADMIN) query = query.param("employee", actor.id());
        return query.query(Payslip.class).optional().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payslip not found."));
    }

    private String payslipQuery() {
        return """
                SELECT i.id, i.employee_id, i.employee_name, i.work_email, c.name AS company_name,
                       COALESCE(s.legal_name,c.name) AS legal_name, r.currency, r.period_year, r.period_month,
                       i.base_salary, i.recurring_earnings, i.variable_earnings, i.gross_pay, i.lop_days, i.lop_deduction,
                       i.professional_tax, i.lwf_employee, i.recurring_deductions, i.tax_withheld,
                       i.other_deductions, i.net_pay, i.employer_contributions, r.paid_at
                FROM payroll_run_items i JOIN payroll_runs r ON r.id = i.run_id AND r.company_id = i.company_id
                JOIN companies c ON c.id = i.company_id
                LEFT JOIN payroll_settings s ON s.company_id = i.company_id
                """;
    }

    private record PayEmployee(String id, String name, String email, String employmentStatus,
                               LocalDate startDate, LocalDate endDate, BigDecimal salaryAmount, String payFrequency) {}

    private Settings loadSettings(String companyId) {
        return jdbc.sql("SELECT legal_name, state_code, currency, lop_day_divisor, pt_enabled, pt_salary_threshold, pt_monthly_amount, pt_february_amount, lwf_enabled, lwf_employee_amount, lwf_employer_amount, lwf_deduction_month FROM payroll_settings WHERE company_id = :company")
                .param("company", companyId).query(Settings.class).single();
    }

    private void ensureSettings(String companyId) {
        long exists = jdbc.sql("SELECT COUNT(*) FROM payroll_settings WHERE company_id = :company")
                .param("company", companyId).query(Long.class).single();
        if (exists == 0) jdbc.sql("INSERT INTO payroll_settings (company_id) VALUES (:company)").param("company", companyId).update();
    }

    private BigDecimal componentTotal(String companyId, String employeeId, String type) {
        BigDecimal amount = jdbc.sql("SELECT COALESCE(SUM(monthly_amount),0) FROM employee_pay_components WHERE company_id = :company AND employee_id = :employee AND component_type = :type AND active = TRUE")
                .param("company", companyId).param("employee", employeeId).param("type", type).query(BigDecimal.class).single();
        return money(amount);
    }

    private BigDecimal attendanceLop(String companyId, String employeeId, YearMonth period) {
        BigDecimal days = jdbc.sql("SELECT COALESCE(SUM(CASE status WHEN 'ABSENT' THEN 1.0 WHEN 'HALF_DAY' THEN 0.5 ELSE 0.0 END),0) FROM attendance_records WHERE company_id = :company AND employee_id = :employee AND work_date BETWEEN :start AND :end")
                .param("company", companyId).param("employee", employeeId).param("start", period.atDay(1)).param("end", period.atEndOfMonth())
                .query(BigDecimal.class).single();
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
        return jdbc.sql("""
                SELECT r.id, r.period_year, r.period_month, r.currency, r.status, COUNT(i.id) AS employee_count,
                       COALESCE(SUM(i.gross_pay),0) AS gross_total, COALESCE(SUM(i.net_pay),0) AS net_total,
                       r.created_at, r.approved_at, r.paid_at
                FROM payroll_runs r LEFT JOIN payroll_run_items i ON i.company_id = r.company_id AND i.run_id = r.id
                WHERE r.company_id = :company AND r.id = :id GROUP BY r.id, r.period_year, r.period_month, r.currency,
                       r.status, r.created_at, r.approved_at, r.paid_at
                """).param("company", company).param("id", id).query(PayrollRun.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll run not found."));
    }

    private PayrollItem item(String company, String run, String employee) {
        return jdbc.sql("SELECT id, employee_id, employee_name, work_email, base_salary, recurring_earnings, variable_earnings, lop_days, lop_deduction, professional_tax, lwf_employee, recurring_deductions, tax_withheld, other_deductions, employer_contributions, gross_pay, net_pay, notes FROM payroll_run_items WHERE company_id = :company AND run_id = :run AND employee_id = :employee")
                .param("company", company).param("run", run).param("employee", employee).query(PayrollItem.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee payroll row not found."));
    }

    private void assertOwnerOrSelfOrManager(HrService.Person actor, String employeeId) {
        if (actor.role() == HrService.Role.COMPANY_ADMIN || actor.id().equals(employeeId)) return;
        String sql = "SELECT COUNT(*) FROM accounts WHERE id = :employee AND company_id = :company AND manager_id = :actor";
        if (actor.role() == HrService.Role.MANAGER && jdbc.sql(sql).param("employee", employeeId)
                .param("company", actor.companyId()).param("actor", actor.id()).query(Long.class).single() == 1) return;
        throw forbidden("You can view only your own pay components or those of your direct reports.");
    }

    private void requireCompanyEmployee(HrService.Person actor, String employeeId) {
        if (jdbc.sql("SELECT COUNT(*) FROM accounts WHERE id = :employee AND company_id = :company AND role IN ('MANAGER','EMPLOYEE')")
                .param("employee", employeeId).param("company", actor.companyId()).query(Long.class).single() != 1)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found.");
    }

    private static YearMonth period(int year, int month) {
        try { return YearMonth.of(year, month); }
        catch (RuntimeException error) { throw badRequest("Choose a valid payroll month and year."); }
    }

    private static BigDecimal money(BigDecimal amount) {
        return (amount == null ? ZERO : amount).setScale(2, RoundingMode.HALF_UP);
    }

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
