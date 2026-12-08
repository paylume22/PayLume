package com.paylume.hr;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class HrService {
    enum Role { OWNER, COMPANY_ADMIN, MANAGER, EMPLOYEE }
    enum Decision { APPROVED, REJECTED }
    enum EmploymentStatus { ONBOARDING, ACTIVE, OFFBOARDED }
    enum AuditAction { COMPANY_REGISTERED, ACCOUNT_CREATED, EMPLOYEE_ONBOARDING_STARTED, EMPLOYEE_UPDATED, EMPLOYEE_ACTIVATED, EMPLOYEE_OFFBOARDED, MANAGER_CHANGED, HOLIDAY_ADDED, HOLIDAY_UPDATED, HOLIDAY_REMOVED, LEAVE_TYPE_ADDED }

    record Company(String id, String name, LocalDate createdOn, long peopleCount) {}
    record Person(String id, String name, String email, Role role, String companyId, String companyName,
                  String managerId, String managerName, EmploymentStatus employmentStatus, LocalDate startDate,
                  String jobTitle, String department, LocalDate endDate, String offboardingReason) {}
    record Holiday(String id, String name, LocalDate date) {}
    record AuditEvent(String id, String actorName, AuditAction action, String targetId, String targetLabel, OffsetDateTime createdAt) {}
    record LeaveType(String id, String name, boolean paid, boolean builtIn) {}
    record Leave(String id, String employeeName, String reviewerName, String type, String typeName, boolean paid,
                 LocalDate start, LocalDate end, String status, String reviewNote) {}

    private static final List<LeaveType> BUILT_IN_LEAVE_TYPES = List.of(
            new LeaveType("ANNUAL", "Annual leave", true, true),
            new LeaveType("CASUAL", "Casual leave", true, true),
            new LeaveType("SICK", "Sick leave", true, true),
            new LeaveType("PERSONAL", "Personal leave", true, true),
            new LeaveType("UNPAID", "Unpaid leave", false, true),
            new LeaveType("OTHER", "Other leave", true, true));

    private static final String OWNER_ID = "00000000-0000-0000-0000-000000000001";
    private static final String PERSON_QUERY = """
            SELECT a.id, a.name, a.email, a.role, a.company_id, c.name AS company_name,
                   a.manager_id, m.name AS manager_name, a.employment_status, a.start_date,
                   a.job_title, a.department, a.end_date, a.offboarding_reason
            FROM accounts a
            LEFT JOIN companies c ON c.id = a.company_id
            LEFT JOIN accounts m ON m.id = a.manager_id
            """;
    private static final String LEAVE_QUERY = """
            SELECT l.id, e.name AS employee_name, r.name AS reviewer_name,
                   COALESCE(l.leave_type_code, l.leave_type) AS type,
                   COALESCE(l.leave_type_name, CASE l.leave_type
                       WHEN 'ANNUAL' THEN 'Annual leave' WHEN 'SICK' THEN 'Sick leave'
                       WHEN 'PERSONAL' THEN 'Personal leave' ELSE 'Other leave' END) AS type_name,
                   COALESCE(l.leave_type_paid, TRUE) AS paid,
                   l.start_on AS "start", l.end_on AS "end", l.status, l.review_note
            FROM leave_requests l
            JOIN accounts e ON e.id = l.employee_id AND e.company_id = l.company_id
            JOIN accounts r ON r.id = l.reviewer_id AND r.company_id = l.company_id
            WHERE l.company_id = :company
            """;

    private final JdbcClient jdbc;
    private final PasswordEncoder passwords;

    HrService(JdbcClient jdbc, PasswordEncoder passwords) {
        this.jdbc = jdbc;
        this.passwords = passwords;
    }

    @org.springframework.context.annotation.Bean
    ApplicationRunner initializeOwner(@Value("${app.owner.email}") String email,
                                      @Value("${app.owner.password}") String password) {
        return (ApplicationArguments args) -> {
            if (email.isBlank() && password.isEmpty()) {
                return;
            }
            if (email.isBlank() || password.isEmpty()) {
                throw new IllegalStateException("Set both PAYLUME_OWNER_EMAIL and PAYLUME_OWNER_PASSWORD.");
            }
            if (jdbc.sql("SELECT COUNT(*) FROM accounts WHERE id = :id").param("id", OWNER_ID)
                    .query(Long.class).single() == 0) {
                createAccount(OWNER_ID, null, null, "Platform owner", email, password, Role.OWNER);
            }
        };
    }

    List<Company> companies() {
        return jdbc.sql("""
                SELECT c.id, c.name, c.created_on, COUNT(a.id) AS people_count
                FROM companies c LEFT JOIN accounts a ON a.company_id = c.id
                GROUP BY c.id, c.name, c.created_on ORDER BY c.created_on DESC, c.name, c.id
                """).query(Company.class).list();
    }

    @Transactional
    public void register(String company, String name, String email, String password) {
        String companyId = id();
        jdbc.sql("INSERT INTO companies (id, name, created_on) VALUES (:id, :name, CURRENT_DATE)")
                .param("id", companyId).param("name", company.strip()).update();
        String adminId = id();
        createAccount(adminId, companyId, null, name, email, password, Role.COMPANY_ADMIN);
        audit(companyId, adminId, AuditAction.COMPANY_REGISTERED, companyId, company.strip());
    }

    Person person(String email) {
        Person person = jdbc.sql(PERSON_QUERY + "WHERE a.email = :email")
                .param("email", email).query(Person.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (person.employmentStatus() == EmploymentStatus.OFFBOARDED) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return person;
    }

    List<Person> people(Person admin) {
        return jdbc.sql(PERSON_QUERY + "WHERE a.company_id = :company ORDER BY a.name, a.id")
                .param("company", admin.companyId()).query(Person.class).list();
    }

    @Transactional
    public void addPerson(Person admin, String name, String email, String password, Role role, String managerId,
                          LocalDate startDate, String jobTitle, String department) {
        if (role == Role.EMPLOYEE && (startDate == null || jobTitle == null || jobTitle.isBlank()
                || department == null || department.isBlank())) {
            throw badRequest("Employees need a start date, job title, and department.");
        }
        String reviewer = switch (role) {
            case MANAGER -> admin.id();
            case EMPLOYEE -> companyManager(admin.companyId(), managerId);
            default -> throw badRequest("Choose Employee or Manager.");
        };
        String accountId = id();
        createAccount(accountId, admin.companyId(), reviewer, name, email, password, role);
        if (role == Role.EMPLOYEE) {
            jdbc.sql("""
                    UPDATE accounts SET employment_status = 'ONBOARDING', start_date = :startDate,
                        job_title = :jobTitle, department = :department
                    WHERE id = :id AND company_id = :company
                    """).param("startDate", startDate).param("jobTitle", jobTitle.strip())
                    .param("department", department.strip()).param("id", accountId)
                    .param("company", admin.companyId()).update();
            audit(admin.companyId(), admin.id(), AuditAction.EMPLOYEE_ONBOARDING_STARTED, accountId, name.strip());
        } else {
            audit(admin.companyId(), admin.id(), AuditAction.ACCOUNT_CREATED, accountId, name.strip());
        }
    }

    @Transactional
    public void reassignManager(Person admin, String accountId, String managerId) {
        Person employee = jdbc.sql(PERSON_QUERY + """
                WHERE a.id = :id AND a.company_id = :company AND a.role = 'EMPLOYEE'
                """).param("id", accountId).param("company", admin.companyId())
                .query(Person.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
        if (employee.employmentStatus() == EmploymentStatus.OFFBOARDED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An offboarded employee cannot be reassigned.");
        }
        String manager = companyManager(admin.companyId(), managerId);
        int changed = jdbc.sql("""
                UPDATE accounts SET manager_id = :manager
                WHERE id = :id AND company_id = :company AND role = 'EMPLOYEE' AND manager_id <> :manager
                """).param("manager", manager).param("id", accountId).param("company", admin.companyId()).update();
        if (changed > 0) {
            audit(admin.companyId(), admin.id(), AuditAction.MANAGER_CHANGED, accountId, employee.name());
        }
    }

    @Transactional
    public void updateEmployee(Person admin, String accountId, String name, String email, String managerId,
                               LocalDate startDate, String jobTitle, String department) {
        Person employee = jdbc.sql(PERSON_QUERY + """
                WHERE a.id = :id AND a.company_id = :company AND a.role = 'EMPLOYEE'
                """).param("id", accountId).param("company", admin.companyId())
                .query(Person.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
        String manager = companyManager(admin.companyId(), managerId);
        String cleanName = name.strip();
        String cleanEmail = email.strip().toLowerCase(Locale.ROOT);
        String cleanJobTitle = jobTitle == null || jobTitle.isBlank() ? null : jobTitle.strip();
        String cleanDepartment = department == null || department.isBlank() ? null : department.strip();
        if (employee.name().equals(cleanName) && employee.email().equals(cleanEmail)
                && java.util.Objects.equals(employee.managerId(), manager)
                && java.util.Objects.equals(employee.startDate(), startDate)
                && java.util.Objects.equals(employee.jobTitle(), cleanJobTitle)
                && java.util.Objects.equals(employee.department(), cleanDepartment)) {
            return;
        }
        try {
            jdbc.sql("""
                    UPDATE accounts SET name = :name, email = :email, manager_id = :manager,
                        start_date = :startDate, job_title = :jobTitle, department = :department
                    WHERE id = :id AND company_id = :company AND role = 'EMPLOYEE'
                    """).param("name", cleanName).param("email", cleanEmail).param("manager", manager)
                    .param("startDate", startDate).param("jobTitle", cleanJobTitle).param("department", cleanDepartment)
                    .param("id", accountId).param("company", admin.companyId()).update();
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account already uses that email address.");
        }
        audit(admin.companyId(), admin.id(), AuditAction.EMPLOYEE_UPDATED, accountId, cleanName);
    }

    @Transactional
    public void changeEmployeeLifecycle(Person admin, String accountId, EmploymentStatus status,
                                       LocalDate effectiveDate, String reason) {
        jdbc.sql("""
                SELECT id FROM accounts WHERE id = :id AND company_id = :company AND role = 'EMPLOYEE' FOR UPDATE
                """).param("id", accountId).param("company", admin.companyId()).query(String.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
        Person employee = jdbc.sql(PERSON_QUERY + """
                WHERE a.id = :id AND a.company_id = :company AND a.role = 'EMPLOYEE'
                """).param("id", accountId).param("company", admin.companyId())
                .query(Person.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
        if (status == EmploymentStatus.ACTIVE && employee.employmentStatus() == EmploymentStatus.ONBOARDING) {
            if (effectiveDate.isAfter(LocalDate.now())) {
                throw badRequest("An employee cannot be activated before their start date.");
            }
            if (employee.startDate() != null && effectiveDate.isBefore(employee.startDate())) {
                throw badRequest("The activation date cannot be before the planned start date.");
            }
            jdbc.sql("UPDATE accounts SET employment_status = 'ACTIVE', start_date = :date WHERE id = :id AND company_id = :company")
                    .param("date", effectiveDate).param("id", accountId).param("company", admin.companyId()).update();
            audit(admin.companyId(), admin.id(), AuditAction.EMPLOYEE_ACTIVATED, accountId, employee.name());
            return;
        }
        if (status == EmploymentStatus.OFFBOARDED && employee.employmentStatus() == EmploymentStatus.ACTIVE) {
            String cleanReason = reason == null ? "" : reason.strip();
            if (cleanReason.isBlank()) {
                throw badRequest("Provide an offboarding reason.");
            }
            if (effectiveDate.isAfter(LocalDate.now())) {
                throw badRequest("Offboarding takes effect on or before today.");
            }
            if (employee.startDate() != null && effectiveDate.isBefore(employee.startDate())) {
                throw badRequest("The offboarding date cannot be before the employee’s start date.");
            }
            jdbc.sql("""
                    UPDATE accounts SET employment_status = 'OFFBOARDED', end_date = :date, offboarding_reason = :reason
                    WHERE id = :id AND company_id = :company
                    """).param("date", effectiveDate).param("reason", cleanReason)
                    .param("id", accountId).param("company", admin.companyId()).update();
            audit(admin.companyId(), admin.id(), AuditAction.EMPLOYEE_OFFBOARDED, accountId, employee.name());
            return;
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT, "This employee lifecycle transition is not allowed.");
    }

    private String companyManager(String company, String managerId) {
        return jdbc.sql("""
                SELECT id FROM accounts WHERE company_id = :company AND id = :id AND role = 'MANAGER'
                """).param("company", company).param("id", managerId)
                .query(String.class).optional().orElseThrow(() -> badRequest("Choose a manager from your company."));
    }

    List<Holiday> holidays(Person person) {
        return jdbc.sql("""
                SELECT id, name, holiday_on AS date FROM holidays
                WHERE company_id = :company ORDER BY holiday_on, id
                """).param("company", person.companyId()).query(Holiday.class).list();
    }

    @Transactional
    public void addHoliday(Person admin, String name, LocalDate date) {
        String holidayId = id();
        try {
            jdbc.sql("INSERT INTO holidays (id, company_id, name, holiday_on) VALUES (:id, :company, :name, :date)")
                    .param("id", holidayId).param("company", admin.companyId())
                    .param("name", name.strip()).param("date", date).update();
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A holiday already exists on this date.");
        }
        audit(admin.companyId(), admin.id(), AuditAction.HOLIDAY_ADDED, holidayId, name.strip());
    }

    @Transactional
    public void editHoliday(Person admin, String id, String name, LocalDate date) {
        Holiday current = holidayForUpdate(admin.companyId(), id);
        String title = name.strip();
        if (current.name().equals(title) && current.date().equals(date)) {
            return;
        }
        try {
            jdbc.sql("""
                    UPDATE holidays SET name = :name, holiday_on = :date WHERE id = :id AND company_id = :company
                    """).param("name", title).param("date", date).param("id", id)
                    .param("company", admin.companyId()).update();
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A holiday already exists on this date.");
        }
        audit(admin.companyId(), admin.id(), AuditAction.HOLIDAY_UPDATED, id, title);
    }

    @Transactional
    public void deleteHoliday(Person admin, String id) {
        Holiday current = holidayForUpdate(admin.companyId(), id);
        jdbc.sql("DELETE FROM holidays WHERE id = :id AND company_id = :company")
                .param("id", id).param("company", admin.companyId()).update();
        audit(admin.companyId(), admin.id(), AuditAction.HOLIDAY_REMOVED, id, current.name());
    }

    private Holiday holidayForUpdate(String companyId, String id) {
        return jdbc.sql("""
                SELECT id, name, holiday_on AS date FROM holidays
                WHERE id = :id AND company_id = :company FOR UPDATE
                """).param("id", id).param("company", companyId).query(Holiday.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Holiday not found."));
    }

    List<AuditEvent> auditEvents(Person admin) {
        return jdbc.sql("""
                SELECT e.id, a.name AS actor_name, e.action, e.target_id, e.target_label, e.created_at
                FROM company_audit_events e
                JOIN accounts a ON a.id = e.actor_id AND a.company_id = e.company_id
                WHERE e.company_id = :company
                ORDER BY e.created_at DESC, e.id DESC LIMIT 100
                """).param("company", admin.companyId()).query(AuditEvent.class).list();
    }

    private void audit(String companyId, String actorId, AuditAction action, String targetId, String targetLabel) {
        jdbc.sql("""
                INSERT INTO company_audit_events (id, company_id, actor_id, action, target_id, target_label)
                VALUES (:id, :company, :actor, :action, :target, :label)
                """).param("id", id()).param("company", companyId).param("actor", actorId)
                .param("action", action.name()).param("target", targetId).param("label", targetLabel).update();
    }

    List<Leave> leave(Person person) {
        return jdbc.sql(LEAVE_QUERY + "AND l.employee_id = :person ORDER BY l.created_at DESC, l.id")
                .param("company", person.companyId()).param("person", person.id()).query(Leave.class).list();
    }

    List<Leave> reviews(Person person) {
        return jdbc.sql(LEAVE_QUERY + """
                AND l.reviewer_id = :person
                ORDER BY CASE WHEN l.status = 'PENDING' THEN 0 ELSE 1 END, l.created_at DESC, l.id
                """).param("company", person.companyId()).param("person", person.id()).query(Leave.class).list();
    }

    List<LeaveType> leaveTypes(Person person) {
        List<LeaveType> custom = jdbc.sql("""
                SELECT id, name, paid, FALSE AS built_in FROM company_leave_types
                WHERE company_id = :company ORDER BY name_key, id
                """).param("company", person.companyId()).query(LeaveType.class).list();
        return java.util.stream.Stream.concat(BUILT_IN_LEAVE_TYPES.stream(), custom.stream()).toList();
    }

    @Transactional
    public void addLeaveType(Person admin, String name, boolean paid) {
        String title = name.strip();
        String nameKey = title.toLowerCase(Locale.ROOT);
        if (BUILT_IN_LEAVE_TYPES.stream().anyMatch(type -> type.name().equalsIgnoreCase(title))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A leave type already uses this name.");
        }
        String typeId = id();
        try {
            jdbc.sql("""
                    INSERT INTO company_leave_types (id, company_id, name, name_key, paid)
                    VALUES (:id, :company, :name, :nameKey, :paid)
                    """).param("id", typeId).param("company", admin.companyId()).param("name", title)
                    .param("nameKey", nameKey).param("paid", paid).update();
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A leave type already uses this name.");
        }
        audit(admin.companyId(), admin.id(), AuditAction.LEAVE_TYPE_ADDED, typeId, title);
    }

    private LeaveType leaveType(String companyId, String typeId) {
        return BUILT_IN_LEAVE_TYPES.stream().filter(type -> type.id().equals(typeId)).findFirst()
                .orElseGet(() -> jdbc.sql("""
                        SELECT id, name, paid, FALSE AS built_in FROM company_leave_types WHERE company_id = :company AND id = :id
                        """).param("company", companyId).param("id", typeId).query(LeaveType.class).optional()
                        .orElseThrow(() -> badRequest("Choose a leave type available in your company.")));
    }

    @Transactional
    public void requestLeave(Person person, String typeId, LocalDate start, LocalDate end) {
        if (person.role() == Role.EMPLOYEE && person.employmentStatus() != EmploymentStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only active employees can request leave.");
        }
        if (end.isBefore(start)) {
            throw badRequest("The end date must be on or after the start date.");
        }
        LeaveType type = leaveType(person.companyId(), typeId);
        String legacyType = switch (type.id()) {
            case "ANNUAL", "SICK", "PERSONAL" -> type.id();
            default -> "OTHER";
        };
        // Serialize new requests for this employee so concurrent overlapping submissions cannot both pass.
        String reviewer = jdbc.sql("SELECT manager_id FROM accounts WHERE id = :id AND company_id = :company FOR UPDATE")
                .param("id", person.id()).param("company", person.companyId()).query(String.class).single();
        long overlapping = jdbc.sql("""
                SELECT COUNT(*) FROM leave_requests WHERE company_id = :company AND employee_id = :employee
                    AND status IN ('PENDING', 'APPROVED') AND start_on <= :endDate AND end_on >= :startDate
                """).param("company", person.companyId()).param("employee", person.id())
                .param("startDate", start).param("endDate", end).query(Long.class).single();
        if (overlapping > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A pending or approved request overlaps these dates.");
        }
        jdbc.sql("""
                INSERT INTO leave_requests (id, company_id, employee_id, reviewer_id, leave_type, leave_type_code,
                    leave_type_name, leave_type_paid, start_on, end_on, status)
                VALUES (:id, :company, :employee, :reviewer, :legacyType, :type, :name, :paid, :startDate, :endDate, 'PENDING')
                """).param("id", id()).param("company", person.companyId()).param("employee", person.id())
                .param("reviewer", reviewer).param("legacyType", legacyType).param("type", type.id())
                .param("name", type.name()).param("paid", type.paid())
                .param("startDate", start).param("endDate", end).update();
    }

    void decide(Person person, String id, Decision decision, String note) {
        int changed = jdbc.sql("""
                UPDATE leave_requests SET status = :status, review_note = :note, decided_at = CURRENT_TIMESTAMP
                WHERE id = :id AND company_id = :company AND reviewer_id = :reviewer AND status = 'PENDING'
                """).param("status", decision.name()).param("note", note == null ? null : note.strip())
                .param("id", id).param("company", person.companyId()).param("reviewer", person.id()).update();
        if (changed == 0) {
            boolean assigned = jdbc.sql("""
                    SELECT COUNT(*) FROM leave_requests WHERE id = :id AND company_id = :company AND reviewer_id = :reviewer
                    """).param("id", id).param("company", person.companyId()).param("reviewer", person.id())
                    .query(Long.class).single() > 0;
            if (!assigned) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found.");
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This request has already been decided.");
        }
    }

    void changePassword(Person person, String current, String replacement) {
        String stored = jdbc.sql("SELECT password_hash FROM accounts WHERE id = :id")
                .param("id", person.id()).query(String.class).single();
        if (current.getBytes(StandardCharsets.UTF_8).length > 72 || !passwords.matches(current, stored)) {
            throw badRequest("The current password is incorrect.");
        }
        int changed = jdbc.sql("UPDATE accounts SET password_hash = :newHash WHERE id = :id AND password_hash = :oldHash")
                .param("newHash", hash(replacement)).param("id", person.id()).param("oldHash", stored).update();
        if (changed == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Password changed. Sign in again.");
        }
    }

    private void createAccount(String id, String company, String manager, String name, String email, String password, Role role) {
        try {
            jdbc.sql("""
                    INSERT INTO accounts (id, company_id, manager_id, name, email, password_hash, role)
                    VALUES (:id, :company, :manager, :name, :email, :hash, :role)
                    """).param("id", id).param("company", company).param("manager", manager).param("name", name.strip())
                    .param("email", email.strip().toLowerCase(Locale.ROOT)).param("hash", hash(password))
                    .param("role", role.name()).update();
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account already uses that email address.");
        }
    }

    private String hash(String password) {
        if (password.length() < 12 || password.isBlank() || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw badRequest("Use at least 12 characters and at most 72 UTF-8 bytes for the password.");
        }
        return passwords.encode(password);
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static String id() {
        return UUID.randomUUID().toString();
    }
}
