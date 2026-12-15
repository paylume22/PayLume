package com.workharbor.hr;

import com.workharbor.hr.security.ApiTokenSessions;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import com.workharbor.hr.entity.AccountEntity;
import com.workharbor.hr.entity.CompanyAuditEventEntity;
import com.workharbor.hr.entity.LeaveRequestEntity;
import com.workharbor.hr.entity.HolidayEntity;
import com.workharbor.hr.repository.AccountRepository;
import com.workharbor.hr.repository.CompanyAuditEventRepository;
import com.workharbor.hr.repository.LeaveRequestRepository;
import com.workharbor.hr.repository.HolidayRepository;

@Service
class HrService {
    enum Role { OWNER, COMPANY_ADMIN, MANAGER, EMPLOYEE }
    enum Decision { APPROVED, REJECTED }
    enum EmploymentStatus { ONBOARDING, ACTIVE, ON_LEAVE, OFFBOARDED }
    enum AuditAction {
        COMPANY_REGISTERED, COMPANY_PROFILE_UPDATED, COMPANY_LOGO_UPLOADED, COMPANY_LOGO_REMOVED,
        ACCOUNT_CREATED, EMPLOYEE_ONBOARDING_STARTED, EMPLOYEE_UPDATED, EMPLOYEE_ACTIVATED, EMPLOYEE_OFFBOARDED,
        EMPLOYEE_REHIRED, MANAGER_CHANGED, ACCOUNT_ROLE_CHANGED, ONBOARDING_TEMPLATE_UPDATED, ORGANIZATION_STRUCTURE_CHANGED,
        OFFER_LETTER_GENERATED, OFFER_ACCEPTED,
        HOLIDAY_ADDED, HOLIDAY_UPDATED, HOLIDAY_REMOVED, LEAVE_TYPE_ADDED, WEEKLY_OFF_DAYS_UPDATED,
        PAY_COMPONENT_WAGE_FLAG_CHANGED, ATTENDANCE_WARNING_ACKNOWLEDGED, ATTENDANCE_MONTH_REOPENED,
        PAYROLL_ADJUSTMENT_ADDED, PAYROLL_ADJUSTMENT_REMOVED, PAYROLL_RUN_REOPENED, SALARY_REVISION_CREATED,
        PAYROLL_COMPANY_DETAILS_UPDATED, OWNER_SALARY_SETTING_UPDATED, LEAVE_ENCASHMENT_UPDATED,
        FULL_FINAL_SETTLEMENT_CREATED, FULL_FINAL_SETTLEMENT_APPROVED, FULL_FINAL_SETTLEMENT_PAID,
        FULL_FINAL_SETTLEMENT_LINE_ADDED, FULL_FINAL_SETTLEMENT_LINE_REMOVED, BANK_DETAILS_CHANGE_REQUESTED,
        BANK_DETAILS_UPDATED, BANK_DETAILS_CHANGE_APPROVED, BANK_DETAILS_CHANGE_REJECTED, BANK_DETAILS_REVEALED,
        BANK_TRANSFER_EXPORTED, CANDIDATE_ADDED, CANDIDATE_STAGE_CHANGED, CANDIDATE_INTERVIEW_SCHEDULED, CANDIDATE_HIRED
    }

    record Company(String id, String name, LocalDate createdOn, long peopleCount) {}
    record BulkPerson(String name, String email, Role role, String managerEmail, LocalDate startDate,
                      String jobTitle, String department, BigDecimal monthlySalary, String salaryCurrency) {}
    record ImportedAccount(String id, String email, Role role) {}
    record RegistrationCheck(boolean duplicateName, boolean matchingDomain) {}
    record OwnerAccount(String companyId, String email) {}
    record Person(String id, String name, String email, Role role, String companyId, String companyName,
                  String managerId, String managerName, EmploymentStatus employmentStatus, LocalDate startDate,
                  String jobTitle, String department, LocalDate endDate, String offboardingReason,
                  boolean companySetupComplete, boolean offerAccepted) {}
    record Holiday(String id, String name, LocalDate date) {}
    record AuditEvent(String id, String actorName, AuditAction action, String targetId, String targetLabel, String details, OffsetDateTime createdAt) {}
    record LeaveType(String id, String name, boolean paid, boolean builtIn) {}
    record Leave(String id, String employeeName, String reviewerName, String type, String typeName, boolean paid,
                 LocalDate start, LocalDate end, String status, String reviewNote, boolean insufficientBalance) {}

    private static final List<LeaveType> BUILT_IN_LEAVE_TYPES = List.of(
            new LeaveType("ANNUAL", "Annual leave", true, true),
            new LeaveType("CASUAL", "Casual leave", true, true),
            new LeaveType("SICK", "Sick leave", true, true),
            new LeaveType("PERSONAL", "Personal leave", true, true),
            new LeaveType("UNPAID", "Unpaid leave", false, true),
            new LeaveType("OTHER", "Other leave", true, true));

    private static final String OWNER_ID = "00000000-0000-0000-0000-000000000001";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String PERSON_QUERY = """
            SELECT a.id, a.name, a.email, a.role, a.company_id, c.name AS company_name,
                   a.manager_id, m.name AS manager_name, a.employment_status, a.start_date,
                   a.job_title, a.department, a.end_date, a.offboarding_reason,
                   COALESCE(c.setup_completed, TRUE) AS company_setup_complete,
                   EXISTS (SELECT 1 FROM employee_history eh
                           WHERE eh.company_id = a.company_id AND eh.employee_id = a.id
                             AND eh.event_type = 'OFFER_ACCEPTED') AS offer_accepted
            FROM accounts a
            LEFT JOIN companies c ON c.id = a.company_id
            LEFT JOIN accounts m ON m.id = a.manager_id
            """;
    private final JdbcClientExecutor jdbc;
    private final PasswordEncoder passwords;
    private final CompanyAuditEventRepository companyAuditRepository;
    private final AccountRepository accountRepository;
    private final LeaveRequestRepository leaveRequests;
    private final LeaveAttendanceService leaveAttendance;
    private final HolidayRepository holidayRepository;
    private final ApiTokenSessions apiSessions;

    HrService(JdbcClientExecutor jdbc, PasswordEncoder passwords, CompanyAuditEventRepository companyAuditRepository,
              AccountRepository accountRepository, LeaveRequestRepository leaveRequests,
              LeaveAttendanceService leaveAttendance, HolidayRepository holidayRepository, ApiTokenSessions apiSessions) {
        this.jdbc = jdbc;
        this.passwords = passwords;
        this.companyAuditRepository = companyAuditRepository;
        this.accountRepository = accountRepository;
        this.leaveRequests = leaveRequests;
        this.leaveAttendance = leaveAttendance;
        this.holidayRepository = holidayRepository;
        this.apiSessions = apiSessions;
    }

    @org.springframework.context.annotation.Bean
    ApplicationRunner initializeOwner(@Value("${app.owner.email}") String email,
                                      @Value("${app.owner.password}") String password,
                                      TransactionTemplate transactionTemplate) {
        return (ApplicationArguments args) -> transactionTemplate.executeWithoutResult(status -> {
            List<OwnerAccount> owners = jdbc.sql("SELECT c.id AS company_id, a.email FROM companies c JOIN accounts a ON a.company_id = c.id AND a.role = 'COMPANY_ADMIN' WHERE c.owner_email_domain IS NULL")
                    .query(OwnerAccount.class).list();
            for (OwnerAccount owner : owners) {
                String ownerEmail = normalizedEmail(owner.email());
                jdbc.sql("UPDATE companies SET owner_email_domain = :domain WHERE id = :company AND owner_email_domain IS NULL")
                        .param("domain", ownerEmail.substring(ownerEmail.lastIndexOf('@') + 1)).param("company", owner.companyId()).update();
            }
            if (email.isBlank() && password.isEmpty()) {
                return;
            }
            if (email.isBlank() || password.isEmpty()) {
                throw new IllegalStateException("Set both WORKHARBOR_OWNER_EMAIL and WORKHARBOR_OWNER_PASSWORD.");
            }
            if (jdbc.sql("SELECT COUNT(*) FROM accounts WHERE id = :id").param("id", OWNER_ID)
                    .query(Long.class).single() == 0) {
                createAccount(OWNER_ID, null, null, "Platform owner", email, password, Role.OWNER);
            }
        });
    }

    List<Company> companies() {
        return jdbc.sql("""
                SELECT c.id, c.name, c.created_on, COUNT(a.id) AS people_count
                FROM companies c LEFT JOIN accounts a ON a.company_id = c.id
                GROUP BY c.id, c.name, c.created_on ORDER BY c.created_on DESC, c.name, c.id
                """).query(Company.class).list();
    }

    @Transactional
    public String register(String company, String name, String email, String password, String passwordConfirmation) {
        if (!password.equals(passwordConfirmation)) {
            throw badRequest("The password and confirmation do not match.");
        }
        String normalizedEmail = normalizedEmail(email);
        if (accountRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An account already uses this email address. Sign in or choose another email.");
        }
        String domain = normalizedEmail.substring(normalizedEmail.lastIndexOf('@') + 1);
        RegistrationCheck matches = checkRegistration(company, normalizedEmail);
        if (matches.duplicateName()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A workspace with this company name may already exist. Ask its Company Owner to invite you, or sign in.");
        }
        String companyId = id();
        jdbc.sql("""
                INSERT INTO companies (id, name, created_on, setup_completed, terms_accepted_at,
                    privacy_accepted_at, terms_version, privacy_version)
                VALUES (:id, :name, CURRENT_DATE, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'draft-1', 'draft-1')
                """).param("id", companyId).param("name", company.strip()).update();
        jdbc.sql("UPDATE companies SET owner_email_domain = :domain WHERE id = :id")
                .param("domain", domain).param("id", companyId).update();
        String adminId = id();
        createAccount(adminId, companyId, null, name, normalizedEmail, password, Role.COMPANY_ADMIN);
        audit(companyId, adminId, AuditAction.COMPANY_REGISTERED, companyId, company.strip());
        return adminId;
    }

    RegistrationCheck checkRegistration(String company, String email) {
        String name = company == null ? "" : company.strip();
        String domain = email == null || !email.contains("@") ? "" : normalizedEmail(email).substring(normalizedEmail(email).lastIndexOf('@') + 1);
        boolean duplicateName = !name.isBlank() && jdbc.sql("SELECT COUNT(*) FROM companies WHERE LOWER(TRIM(name)) = LOWER(:name)")
                .param("name", name).query(Long.class).single() > 0;
        boolean matchingDomain = !domain.isBlank() && !java.util.Set.of("gmail.com", "googlemail.com", "yahoo.com", "outlook.com", "hotmail.com", "live.com", "icloud.com", "proton.me", "protonmail.com").contains(domain)
                && jdbc.sql("SELECT COUNT(*) FROM companies WHERE owner_email_domain = :domain")
                    .param("domain", domain).query(Long.class).single() > 0;
        return new RegistrationCheck(duplicateName, matchingDomain);
    }

    @Transactional
    Person person(String email) {
        Person person = sessionPerson(email);
        if (person.employmentStatus() == EmploymentStatus.OFFBOARDED) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return person;
    }

    @Transactional
    Person sessionPerson(String email) {
        jdbc.sql("UPDATE accounts SET employment_status = 'ACTIVE', leave_until = NULL WHERE email = :email AND employment_status = 'ON_LEAVE' AND leave_until < CURRENT_DATE")
                .param("email", email).update();
        jdbc.sql("UPDATE employee_absences SET actual_end_on = planned_end_on WHERE employee_id = (SELECT id FROM accounts WHERE email = :email) AND actual_end_on IS NULL AND planned_end_on < CURRENT_DATE")
                .param("email", email).update();
        return jdbc.sql(PERSON_QUERY + "WHERE a.email = :email")
                .param("email", email).query(Person.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    @Transactional
    List<Person> people(Person admin) {
        jdbc.sql("UPDATE accounts SET employment_status = 'ACTIVE', leave_until = NULL WHERE company_id = :company AND employment_status = 'ON_LEAVE' AND leave_until < CURRENT_DATE")
                .param("company", admin.companyId()).update();
        jdbc.sql("UPDATE employee_absences SET actual_end_on = planned_end_on WHERE company_id = :company AND actual_end_on IS NULL AND planned_end_on < CURRENT_DATE")
                .param("company", admin.companyId()).update();
        String scope = admin.role() == Role.MANAGER ? "AND a.manager_id = :manager" : "";
        var query = jdbc.sql(PERSON_QUERY + "WHERE a.company_id = :company " + scope + " ORDER BY a.name, a.id")
                .param("company", admin.companyId());
        if (admin.role() == Role.MANAGER) query = query.param("manager", admin.id());
        return query.query(Person.class).list();
    }

    Person personById(Person actor, String personId) {
        if (actor.role() != Role.COMPANY_ADMIN) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return jdbc.sql(PERSON_QUERY + "WHERE a.id = :id AND a.company_id = :company")
                .param("id", personId).param("company", actor.companyId()).query(Person.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team member not found."));
    }

    @Transactional
    public ImportedAccount addPerson(Person admin, String name, String email, Role role, String managerId,
                          LocalDate startDate, String jobTitle, String department,
                          String departmentId, String teamId, String locationId) {
        if (admin.role() != Role.COMPANY_ADMIN && !(admin.role() == Role.MANAGER && role == Role.EMPLOYEE)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Managers can add employees to their own team only.");
        }
        if (role == Role.EMPLOYEE && (startDate == null || jobTitle == null || jobTitle.isBlank()
                || department == null || department.isBlank())) {
            throw badRequest("Employees need a start date, job title, and department.");
        }
        if (role == Role.EMPLOYEE) {
            // Onboarding forms submit an empty string for unselected organization assignments.
            departmentId = optionalOrganizationId(departmentId);
            teamId = optionalOrganizationId(teamId);
            locationId = optionalOrganizationId(locationId);
            validateOrganizationAssignment(admin.companyId(), departmentId, teamId, locationId);
        }
        String reviewer = switch (role) {
            case MANAGER -> admin.id();
            case EMPLOYEE -> admin.role() == Role.MANAGER ? admin.id()
                    : managerId == null || managerId.isBlank() || admin.id().equals(managerId)
                            ? admin.id() : companyManager(admin.companyId(), managerId);
            default -> throw badRequest("Choose Employee or Manager.");
        };
        String accountId = id();
        createAccount(accountId, admin.companyId(), reviewer, name, email, randomPassword(), role);
        if (role == Role.EMPLOYEE) {
            jdbc.sql("""
                    UPDATE accounts SET employment_status = 'ONBOARDING', start_date = :startDate,
                        job_title = :jobTitle, department = :department
                    WHERE id = :id AND company_id = :company
                    """).param("startDate", startDate).param("jobTitle", jobTitle.strip())
                    .param("department", department.strip()).param("id", accountId)
                    .param("company", admin.companyId()).update();
            if (departmentId != null || teamId != null || locationId != null) {
                jdbc.sql("""
                        INSERT INTO employee_profiles (employee_id, company_id, department_id, team_id, location_id)
                        VALUES (:employee, :company, :department, :team, :location)
                        """).param("employee", accountId).param("company", admin.companyId())
                        .param("department", departmentId).param("team", teamId).param("location", locationId).update();
            }
            audit(admin.companyId(), admin.id(), AuditAction.EMPLOYEE_ONBOARDING_STARTED, accountId, name.strip());
            employmentHistory(admin.companyId(), accountId, "ONBOARDING", startDate, null,
                    jobTitle.strip() + " · " + department.strip(), "Employee added to onboarding.");
        } else {
            if (startDate != null) {
                jdbc.sql("UPDATE accounts SET start_date = :startDate WHERE id = :id AND company_id = :company")
                        .param("startDate", startDate).param("id", accountId).param("company", admin.companyId()).update();
            }
            audit(admin.companyId(), admin.id(), AuditAction.ACCOUNT_CREATED, accountId, name.strip());
        }
        applyOnboardingTemplates(admin.companyId(), role, departmentId, accountId, reviewer,
                startDate == null ? LocalDate.now() : startDate);
        return new ImportedAccount(accountId, email, role);
    }

    @Transactional
    List<ImportedAccount> importPeople(Person admin, List<BulkPerson> input) {
        if (admin.role() != Role.COMPANY_ADMIN) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (input == null || input.isEmpty() || input.size() > 100) throw badRequest("Import between 1 and 100 people at a time.");
        Set<String> emails = new HashSet<>();
        for (BulkPerson row : input) {
            if (row.role() != Role.MANAGER && row.role() != Role.EMPLOYEE) throw badRequest("CSV roles must be Manager or Employee.");
            String email = normalizedEmail(row.email());
            if (!emails.add(email)) throw badRequest("The CSV contains duplicate email addresses.");
            Long exists = jdbc.sql("SELECT COUNT(*) FROM accounts WHERE email = :email")
                    .param("email", email).query(Long.class).single();
            if (exists > 0) throw badRequest("The email " + email + " is already in use.");
            if (row.role() == Role.EMPLOYEE && (row.startDate() == null || row.jobTitle() == null || row.jobTitle().isBlank()
                    || row.department() == null || row.department().isBlank())) {
                throw badRequest("Each Employee row needs a start date, job title, and department.");
            }
        }
        Set<String> importedManagers = input.stream().filter(row -> row.role() == Role.MANAGER)
                .map(row -> normalizedEmail(row.email())).collect(java.util.stream.Collectors.toSet());
        for (BulkPerson row : input) {
            if (row.role() != Role.EMPLOYEE || row.managerEmail() == null || row.managerEmail().isBlank()) continue;
            String managerEmail = normalizedEmail(row.managerEmail());
            if (importedManagers.contains(managerEmail)) continue;
            Long validManager = jdbc.sql("SELECT COUNT(*) FROM accounts WHERE company_id = :company AND email = :email AND role = 'MANAGER' AND employment_status = 'ACTIVE'")
                    .param("company", admin.companyId()).param("email", managerEmail).query(Long.class).single();
            if (validManager == 0) throw badRequest("The reporting manager " + managerEmail + " is not an active Manager in this company or in this import.");
        }

        Map<String, String> managerIds = new HashMap<>();
        for (BulkPerson row : input) {
            if (row.role() != Role.MANAGER) continue;
            String email = normalizedEmail(row.email());
            addPerson(admin, row.name(), email, Role.MANAGER, null, row.startDate(), null, null, null, null, null);
            managerIds.put(email, jdbc.sql("SELECT id FROM accounts WHERE company_id = :company AND email = :email")
                    .param("company", admin.companyId()).param("email", email).query(String.class).single());
        }
        List<ImportedAccount> created = new java.util.ArrayList<>();
        for (BulkPerson row : input) {
            String email = normalizedEmail(row.email());
            if (row.role() == Role.EMPLOYEE) {
                String managerEmail = row.managerEmail() == null || row.managerEmail().isBlank()
                        ? null : normalizedEmail(row.managerEmail());
                String managerId = managerEmail == null ? admin.id() : managerIds.get(managerEmail);
                if (managerId == null && managerEmail != null) {
                    managerId = jdbc.sql("SELECT id FROM accounts WHERE company_id = :company AND email = :email AND role = 'MANAGER' AND employment_status = 'ACTIVE'")
                            .param("company", admin.companyId()).param("email", managerEmail).query(String.class).optional().orElse(null);
                }
                if (managerId == null) throw badRequest("Could not resolve a reporting Manager for " + email + ".");
                addPerson(admin, row.name(), email, Role.EMPLOYEE, managerId, row.startDate(),
                        row.jobTitle(), row.department(), null, null, null);
            }
            String accountId = jdbc.sql("SELECT id FROM accounts WHERE company_id = :company AND email = :email")
                    .param("company", admin.companyId()).param("email", email).query(String.class).single();
            created.add(new ImportedAccount(accountId, email, row.role()));
        }
        return created;
    }

    private String randomPassword() {
        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(random);
    }

    private String normalizedEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private void applyOnboardingTemplates(String companyId, Role role, String departmentId,
            String employeeId, String managerId, LocalDate startDate) {
        List<TemplateTask> tasks = jdbc.sql("""
                SELECT i.item_type, i.title, i.description, i.due_after_days, i.assignee_role
                FROM onboarding_templates t JOIN onboarding_template_items i
                  ON i.company_id = t.company_id AND i.template_id = t.id
                WHERE t.company_id = :company AND t.target_role = :role
                  AND (t.department_id IS NULL OR t.department_id = :department)
                ORDER BY t.created_at, i.created_at, i.id
                """).param("company", companyId).param("role", role.name()).param("department", departmentId)
                .query(TemplateTask.class).list();
        if (tasks.isEmpty()) return;
        String ownerId = jdbc.sql("SELECT id FROM accounts WHERE company_id = :company AND role = 'COMPANY_ADMIN'")
                .param("company", companyId).query(String.class).single();
        for (TemplateTask task : tasks) {
            String assignedTo = switch (task.assigneeRole()) {
                case "OWNER" -> ownerId;
                case "MANAGER" -> managerId;
                default -> employeeId;
            };
            jdbc.sql("INSERT INTO onboarding_tasks (id, company_id, employee_id, title, description, task_type, assigned_to, due_date) VALUES (:id, :company, :employee, :title, :description, :type, :assignee, :due)")
                    .param("id", id()).param("company", companyId).param("employee", employeeId)
                    .param("title", task.title()).param("description", task.description()).param("type", task.itemType())
                    .param("assignee", assignedTo).param("due", startDate.plusDays(task.dueAfterDays())).update();
        }
    }

    private record TemplateTask(String itemType, String title, String description, int dueAfterDays, String assigneeRole) {}

    private static String optionalOrganizationId(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private void validateOrganizationAssignment(String companyId, String departmentId, String teamId, String locationId) {
        validateOrgLink(companyId, departmentId, "org_departments", "Department");
        validateOrgLink(companyId, teamId, "org_teams", "Team");
        validateOrgLink(companyId, locationId, "org_locations", "Location");
        if (teamId != null && !teamId.isBlank() && departmentId != null && !departmentId.isBlank()) {
            String teamDepartment = jdbc.sql("SELECT department_id FROM org_teams WHERE company_id = :company AND id = :team")
                    .param("company", companyId).param("team", teamId).query(String.class).single();
            if (teamDepartment != null && !teamDepartment.equals(departmentId)) {
                throw badRequest("Choose a team within the selected department.");
            }
        }
    }

    private void validateOrgLink(String companyId, String id, String table, String label) {
        if (id == null || id.isBlank()) return;
        Long count = jdbc.sql("SELECT COUNT(*) FROM " + table + " WHERE id = :id AND company_id = :company")
                .param("id", id).param("company", companyId).query(Long.class).single();
        if (count == 0) throw badRequest("Choose a " + label.toLowerCase(Locale.ROOT) + " from your company.");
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
            employmentHistory(admin.companyId(), accountId, "MANAGER_CHANGE", LocalDate.now(), employee.managerName(),
                    jdbc.sql("SELECT name FROM accounts WHERE id = :id AND company_id = :company")
                            .param("id", manager).param("company", admin.companyId()).query(String.class).single(),
                    "Reporting manager changed.");
        }
    }

    @Transactional
    public boolean changeAccountRole(Person admin, String accountId, Role newRole, String replacementManagerId,
                                     LocalDate startDate, String jobTitle, String department) {
        if (admin.role() != Role.COMPANY_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can change account roles.");
        }
        if (newRole != Role.MANAGER && newRole != Role.EMPLOYEE) {
            throw badRequest("Choose the Manager or Employee role.");
        }
        String currentRole = jdbc.sql("SELECT role FROM accounts WHERE id = :id AND company_id = :company FOR UPDATE")
                .param("id", accountId).param("company", admin.companyId()).query(String.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team member not found."));
        Role oldRole = Role.valueOf(currentRole);
        if (oldRole != Role.MANAGER && oldRole != Role.EMPLOYEE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "The Company Owner and Platform Owner roles cannot be reassigned here.");
        }
        if (oldRole == newRole) return false;
        Person target = jdbc.sql(PERSON_QUERY + "WHERE a.id = :id AND a.company_id = :company")
                .param("id", accountId).param("company", admin.companyId()).query(Person.class).single();
        if (target.employmentStatus() == EmploymentStatus.OFFBOARDED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Restore this account before changing its role.");
        }
        if (oldRole == Role.MANAGER && newRole == Role.EMPLOYEE
                && (startDate == null || jobTitle == null || jobTitle.isBlank() || department == null || department.isBlank())) {
            throw badRequest("Enter the employee's start date, job title, and department when changing a Manager to an Employee.");
        }

        String managerId = admin.id();
        if (newRole == Role.EMPLOYEE) {
            managerId = resolveApprover(admin.companyId(), accountId, replacementManagerId, admin.id());
        }
        jdbc.sql("""
                UPDATE accounts SET role = :role, manager_id = :manager,
                    start_date = CASE WHEN :demotion THEN :startDate ELSE start_date END,
                    job_title = CASE WHEN :demotion THEN :jobTitle ELSE job_title END,
                    department = CASE WHEN :demotion THEN :department ELSE department END
                WHERE id = :id AND company_id = :company
                """)
                .param("role", newRole.name()).param("manager", managerId)
                .param("demotion", oldRole == Role.MANAGER && newRole == Role.EMPLOYEE)
                .param("startDate", startDate).param("jobTitle", jobTitle == null ? null : jobTitle.strip())
                .param("department", department == null ? null : department.strip()).param("id", accountId)
                .param("company", admin.companyId()).update();

        if (oldRole == Role.MANAGER) {
            // Keep current employees attached and preserve any approvals already waiting on this Manager.
            jdbc.sql("UPDATE accounts SET manager_id = :manager WHERE company_id = :company AND manager_id = :old AND role = 'EMPLOYEE' AND employment_status <> 'OFFBOARDED'")
                    .param("manager", managerId).param("company", admin.companyId()).param("old", accountId).update();
            List<LeaveRequestEntity> pendingReviews = leaveRequests.findAllByCompanyIdAndReviewerIdAndStatus(
                    admin.companyId(), accountId, "PENDING");
            String replacementReviewer = managerId;
            pendingReviews.forEach(request -> request.setReviewerId(replacementReviewer));
            leaveRequests.saveAll(pendingReviews);
        }
        apiSessions.revokeAccount(accountId);
        audit(admin.companyId(), admin.id(), AuditAction.ACCOUNT_ROLE_CHANGED, accountId, target.name());
        String newValue = newRole.name();
        if (oldRole == Role.MANAGER && newRole == Role.EMPLOYEE) {
            newValue += " · " + jobTitle.strip() + " · " + department.strip();
        }
        employmentHistory(admin.companyId(), accountId, "ROLE_CHANGE", LocalDate.now(), oldRole.name(), newValue,
                "Account access role changed by the Company Owner.");
        return true;
    }

    private String resolveApprover(String companyId, String subjectId, String approverId, String companyOwnerId) {
        if (approverId == null || approverId.isBlank() || companyOwnerId.equals(approverId)) return companyOwnerId;
        if (subjectId.equals(approverId)) throw badRequest("A team member cannot report to themself.");
        return companyManager(companyId, approverId);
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
        String oldPosition = employee.jobTitle() == null ? "" : employee.jobTitle();
        String newPosition = cleanJobTitle == null ? "" : cleanJobTitle;
        String oldDepartment = employee.department() == null ? "" : employee.department();
        String newDepartment = cleanDepartment == null ? "" : cleanDepartment;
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
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account already uses that email address.");
        }
        audit(admin.companyId(), admin.id(), AuditAction.EMPLOYEE_UPDATED, accountId, cleanName);
        if (!oldPosition.equals(newPosition)) employmentHistory(admin.companyId(), accountId, "ROLE_CHANGE", LocalDate.now(), oldPosition, newPosition, "Job title updated.");
        if (!oldDepartment.equals(newDepartment)) employmentHistory(admin.companyId(), accountId, "TRANSFER", LocalDate.now(), oldDepartment, newDepartment, "Department updated.");
    }

    @Transactional
    public void changeEmployeeLifecycle(Person admin, String accountId, EmploymentStatus status,
                                       LocalDate effectiveDate, String reason, LocalDate returnDate) {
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
            Long offerAccepted = jdbc.sql("SELECT COUNT(*) FROM employee_history WHERE company_id = :company AND employee_id = :employee AND event_type = 'OFFER_ACCEPTED'")
                    .param("company", admin.companyId()).param("employee", accountId).query(Long.class).single();
            if (offerAccepted == 0) throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Record the employee’s offer acceptance before activating them.");
            if (effectiveDate.isAfter(LocalDate.now())) {
                throw badRequest("An employee cannot be activated before their start date.");
            }
            if (employee.startDate() != null && effectiveDate.isBefore(employee.startDate())) {
                throw badRequest("The activation date cannot be before the planned start date.");
            }
            jdbc.sql("UPDATE accounts SET employment_status = 'ACTIVE', start_date = :date WHERE id = :id AND company_id = :company")
                    .param("date", effectiveDate).param("id", accountId).param("company", admin.companyId()).update();
            audit(admin.companyId(), admin.id(), AuditAction.EMPLOYEE_ACTIVATED, accountId, employee.name());
            employmentHistory(admin.companyId(), accountId, "ACTIVATED", effectiveDate, "ONBOARDING", "ACTIVE", "Onboarding completed.");
            return;
        }
        if (status == EmploymentStatus.ON_LEAVE && employee.employmentStatus() == EmploymentStatus.ACTIVE) {
            String cleanReason = reason == null ? "" : reason.strip();
            if (cleanReason.isBlank() || returnDate == null || !returnDate.isAfter(effectiveDate)
                    || effectiveDate.isAfter(LocalDate.now()) || returnDate.isBefore(LocalDate.now())) {
                throw badRequest("Provide a reason and a planned return date after the leave start date.");
            }
            if (employee.startDate() != null && effectiveDate.isBefore(employee.startDate())) {
                throw badRequest("Leave of absence cannot begin before the employee’s start date.");
            }
            jdbc.sql("UPDATE accounts SET employment_status = 'ON_LEAVE', leave_until = :until WHERE id = :id AND company_id = :company")
                    .param("until", returnDate).param("id", accountId).param("company", admin.companyId()).update();
            jdbc.sql("INSERT INTO employee_absences (id, company_id, employee_id, start_on, planned_end_on, reason) VALUES (:id, :company, :employee, :start, :end, :reason)")
                    .param("id", id()).param("company", admin.companyId()).param("employee", accountId)
                    .param("start", effectiveDate).param("end", returnDate).param("reason", cleanReason).update();
            audit(admin.companyId(), admin.id(), AuditAction.EMPLOYEE_UPDATED, accountId, employee.name());
            employmentHistory(admin.companyId(), accountId, "LEAVE_OF_ABSENCE", effectiveDate, "ACTIVE", returnDate.toString(), cleanReason);
            return;
        }
        if (status == EmploymentStatus.ACTIVE && employee.employmentStatus() == EmploymentStatus.ON_LEAVE) {
            if (effectiveDate.isAfter(LocalDate.now())) {
                throw badRequest("Return from leave takes effect on or before today.");
            }
            LocalDate latestAbsenceStart = jdbc.sql("SELECT MAX(start_on) FROM employee_absences WHERE company_id = :company AND employee_id = :employee AND actual_end_on IS NULL")
                    .param("company", admin.companyId()).param("employee", accountId).query(LocalDate.class).optional().orElse(null);
            if (latestAbsenceStart != null && effectiveDate.isBefore(latestAbsenceStart)) {
                throw badRequest("The return date cannot be before the leave start date.");
            }
            jdbc.sql("UPDATE accounts SET employment_status = 'ACTIVE', leave_until = NULL WHERE id = :id AND company_id = :company")
                    .param("id", accountId).param("company", admin.companyId()).update();
            jdbc.sql("UPDATE employee_absences SET actual_end_on = :date WHERE company_id = :company AND employee_id = :employee AND actual_end_on IS NULL")
                    .param("date", effectiveDate).param("company", admin.companyId()).param("employee", accountId).update();
            employmentHistory(admin.companyId(), accountId, "RETURN_FROM_LEAVE", effectiveDate, "ON_LEAVE", "ACTIVE", "Returned from leave of absence.");
            return;
        }
        if (status == EmploymentStatus.OFFBOARDED && (employee.employmentStatus() == EmploymentStatus.ACTIVE
                || employee.employmentStatus() == EmploymentStatus.ON_LEAVE)) {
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
            LocalDate latestAbsenceStart = jdbc.sql("SELECT MAX(start_on) FROM employee_absences WHERE company_id = :company AND employee_id = :employee AND actual_end_on IS NULL")
                    .param("company", admin.companyId()).param("employee", accountId).query(LocalDate.class).optional().orElse(null);
            if (latestAbsenceStart != null && effectiveDate.isBefore(latestAbsenceStart)) {
                throw badRequest("The offboarding date cannot be before the leave start date.");
            }
            jdbc.sql("""
                    UPDATE accounts SET employment_status = 'OFFBOARDED', end_date = :date, offboarding_reason = :reason
                    WHERE id = :id AND company_id = :company
                    """).param("date", effectiveDate).param("reason", cleanReason)
                    .param("id", accountId).param("company", admin.companyId()).update();
            if (employee.employmentStatus() == EmploymentStatus.ON_LEAVE) {
                jdbc.sql("UPDATE employee_absences SET actual_end_on = :date WHERE company_id = :company AND employee_id = :employee AND actual_end_on IS NULL")
                        .param("date", effectiveDate).param("company", admin.companyId()).param("employee", accountId).update();
            }
            apiSessions.revokeAccount(accountId);
            audit(admin.companyId(), admin.id(), AuditAction.EMPLOYEE_OFFBOARDED, accountId, employee.name());
            employmentHistory(admin.companyId(), accountId, "OFFBOARDED", effectiveDate, "ACTIVE", "OFFBOARDED", cleanReason);
            return;
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT, "This employee lifecycle transition is not allowed.");
    }

    @Transactional
    public void rehireEmployee(Person admin, String accountId, String managerId, LocalDate startDate,
                               String jobTitle, String department) {
        jdbc.sql("SELECT id FROM accounts WHERE id = :id AND company_id = :company AND role = 'EMPLOYEE' FOR UPDATE")
                .param("id", accountId).param("company", admin.companyId()).query(String.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
        Person employee = jdbc.sql(PERSON_QUERY + """
                WHERE a.id = :id AND a.company_id = :company AND a.role = 'EMPLOYEE'
                """).param("id", accountId).param("company", admin.companyId()).query(Person.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found."));
        if (employee.employmentStatus() != EmploymentStatus.OFFBOARDED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only offboarded employees can be rehired.");
        }
        String manager = companyManager(admin.companyId(), managerId);
        jdbc.sql("""
                UPDATE accounts SET employment_status = 'ONBOARDING', start_date = :start, end_date = NULL,
                    offboarding_reason = NULL, job_title = :title, department = :department, manager_id = :manager
                WHERE id = :id AND company_id = :company AND role = 'EMPLOYEE'
                """).param("start", startDate).param("title", jobTitle.strip()).param("department", department.strip())
                .param("manager", manager).param("id", accountId).param("company", admin.companyId()).update();
        jdbc.sql("""
                UPDATE employee_profiles SET department_id = (
                    SELECT id FROM org_departments WHERE company_id = :company AND LOWER(name) = LOWER(:department)
                ), team_id = NULL, location_id = NULL, probation_end_date = NULL
                WHERE employee_id = :id AND company_id = :company
                """).param("company", admin.companyId()).param("department", department.strip())
                .param("id", accountId).update();
        audit(admin.companyId(), admin.id(), AuditAction.EMPLOYEE_REHIRED, accountId, employee.name());
        employmentHistory(admin.companyId(), accountId, "REHIRE", startDate, employee.endDate() == null ? null : employee.endDate().toString(),
                startDate.toString(), "Employee rehired and returned to onboarding.");
    }

    private void employmentHistory(String companyId, String employeeId, String type, LocalDate date,
                                  String previous, String next, String notes) {
        jdbc.sql("""
                INSERT INTO employee_history (id, company_id, employee_id, event_type, effective_on, previous_value, new_value, notes)
                VALUES (:id, :company, :employee, :type, :date, :previous, :next, :notes)
                """).param("id", id()).param("company", companyId).param("employee", employeeId)
                .param("type", type).param("date", date).param("previous", previous).param("next", next)
                .param("notes", notes).update();
    }

    private String companyManager(String company, String managerId) {
        return jdbc.sql("""
                SELECT id FROM accounts WHERE company_id = :company AND id = :id AND role = 'MANAGER' AND employment_status = 'ACTIVE'
                """).param("company", company).param("id", managerId)
                .query(String.class).optional().orElseThrow(() -> badRequest("Choose a manager from your company."));
    }

    List<Holiday> holidays(Person person) {
        return holidayRepository.findAllByCompanyIdOrderByHolidayOnAscIdAsc(person.companyId()).stream()
                .map(day -> new Holiday(day.getId(), day.getName(), day.getHolidayOn())).toList();
    }

    @Transactional
    public void addHoliday(Person admin, String name, LocalDate date) {
        String holidayId = id();
        try {
            HolidayEntity holiday = new HolidayEntity();
            holiday.setId(holidayId); holiday.setCompanyId(admin.companyId()); holiday.setName(name.strip()); holiday.setHolidayOn(date);
            holidayRepository.save(holiday);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A holiday already exists on this date.");
        }
        audit(admin.companyId(), admin.id(), AuditAction.HOLIDAY_ADDED, holidayId, name.strip());
    }

    @Transactional
    public void editHoliday(Person admin, String id, String name, LocalDate date) {
        HolidayEntity current = holidayForUpdate(admin.companyId(), id);
        String title = name.strip();
        if (current.getName().equals(title) && current.getHolidayOn().equals(date)) {
            return;
        }
        try {
            current.setName(title); current.setHolidayOn(date); holidayRepository.save(current);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A holiday already exists on this date.");
        }
        audit(admin.companyId(), admin.id(), AuditAction.HOLIDAY_UPDATED, id, title);
    }

    @Transactional
    public void deleteHoliday(Person admin, String id) {
        HolidayEntity current = holidayForUpdate(admin.companyId(), id);
        holidayRepository.delete(current);
        audit(admin.companyId(), admin.id(), AuditAction.HOLIDAY_REMOVED, id, current.getName());
    }

    private HolidayEntity holidayForUpdate(String companyId, String id) {
        return holidayRepository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Holiday not found."));
    }

    List<AuditEvent> auditEvents(Person admin) {
        Map<String, String> names = accountRepository.findAllByCompanyId(admin.companyId()).stream()
                .collect(java.util.stream.Collectors.toMap(AccountEntity::getId, AccountEntity::getName));
        return companyAuditRepository.findTop100ByCompanyIdOrderByCreatedAtDescIdDesc(admin.companyId()).stream()
                .map(event -> new AuditEvent(event.getId(), names.getOrDefault(event.getActorId(), "Unknown user"),
                        AuditAction.valueOf(event.getAction()), event.getTargetId(), event.getTargetLabel(), event.getDetails(), event.getCreatedAt()))
                .toList();
    }

    void audit(String companyId, String actorId, AuditAction action, String targetId, String targetLabel) {
        CompanyAuditEventEntity event = new CompanyAuditEventEntity();
        event.setId(id()); event.setCompanyId(companyId); event.setActorId(actorId); event.setAction(action.name());
        event.setTargetId(targetId); event.setTargetLabel(targetLabel); event.setCreatedAt(OffsetDateTime.now());
        companyAuditRepository.save(event);
    }

    List<Leave> leave(Person person) {
        return leaveDtos(person, leaveRequests.findAllByCompanyIdAndEmployeeIdOrderByCreatedAtDescIdAsc(
                person.companyId(), person.id()));
    }

    List<Leave> reviews(Person person) {
        List<LeaveRequestEntity> requests = new java.util.ArrayList<>(leaveRequests.findAllByCompanyIdAndReviewerIdOrderByCreatedAtDescIdAsc(
                person.companyId(), person.id()));
        requests.sort(java.util.Comparator.comparing((LeaveRequestEntity request) -> !"PENDING".equals(request.getStatus()))
                .thenComparing(LeaveRequestEntity::getCreatedAt, java.util.Comparator.reverseOrder())
                .thenComparing(LeaveRequestEntity::getId));
        return leaveDtos(person, requests);
    }

    private List<Leave> leaveDtos(Person person, List<LeaveRequestEntity> requests) {
        Map<String, AccountEntity> people = accountRepository.findAllByCompanyId(person.companyId()).stream()
                .collect(java.util.stream.Collectors.toMap(AccountEntity::getId, account -> account));
        return requests.stream().map(request -> new Leave(request.getId(),
                people.containsKey(request.getEmployeeId()) ? people.get(request.getEmployeeId()).getName() : "Unknown employee",
                people.containsKey(request.getReviewerId()) ? people.get(request.getReviewerId()).getName() : null,
                request.getLeaveTypeCode() == null ? request.getLeaveType() : request.getLeaveTypeCode(),
                request.getLeaveTypeName() == null ? legacyLeaveName(request.getLeaveType()) : request.getLeaveTypeName(),
                request.getLeaveTypePaid() == null || request.getLeaveTypePaid(), request.getStartOn(), request.getEndOn(),
                request.getCancelledAt() == null ? request.getStatus() : "CANCELLED",
                request.getCancelledAt() == null ? request.getReviewNote() : "Cancelled by requester.",
                Boolean.TRUE.equals(request.getInsufficientBalance()))).toList();
    }

    private static String legacyLeaveName(String type) {
        return switch (type) {
            case "ANNUAL" -> "Annual leave";
            case "SICK" -> "Sick leave";
            case "PERSONAL" -> "Personal leave";
            default -> "Other leave";
        };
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
        } catch (DataIntegrityViolationException ex) {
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
    public void requestLeave(Person person, String typeId, LocalDate start, LocalDate end, boolean insufficientBalance) {
        if ((person.role() == Role.EMPLOYEE || person.role() == Role.MANAGER)
                && person.employmentStatus() != EmploymentStatus.ACTIVE) {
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
        // Serialize new requests for this employee so overlapping submissions cannot both pass.
        AccountEntity employee = accountRepository.lockByIdAndCompanyId(person.id(), person.companyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee account not found."));
        List<LeaveRequestEntity> overlapping = leaveRequests
                .findAllByCompanyIdAndEmployeeIdAndStatusInAndStartOnLessThanEqualAndEndOnGreaterThanEqual(
                        person.companyId(), person.id(), List.of("PENDING", "APPROVED"), end, start);
        if (!overlapping.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A pending or approved request overlaps these dates.");
        }
        LeaveRequestEntity request = new LeaveRequestEntity();
        request.setId(id()); request.setCompanyId(person.companyId()); request.setEmployeeId(person.id());
        request.setReviewerId(employee.getManagerId()); request.setLeaveType(legacyType);
        request.setLeaveTypeCode(type.id()); request.setLeaveTypeName(type.name()); request.setLeaveTypePaid(type.paid());
        request.setStartOn(start); request.setEndOn(end); request.setStatus("PENDING");
        request.setInsufficientBalance(insufficientBalance);
        request.setCreatedAt(OffsetDateTime.now());
        leaveRequests.save(request);
    }

    @Transactional
    void decide(Person person, String id, Decision decision, String note) {
        if (person.role() == Role.MANAGER && person.employmentStatus() != EmploymentStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only active managers can review leave requests.");
        }
        LeaveRequestEntity request = leaveRequests.findByIdAndCompanyIdAndReviewerId(id, person.companyId(), person.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found."));
        if (!"PENDING".equals(request.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This request has already been decided.");
        }
        if (decision == Decision.APPROVED) {
            accountRepository.lockByIdAndCompanyId(request.getEmployeeId(), person.companyId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee account not found."));
            leaveAttendance.applyApprovedLeave(person, request);
        }
        request.setStatus(decision.name()); request.setReviewNote(note == null ? null : note.strip());
        request.setDecidedAt(OffsetDateTime.now()); leaveRequests.save(request);
    }

    @Transactional
    void cancelLeave(Person person, String id) {
        LeaveRequestEntity request = leaveRequests.findByIdAndCompanyIdAndEmployeeId(id, person.companyId(), person.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Leave request not found."));
        if (request.getCancelledAt() != null || "REJECTED".equals(request.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This leave request can no longer be cancelled.");
        }
        if ("APPROVED".equals(request.getStatus())) leaveAttendance.cancelApprovedLeave(person, request);
        request.setStatus("CANCELLED"); request.setReviewNote("Cancelled by requester.");
        request.setDecidedAt(OffsetDateTime.now()); request.setCancelledAt(OffsetDateTime.now());
        leaveRequests.save(request);
    }

    @Transactional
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
        } catch (DataIntegrityViolationException ex) {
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
