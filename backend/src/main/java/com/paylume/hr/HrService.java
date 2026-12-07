package com.paylume.hr;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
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
    enum LeaveType { ANNUAL, SICK, PERSONAL, OTHER }
    enum Decision { APPROVED, REJECTED }

    record Company(String id, String name, LocalDate createdOn, long peopleCount) {}
    record Person(String id, String name, String email, Role role, String companyId, String companyName,
                  String managerId, String managerName) {}
    record Holiday(String id, String name, LocalDate date) {}
    record Leave(String id, String employeeName, String reviewerName, LeaveType type, LocalDate start, LocalDate end,
                 String status, String reviewNote) {}

    private static final String OWNER_ID = "00000000-0000-0000-0000-000000000001";
    private static final String PERSON_QUERY = """
            SELECT a.id, a.name, a.email, a.role, a.company_id, c.name AS company_name,
                   a.manager_id, m.name AS manager_name
            FROM accounts a
            LEFT JOIN companies c ON c.id = a.company_id
            LEFT JOIN accounts m ON m.id = a.manager_id
            """;
    private static final String LEAVE_QUERY = """
            SELECT l.id, e.name AS employee_name, r.name AS reviewer_name, l.leave_type AS type,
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
        createAccount(id(), companyId, null, name, email, password, Role.COMPANY_ADMIN);
    }

    Person person(String email) {
        return jdbc.sql(PERSON_QUERY + "WHERE a.email = :email")
                .param("email", email).query(Person.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    List<Person> people(Person admin) {
        return jdbc.sql(PERSON_QUERY + "WHERE a.company_id = :company ORDER BY a.name, a.id")
                .param("company", admin.companyId()).query(Person.class).list();
    }

    void addPerson(Person admin, String name, String email, String password, Role role, String managerId) {
        String reviewer = admin.id();
        switch (role) {
            case MANAGER -> { }
            case EMPLOYEE -> reviewer = jdbc.sql("""
                    SELECT id FROM accounts WHERE company_id = :company AND id = :id AND role = 'MANAGER'
                    """).param("company", admin.companyId()).param("id", managerId)
                    .query(String.class).optional().orElseThrow(() -> badRequest("Choose a manager from your company."));
            default -> throw badRequest("Choose Employee or Manager.");
        }
        createAccount(id(), admin.companyId(), reviewer, name, email, password, role);
    }

    List<Holiday> holidays(Person person) {
        return jdbc.sql("""
                SELECT id, name, holiday_on AS date FROM holidays
                WHERE company_id = :company ORDER BY holiday_on, id
                """).param("company", person.companyId()).query(Holiday.class).list();
    }

    void addHoliday(Person admin, String name, LocalDate date) {
        try {
            jdbc.sql("INSERT INTO holidays (id, company_id, name, holiday_on) VALUES (:id, :company, :name, :date)")
                    .param("id", id()).param("company", admin.companyId())
                    .param("name", name.strip()).param("date", date).update();
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A holiday already exists on this date.");
        }
    }

    void deleteHoliday(Person admin, String id) {
        int changed = jdbc.sql("DELETE FROM holidays WHERE id = :id AND company_id = :company")
                .param("id", id).param("company", admin.companyId()).update();
        if (changed == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Holiday not found.");
        }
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

    @Transactional
    public void requestLeave(Person person, LeaveType type, LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw badRequest("The end date must be on or after the start date.");
        }
        // Serialize new requests for this employee so concurrent overlapping submissions cannot both pass.
        jdbc.sql("SELECT id FROM accounts WHERE id = :id FOR UPDATE").param("id", person.id()).query(String.class).single();
        long overlapping = jdbc.sql("""
                SELECT COUNT(*) FROM leave_requests WHERE company_id = :company AND employee_id = :employee
                    AND status IN ('PENDING', 'APPROVED') AND start_on <= :endDate AND end_on >= :startDate
                """).param("company", person.companyId()).param("employee", person.id())
                .param("startDate", start).param("endDate", end).query(Long.class).single();
        if (overlapping > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A pending or approved request overlaps these dates.");
        }
        jdbc.sql("""
                INSERT INTO leave_requests (id, company_id, employee_id, reviewer_id, leave_type, start_on, end_on, status)
                VALUES (:id, :company, :employee, :reviewer, :type, :startDate, :endDate, 'PENDING')
                """).param("id", id()).param("company", person.companyId()).param("employee", person.id())
                .param("reviewer", person.managerId()).param("type", type.name())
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
