package com.workharbor.hr;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import com.workharbor.hr.entity.AccountEntity;
import com.workharbor.hr.entity.CompanyAuditEventEntity;
import com.workharbor.hr.entity.CompanyLeaveSettingsEntity;
import com.workharbor.hr.repository.CompanyAuditEventRepository;
import com.workharbor.hr.repository.CompanyLeaveSettingsRepository;
import com.workharbor.hr.repository.AccountRepository;
import com.workharbor.hr.repository.LeaveRequestRepository;

@Service
class EmployeeService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");
    enum EmploymentType { FULL_TIME, PART_TIME, CONTRACTOR, INTERN, TEMPORARY }
    enum DocumentCategory { OFFER_LETTER, OFFER_ACCEPTANCE, CONTRACT, TAX_FORM, POLICY_ACK, PAYSLIP, OTHER }
    enum DevelopmentType { TRAINING, CERTIFICATION, SKILL }

    record EmployeeProfile(String employeeId, String name, String workEmail, String jobTitle, String managerId,
                           String phone, String personalEmail, String address, String emergencyContactName,
                           String emergencyContactPhone, EmploymentType employmentType, String department,
                           String departmentId, String team, String teamId, String location, String locationId,
                           LocalDate probationEndDate, BigDecimal salaryAmount, String salaryCurrency,
                           String payFrequency) {}
    record ProfileUpdate(String phone, String personalEmail, String address, String emergencyContactName,
                         String emergencyContactPhone) {}
    record AdminProfileUpdate(String phone, String personalEmail, String address, String emergencyContactName,
                              String emergencyContactPhone, EmploymentType employmentType, String departmentId,
                              String teamId, String locationId, LocalDate probationEndDate) {}
    record OrgItem(String id, String name, String detail, String managerId) {}
    record OnboardingTask(String id, String employeeId, String title, String description, String taskType,
                          String assignedToId, String assignedToName, LocalDate dueDate, OffsetDateTime completedAt) {}
    record OnboardingTemplateItem(String id, String itemType, String title, String description,
                                  int dueAfterDays, String assigneeRole) {}
    record OnboardingTemplate(String id, String name, String targetRole, String departmentId,
                              List<OnboardingTemplateItem> items) {}
    record OnboardingTemplateRow(String id, String name, String targetRole, String departmentId) {}
    record EmployeeDocument(String id, String employeeId, String fileName, DocumentCategory category,
                            String contentType, LocalDate retentionUntil, OffsetDateTime uploadedAt) {}
    record DocumentProjection(String id, String employeeId, String fileName, DocumentCategory category,
                              String contentType, LocalDate retentionUntil, OffsetDateTime uploadedAt,
                              String contentBase64) {}
    record StoredDocument(EmployeeDocument metadata, String contentBase64) {}
    record LeavePolicy(String id, String leaveTypeId, String name, boolean paid, BigDecimal annualAllowance,
                       BigDecimal monthlyAccrual, BigDecimal carryoverLimit, LocalDate effectiveOn) {}
    record LeaveBalance(String leaveTypeId, String name, BigDecimal accrued, BigDecimal used,
                        BigDecimal adjustment, BigDecimal available) {}
    record LeaveResolutionSettings(String insufficientBalanceAction) {}
    record LeaveRequestCheck(boolean insufficientBalance) {}
    record Goal(String id, String title, String description, LocalDate dueDate, String status) {}
    record PerformanceReview(String id, String reviewerName, LocalDate periodStart, LocalDate periodEnd,
                             BigDecimal rating, String summary, OffsetDateTime createdAt) {}
    record DevelopmentItem(String id, DevelopmentType itemType, String title, String provider,
                           LocalDate completedOn, LocalDate expiresOn, String notes) {}
    record EmploymentEvent(String id, String eventType, LocalDate effectiveOn, String previousValue,
                           String newValue, String notes, OffsetDateTime createdAt) {}
    record Absence(String id, LocalDate startOn, LocalDate plannedEndOn, LocalDate actualEndOn,
                   String reason, OffsetDateTime createdAt) {}

    private static final int MAX_DOCUMENT_BYTES = 10 * 1024 * 1024;
    private static final String PROFILE_QUERY = """
            SELECT a.id AS employee_id, a.name, a.email AS work_email, a.job_title, a.manager_id,
                   p.phone, p.personal_email, p.address, p.emergency_contact_name, p.emergency_contact_phone,
                   p.employment_type, d.name AS department, p.department_id, t.name AS team, p.team_id,
                   l.name AS location, p.location_id, p.probation_end_date, p.salary_amount,
                   p.salary_currency, p.pay_frequency
            FROM accounts a
            LEFT JOIN employee_profiles p ON p.employee_id = a.id AND p.company_id = a.company_id
            LEFT JOIN org_departments d ON d.id = p.department_id AND d.company_id = a.company_id
            LEFT JOIN org_teams t ON t.id = p.team_id AND t.company_id = a.company_id
            LEFT JOIN org_locations l ON l.id = p.location_id AND l.company_id = a.company_id
            """;

    private final JdbcClientExecutor jdbc;
    private final HrService hr;
    private final CompanyAuditEventRepository companyAuditRepository;
    private final LeaveRequestRepository leaveRequests;
    private final CompanyLeaveSettingsRepository companyLeaveSettings;
    private final AccountRepository accounts;

    EmployeeService(JdbcClientExecutor jdbc, HrService hr, CompanyAuditEventRepository companyAuditRepository,
                    LeaveRequestRepository leaveRequests, CompanyLeaveSettingsRepository companyLeaveSettings,
                    AccountRepository accounts) {
        this.jdbc = jdbc;
        this.hr = hr;
        this.companyAuditRepository = companyAuditRepository;
        this.leaveRequests = leaveRequests;
        this.companyLeaveSettings = companyLeaveSettings;
        this.accounts = accounts;
    }

    EmployeeProfile profile(HrService.Person actor, String employeeId) {
        requireSelfManagerOrAdmin(actor, employeeId);
        return jdbc.sql(PROFILE_QUERY + "WHERE a.id = :id AND a.company_id = :company")
                .param("id", employeeId).param("company", actor.companyId()).query(EmployeeProfile.class).optional()
                .orElseThrow(() -> notFound("Employee not found."));
    }

    @Transactional
    void updateSelfProfile(HrService.Person actor, ProfileUpdate input) {
        ensureEmployee(actor);
        int updated = jdbc.sql("""
                UPDATE employee_profiles SET phone = :phone, personal_email = :email, address = :address,
                    emergency_contact_name = :emergencyName, emergency_contact_phone = :emergencyPhone
                WHERE employee_id = :id AND company_id = :company
                """).param("phone", trimOrNull(input.phone())).param("email", trimOrNull(input.personalEmail()))
                .param("address", trimOrNull(input.address())).param("emergencyName", trimOrNull(input.emergencyContactName()))
                .param("emergencyPhone", trimOrNull(input.emergencyContactPhone()))
                .param("id", actor.id()).param("company", actor.companyId()).update();
        if (updated == 0) {
            jdbc.sql("""
                    INSERT INTO employee_profiles (employee_id, company_id, phone, personal_email, address,
                        emergency_contact_name, emergency_contact_phone)
                    VALUES (:id, :company, :phone, :email, :address, :emergencyName, :emergencyPhone)
                    """).param("id", actor.id()).param("company", actor.companyId())
                    .param("phone", trimOrNull(input.phone())).param("email", trimOrNull(input.personalEmail()))
                    .param("address", trimOrNull(input.address())).param("emergencyName", trimOrNull(input.emergencyContactName()))
                    .param("emergencyPhone", trimOrNull(input.emergencyContactPhone())).update();
        }
    }

    @Transactional
    void updateAdminProfile(HrService.Person actor, String employeeId, AdminProfileUpdate input) {
        requireAdmin(actor);
        EmployeeProfile before = profile(actor, employeeId);
        String departmentId = trimOrNull(input.departmentId());
        String teamId = trimOrNull(input.teamId());
        String locationId = trimOrNull(input.locationId());
        validateOrgLink(actor.companyId(), departmentId, "org_departments", "Department");
        validateOrgLink(actor.companyId(), teamId, "org_teams", "Team");
        validateOrgLink(actor.companyId(), locationId, "org_locations", "Location");
        int updated = jdbc.sql("""
                UPDATE employee_profiles SET phone = :phone, personal_email = :email, address = :address,
                    emergency_contact_name = :emergencyName, emergency_contact_phone = :emergencyPhone,
                    employment_type = :type, department_id = :department, team_id = :team, location_id = :location,
                    probation_end_date = :probation
                WHERE employee_id = :id AND company_id = :company
                """).param("phone", trimOrNull(input.phone())).param("email", trimOrNull(input.personalEmail()))
                .param("address", trimOrNull(input.address())).param("emergencyName", trimOrNull(input.emergencyContactName()))
                .param("emergencyPhone", trimOrNull(input.emergencyContactPhone())).param("type", input.employmentType().name())
                .param("department", departmentId).param("team", teamId).param("location", locationId)
                .param("probation", input.probationEndDate())
                .param("id", employeeId).param("company", actor.companyId()).update();
        if (updated == 0) {
            jdbc.sql("""
                    INSERT INTO employee_profiles (employee_id, company_id, phone, personal_email, address,
                        emergency_contact_name, emergency_contact_phone, employment_type, department_id, team_id,
                        location_id, probation_end_date)
                    VALUES (:id, :company, :phone, :email, :address, :emergencyName, :emergencyPhone, :type,
                        :department, :team, :location, :probation)
                    """).param("id", employeeId).param("company", actor.companyId())
                .param("phone", trimOrNull(input.phone())).param("email", trimOrNull(input.personalEmail()))
                .param("address", trimOrNull(input.address())).param("emergencyName", trimOrNull(input.emergencyContactName()))
                .param("emergencyPhone", trimOrNull(input.emergencyContactPhone())).param("type", input.employmentType().name())
                    .param("department", departmentId).param("team", teamId).param("location", locationId)
                    .param("probation", input.probationEndDate()).update();
        }
        if (!java.util.Objects.equals(before.departmentId(), departmentId)) {
            history(actor.companyId(), employeeId, "TRANSFER", LocalDate.now(), before.department(),
                    organizationName(actor.companyId(), departmentId, "org_departments"), "Department changed");
        }
        jdbc.sql("UPDATE accounts SET department = :department WHERE id = :id AND company_id = :company")
                .param("department", organizationName(actor.companyId(), departmentId, "org_departments"))
                .param("id", employeeId).param("company", actor.companyId()).update();
    }

    Map<String, List<OrgItem>> organization(HrService.Person actor) {
        requireAdmin(actor);
        String company = actor.companyId();
        List<OrgItem> departments = jdbc.sql("SELECT id, name, CAST(NULL AS VARCHAR) AS detail, manager_id FROM org_departments WHERE company_id = :company ORDER BY name")
                .param("company", company).query(OrgItem.class).list();
        List<OrgItem> locations = jdbc.sql("SELECT id, name, address AS detail, CAST(NULL AS VARCHAR) AS manager_id FROM org_locations WHERE company_id = :company ORDER BY name")
                .param("company", company).query(OrgItem.class).list();
        List<OrgItem> teams = jdbc.sql("SELECT id, name, department_id AS detail, CAST(NULL AS VARCHAR) AS manager_id FROM org_teams WHERE company_id = :company ORDER BY name")
                .param("company", company).query(OrgItem.class).list();
        return Map.of("departments", departments, "locations", locations, "teams", teams);
    }

    @Transactional
    void addOrganizationItem(HrService.Person actor, String kind, String name, String detail, String managerId) {
        requireAdmin(actor);
        String id = id();
        String cleanName = name.strip();
        try {
            switch (kind) {
                case "departments" -> {
                    if (managerId != null && !managerId.isBlank()) {
                        long validManager = jdbc.sql("SELECT COUNT(*) FROM accounts WHERE id = :id AND company_id = :company AND role = 'MANAGER' AND employment_status <> 'OFFBOARDED'")
                                .param("id", managerId).param("company", actor.companyId()).query(Long.class).single();
                        if (validManager == 0) throw badRequest("Choose a manager from your company.");
                        jdbc.sql("INSERT INTO org_departments (id, company_id, name, manager_id) VALUES (:id, :company, :name, :manager)")
                                .param("id", id).param("company", actor.companyId()).param("name", cleanName)
                                .param("manager", managerId).update();
                    } else {
                        jdbc.sql("INSERT INTO org_departments (id, company_id, name) VALUES (:id, :company, :name)")
                                .param("id", id).param("company", actor.companyId()).param("name", cleanName).update();
                    }
                }
                case "locations" -> jdbc.sql("INSERT INTO org_locations (id, company_id, name, address, timezone) VALUES (:id, :company, :name, :address, :timezone)")
                        .param("id", id).param("company", actor.companyId()).param("name", cleanName)
                        .param("address", trimOrNull(detail)).param("timezone", null).update();
                case "teams" -> {
                    if (detail != null && !detail.isBlank()) {
                        validateOrgLink(actor.companyId(), detail, "org_departments", "Department");
                        jdbc.sql("INSERT INTO org_teams (id, company_id, name, department_id) VALUES (:id, :company, :name, :department)")
                                .param("id", id).param("company", actor.companyId()).param("name", cleanName)
                                .param("department", detail).update();
                    } else {
                        jdbc.sql("INSERT INTO org_teams (id, company_id, name) VALUES (:id, :company, :name)")
                                .param("id", id).param("company", actor.companyId()).param("name", cleanName).update();
                    }
                }
                default -> throw badRequest("Choose a department, location, or team.");
            }
            auditOrganization(actor, id, kind.substring(0, kind.length() - 1), cleanName, "Created.");
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An item with that name already exists.");
        }
    }

    @Transactional
    void updateOrganizationItem(HrService.Person actor, String kind, String itemId, String name, String detail, String managerId) {
        requireAdmin(actor);
        String normalizedKind = normalizedOrganizationKind(kind);
        OrgItem current = organization(actor).get(normalizedKind).stream()
                .filter(item -> item.id().equals(itemId)).findFirst()
                .orElseThrow(() -> notFound("Organization item not found."));
        String cleanName = name.strip();
        String cleanDetail = trimOrNull(detail);
        String cleanManagerId = trimOrNull(managerId);
        try {
            switch (normalizedKind) {
                case "departments" -> {
                    if (cleanManagerId != null) requireActiveOrganizationManager(actor.companyId(), cleanManagerId);
                    jdbc.sql("UPDATE org_departments SET name = :name, manager_id = :manager WHERE company_id = :company AND id = :id")
                            .param("name", cleanName).param("manager", cleanManagerId).param("company", actor.companyId()).param("id", itemId).update();
                    if (!current.name().equals(cleanName)) {
                        jdbc.sql("UPDATE accounts SET department = :newName WHERE company_id = :company AND department = :oldName")
                                .param("newName", cleanName).param("company", actor.companyId()).param("oldName", current.name()).update();
                    }
                }
                case "locations" -> jdbc.sql("UPDATE org_locations SET name = :name, address = :address WHERE company_id = :company AND id = :id")
                        .param("name", cleanName).param("address", cleanDetail).param("company", actor.companyId()).param("id", itemId).update();
                case "teams" -> {
                    if (cleanDetail != null) validateOrgLink(actor.companyId(), cleanDetail, "org_departments", "Department");
                    if (!java.util.Objects.equals(current.detail(), cleanDetail)
                            && organizationReferenceCount(actor.companyId(), "employee_profiles", "team_id", itemId) > 0) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                "Move assigned employees to another team before changing this team’s department.");
                    }
                    jdbc.sql("UPDATE org_teams SET name = :name, department_id = :department WHERE company_id = :company AND id = :id")
                            .param("name", cleanName).param("department", cleanDetail).param("company", actor.companyId()).param("id", itemId).update();
                }
                default -> throw badRequest("Choose a department, location, or team.");
            }
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An item with that name already exists.");
        }
        auditOrganization(actor, itemId, normalizedKind.substring(0, normalizedKind.length() - 1), cleanName,
                "Updated from '" + current.name() + "'.");
    }

    @Transactional
    void deleteOrganizationItem(HrService.Person actor, String kind, String itemId) {
        requireAdmin(actor);
        String normalizedKind = normalizedOrganizationKind(kind);
        OrgItem current = organization(actor).get(normalizedKind).stream()
                .filter(item -> item.id().equals(itemId)).findFirst()
                .orElseThrow(() -> notFound("Organization item not found."));
        long references = switch (normalizedKind) {
            case "departments" -> organizationReferenceCount(actor.companyId(), "employee_profiles", "department_id", itemId)
                    + organizationReferenceCount(actor.companyId(), "org_teams", "department_id", itemId)
                    + organizationReferenceCount(actor.companyId(), "onboarding_templates", "department_id", itemId)
                    + jdbc.sql("SELECT COUNT(*) FROM accounts WHERE company_id = :company AND department = :name")
                            .param("company", actor.companyId()).param("name", current.name()).query(Long.class).single();
            case "locations" -> organizationReferenceCount(actor.companyId(), "employee_profiles", "location_id", itemId);
            case "teams" -> organizationReferenceCount(actor.companyId(), "employee_profiles", "team_id", itemId);
            default -> throw badRequest("Choose a department, location, or team.");
        };
        if (references > 0) {
            String message = switch (normalizedKind) {
                case "departments" -> "This department is still assigned to employees, teams, or onboarding templates. Reassign them before deleting it.";
                case "locations" -> "This location is assigned to employees. Reassign them before deleting it.";
                default -> "This team is assigned to employees. Reassign them before deleting it.";
            };
            throw new ResponseStatusException(HttpStatus.CONFLICT, message);
        }
        String table = switch (normalizedKind) {
            case "departments" -> "org_departments";
            case "locations" -> "org_locations";
            case "teams" -> "org_teams";
            default -> throw badRequest("Choose a department, location, or team.");
        };
        int deleted = jdbc.sql("DELETE FROM " + table + " WHERE company_id = :company AND id = :id")
                .param("company", actor.companyId()).param("id", itemId).update();
        if (deleted == 0) throw notFound("Organization item not found.");
        auditOrganization(actor, itemId, normalizedKind.substring(0, normalizedKind.length() - 1), current.name(), "Deleted.");
    }

    private String normalizedOrganizationKind(String kind) {
        if (!List.of("departments", "locations", "teams").contains(kind)) {
            throw badRequest("Choose a department, location, or team.");
        }
        return kind;
    }

    private void requireActiveOrganizationManager(String companyId, String managerId) {
        long validManager = jdbc.sql("SELECT COUNT(*) FROM accounts WHERE id = :id AND company_id = :company AND role = 'MANAGER' AND employment_status <> 'OFFBOARDED'")
                .param("id", managerId).param("company", companyId).query(Long.class).single();
        if (validManager == 0) throw badRequest("Choose an active Manager from your company.");
    }

    private long organizationReferenceCount(String companyId, String table, String column, String id) {
        return jdbc.sql("SELECT COUNT(*) FROM " + table + " WHERE company_id = :company AND " + column + " = :id")
                .param("company", companyId).param("id", id).query(Long.class).single();
    }

    private void auditOrganization(HrService.Person actor, String itemId, String kind, String name, String details) {
        CompanyAuditEventEntity event = new CompanyAuditEventEntity();
        event.setId(id()); event.setCompanyId(actor.companyId()); event.setActorId(actor.id());
        event.setAction(HrService.AuditAction.ORGANIZATION_STRUCTURE_CHANGED.name()); event.setTargetId(itemId);
        String label = kind.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + kind.substring(1) + " · " + name;
        event.setTargetLabel(label.length() > 120 ? label.substring(0, 120) : label);
        event.setDetails(details); event.setCreatedAt(OffsetDateTime.now());
        companyAuditRepository.save(event);
    }

    List<OnboardingTask> tasks(HrService.Person actor, String employeeId) {
        requireSelfManagerOrAdmin(actor, employeeId);
        return jdbc.sql("""
                SELECT t.id, t.employee_id, t.title, t.description, t.task_type,
                       t.assigned_to AS assigned_to_id, a.name AS assigned_to_name, t.due_date, t.completed_at
                FROM onboarding_tasks t LEFT JOIN accounts a ON a.id = t.assigned_to AND a.company_id = t.company_id
                WHERE t.company_id = :company AND t.employee_id = :employee ORDER BY t.due_date, t.title, t.id
                """).param("company", actor.companyId()).param("employee", employeeId).query(OnboardingTask.class).list();
    }

    @Transactional
    void addTask(HrService.Person actor, String employeeId, String title, String description, LocalDate dueDate,
                 String taskType, String assigneeId) {
        requireAdminOrManager(actor, employeeId);
        ensureEmployeeRecord(actor.companyId(), employeeId);
        String assignee = assigneeId == null || assigneeId.isBlank() ? employeeId : assigneeId;
        if (!List.of("TASK", "DOCUMENT").contains(taskType)) throw badRequest("Choose a task or document checklist item.");
        Long validAssignee = jdbc.sql("SELECT COUNT(*) FROM accounts WHERE id = :id AND company_id = :company AND role IN ('COMPANY_ADMIN','MANAGER','EMPLOYEE') AND employment_status <> 'OFFBOARDED'")
                .param("id", assignee).param("company", actor.companyId()).query(Long.class).single();
        if (validAssignee == 0) throw badRequest("Choose an active assignee from this company.");
        if (actor.role() == HrService.Role.MANAGER && !actor.id().equals(assignee) && !employeeId.equals(assignee)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Managers can assign tasks to themselves or their direct reports only.");
        }
        jdbc.sql("INSERT INTO onboarding_tasks (id, company_id, employee_id, title, description, task_type, assigned_to, due_date) VALUES (:id, :company, :employee, :title, :description, :type, :assignee, :due)")
                .param("id", id()).param("company", actor.companyId()).param("employee", employeeId)
                .param("title", title.strip()).param("description", trimOrNull(description)).param("type", taskType)
                .param("assignee", assignee).param("due", dueDate).update();
    }

    @Transactional
    void completeTask(HrService.Person actor, String employeeId, String taskId, boolean completed) {
        if (actor.companyId() == null || !List.of(HrService.Role.COMPANY_ADMIN, HrService.Role.MANAGER, HrService.Role.EMPLOYEE)
                .contains(actor.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Company task access is required.");
        }
        int updated = jdbc.sql("""
                UPDATE onboarding_tasks SET completed_at = :completed
                WHERE id = :id AND employee_id = :employee AND company_id = :company
                    AND (:admin OR assigned_to = :actor)
                """).param("completed", completed ? OffsetDateTime.now() : null)
                .param("admin", actor.role() == HrService.Role.COMPANY_ADMIN).param("actor", actor.id())
                .param("id", taskId).param("employee", employeeId).param("company", actor.companyId()).update();
        if (updated == 0) throw notFound("Onboarding task not found.");
    }

    List<OnboardingTask> myOnboardingTasks(HrService.Person actor) {
        return jdbc.sql("""
                SELECT t.id, t.employee_id, t.title, t.description, t.task_type,
                       t.assigned_to AS assigned_to_id, a.name AS assigned_to_name, t.due_date, t.completed_at
                FROM onboarding_tasks t JOIN accounts a ON a.id = t.assigned_to AND a.company_id = t.company_id
                WHERE t.company_id = :company AND t.assigned_to = :actor AND t.completed_at IS NULL
                ORDER BY t.due_date, t.title, t.id
                """).param("company", actor.companyId()).param("actor", actor.id()).query(OnboardingTask.class).list();
    }

    List<OnboardingTemplate> onboardingTemplates(HrService.Person actor) {
        requireAdmin(actor);
        List<OnboardingTemplateRow> templates = jdbc.sql("SELECT id, name, target_role, department_id FROM onboarding_templates WHERE company_id = :company ORDER BY name, id")
                .param("company", actor.companyId()).query(OnboardingTemplateRow.class).list();
        return templates.stream().map(template -> new OnboardingTemplate(template.id(), template.name(), template.targetRole(),
                template.departmentId(), jdbc.sql("SELECT id, item_type, title, description, due_after_days, assignee_role FROM onboarding_template_items WHERE company_id = :company AND template_id = :template ORDER BY created_at, id")
                        .param("company", actor.companyId()).param("template", template.id()).query(OnboardingTemplateItem.class).list())).toList();
    }

    @Transactional
    OnboardingTemplate createOnboardingTemplate(HrService.Person actor, String name, String role, String departmentId) {
        requireAdmin(actor);
        if (!List.of("MANAGER", "EMPLOYEE").contains(role)) throw badRequest("Choose a Manager or Employee template role.");
        validateOrgLink(actor.companyId(), trimOrNull(departmentId), "org_departments", "Department");
        String id = id();
        try {
            jdbc.sql("INSERT INTO onboarding_templates (id, company_id, name, target_role, department_id) VALUES (:id, :company, :name, :role, :department)")
                    .param("id", id).param("company", actor.companyId()).param("name", name.strip())
                    .param("role", role).param("department", trimOrNull(departmentId)).update();
        } catch (DataIntegrityViolationException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A template with that name already exists.");
        }
        auditTemplate(actor, id, name.strip());
        return new OnboardingTemplate(id, name.strip(), role, trimOrNull(departmentId), List.of());
    }

    @Transactional
    OnboardingTemplateItem addOnboardingTemplateItem(HrService.Person actor, String templateId, String itemType,
            String title, String description, int dueAfterDays, String assigneeRole) {
        requireAdmin(actor);
        if (!List.of("TASK", "DOCUMENT").contains(itemType)
                || !List.of("OWNER", "MANAGER", "EMPLOYEE").contains(assigneeRole)
                || dueAfterDays < 0 || dueAfterDays > 365) {
            throw badRequest("Choose a valid checklist type, assignee, and due date offset (0–365 days).");
        }
        Long exists = jdbc.sql("SELECT COUNT(*) FROM onboarding_templates WHERE id = :id AND company_id = :company")
                .param("id", templateId).param("company", actor.companyId()).query(Long.class).single();
        if (exists == 0) throw notFound("Onboarding template not found.");
        String itemId = id();
        jdbc.sql("INSERT INTO onboarding_template_items (id, company_id, template_id, item_type, title, description, due_after_days, assignee_role) VALUES (:id, :company, :template, :type, :title, :description, :due, :assignee)")
                .param("id", itemId).param("company", actor.companyId()).param("template", templateId)
                .param("type", itemType).param("title", title.strip()).param("description", trimOrNull(description))
                .param("due", dueAfterDays).param("assignee", assigneeRole).update();
        auditTemplate(actor, templateId, title.strip());
        return new OnboardingTemplateItem(itemId, itemType, title.strip(), trimOrNull(description), dueAfterDays, assigneeRole);
    }

    @Transactional
    void deleteOnboardingTemplate(HrService.Person actor, String templateId) {
        requireAdmin(actor);
        jdbc.sql("DELETE FROM onboarding_template_items WHERE company_id = :company AND template_id = :id")
                .param("company", actor.companyId()).param("id", templateId).update();
        int deleted = jdbc.sql("DELETE FROM onboarding_templates WHERE company_id = :company AND id = :id")
                .param("company", actor.companyId()).param("id", templateId).update();
        if (deleted == 0) throw notFound("Onboarding template not found.");
        auditTemplate(actor, templateId, "Onboarding template removed");
    }

    private void auditTemplate(HrService.Person actor, String targetId, String label) {
        CompanyAuditEventEntity event = new CompanyAuditEventEntity();
        event.setId(id()); event.setCompanyId(actor.companyId()); event.setActorId(actor.id());
        event.setAction(HrService.AuditAction.ONBOARDING_TEMPLATE_UPDATED.name()); event.setTargetId(targetId);
        event.setTargetLabel(label.length() > 120 ? label.substring(0, 120) : label); event.setCreatedAt(OffsetDateTime.now());
        companyAuditRepository.save(event);
    }

    List<EmployeeDocument> documents(HrService.Person actor, String employeeId) {
        requireSelfOrAdmin(actor, employeeId);
        return jdbc.sql("""
                SELECT id, employee_id, file_name, category, content_type, retention_until, uploaded_at
                FROM employee_documents WHERE company_id = :company AND employee_id = :employee
                ORDER BY uploaded_at DESC, id
                """).param("company", actor.companyId()).param("employee", employeeId)
                .query(EmployeeDocument.class).list();
    }

    @Transactional
    EmployeeDocument uploadDocument(HrService.Person actor, String employeeId, DocumentCategory category,
                                    LocalDate retentionUntil, MultipartFile file) {
        requireSelfOrAdmin(actor, employeeId);
        if (isOfferDocument(category) && actor.role() != HrService.Role.COMPANY_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can manage offer documents.");
        }
        if (category == DocumentCategory.OFFER_ACCEPTANCE && !offerAccepted(actor, employeeId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Record the employee’s offer acceptance before uploading a signed copy.");
        }
        ensureEmployeeRecord(actor.companyId(), employeeId);
        if (file == null || file.isEmpty() || file.getSize() > MAX_DOCUMENT_BYTES) {
            throw badRequest("Choose a file smaller than 10 MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !List.of("application/pdf", "image/jpeg", "image/png", "text/plain",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document").contains(contentType)) {
            throw badRequest("Upload a PDF, Word document, image, or plain text file.");
        }
        String fileName = file.getOriginalFilename() == null ? "document" : file.getOriginalFilename()
                .replace('\\', '/').substring(file.getOriginalFilename().replace('\\', '/').lastIndexOf('/') + 1);
        if (fileName.isBlank()) fileName = "document";
        try {
            byte[] bytes = file.getBytes();
            if (isOfferDocument(category)
                    && (!"application/pdf".equals(contentType) || !hasPdfHeader(bytes))) {
                throw badRequest("Upload offer documents as PDFs.");
            }
            String id = id();
            // TODO hardening: encrypt employee documents at rest.
            jdbc.sql("""
                    INSERT INTO employee_documents (id, company_id, employee_id, file_name, category,
                        content_type, content_base64, retention_until)
                    VALUES (:id, :company, :employee, :name, :category, :type, :content, :retention)
                    """).param("id", id).param("company", actor.companyId()).param("employee", employeeId)
                    .param("name", fileName).param("category", category.name()).param("type", contentType)
                    .param("content", Base64.getEncoder().encodeToString(bytes))
                    .param("retention", retentionUntil).update();
            return document(actor.companyId(), id).metadata();
        } catch (java.io.IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The document could not be read.");
        }
    }

    @Transactional
    EmployeeDocument saveGeneratedOfferLetter(HrService.Person actor, String employeeId, String fileName, byte[] pdf) {
        requireAdmin(actor);
        ensureEmployeeRecord(actor.companyId(), employeeId);
        if (pdf == null || pdf.length == 0 || pdf.length > MAX_DOCUMENT_BYTES || !hasPdfHeader(pdf)) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "The generated offer letter is not a valid PDF.");
        }
        String fileId = id();
        // TODO hardening: encrypt employee documents at rest.
        jdbc.sql("""
                INSERT INTO employee_documents (id, company_id, employee_id, file_name, category, content_type, content_base64)
                VALUES (:id, :company, :employee, :name, 'OFFER_LETTER', 'application/pdf', :content)
                """).param("id", fileId).param("company", actor.companyId()).param("employee", employeeId)
                .param("name", fileName).param("content", Base64.getEncoder().encodeToString(pdf)).update();
        CompanyAuditEventEntity event = new CompanyAuditEventEntity();
        event.setId(id()); event.setCompanyId(actor.companyId()); event.setActorId(actor.id());
        event.setAction(HrService.AuditAction.OFFER_LETTER_GENERATED.name()); event.setTargetId(employeeId);
        event.setTargetLabel("Offer letter"); event.setDetails("Generated an offer letter PDF from the current onboarding and salary details.");
        event.setCreatedAt(OffsetDateTime.now()); companyAuditRepository.save(event);
        return document(actor.companyId(), fileId).metadata();
    }

    @Transactional
    void recordOfferAcceptance(HrService.Person actor, String employeeId, LocalDate acceptedOn) {
        requireAdmin(actor);
        jdbc.sql("SELECT id FROM accounts WHERE id = :employee AND company_id = :company AND role = 'EMPLOYEE' AND employment_status = 'ONBOARDING' FOR UPDATE")
                .param("company", actor.companyId()).param("employee", employeeId).query(String.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Offer acceptance can be recorded for an employee who is still onboarding."));
        HrService.Person employee = hr.personById(actor, employeeId);
        if (employee.role() != HrService.Role.EMPLOYEE || employee.employmentStatus() != HrService.EmploymentStatus.ONBOARDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Offer acceptance can be recorded for an employee who is still onboarding.");
        }
        if (acceptedOn.isAfter(LocalDate.now(BUSINESS_ZONE))) throw badRequest("The acceptance date cannot be in the future.");
        boolean letterExists = jdbc.sql("SELECT COUNT(*) FROM employee_documents WHERE company_id = :company AND employee_id = :employee AND category = 'OFFER_LETTER'")
                .param("company", actor.companyId()).param("employee", employeeId).query(Long.class).single() > 0;
        if (!letterExists) throw new ResponseStatusException(HttpStatus.CONFLICT, "Generate the offer letter before recording acceptance.");
        Long alreadyAccepted = jdbc.sql("SELECT COUNT(*) FROM employee_history WHERE company_id = :company AND employee_id = :employee AND event_type = 'OFFER_ACCEPTED'")
                .param("company", actor.companyId()).param("employee", employeeId).query(Long.class).single();
        if (alreadyAccepted > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "This offer has already been recorded as accepted.");
        history(actor.companyId(), employeeId, "OFFER_ACCEPTED", acceptedOn, "OFFERED", "ACCEPTED",
                "Company Owner recorded the employee’s offer acceptance.");
        CompanyAuditEventEntity event = new CompanyAuditEventEntity();
        event.setId(id()); event.setCompanyId(actor.companyId()); event.setActorId(actor.id());
        event.setAction(HrService.AuditAction.OFFER_ACCEPTED.name()); event.setTargetId(employeeId);
        event.setTargetLabel(employee.name()); event.setDetails("Recorded offer acceptance effective " + acceptedOn + ".");
        event.setCreatedAt(OffsetDateTime.now()); companyAuditRepository.save(event);
    }

    boolean offerAccepted(HrService.Person actor, String employeeId) {
        requireAdmin(actor);
        return jdbc.sql("SELECT COUNT(*) FROM employee_history WHERE company_id = :company AND employee_id = :employee AND event_type = 'OFFER_ACCEPTED'")
                .param("company", actor.companyId()).param("employee", employeeId).query(Long.class).single() > 0;
    }

    private static boolean isOfferDocument(DocumentCategory category) {
        return category == DocumentCategory.OFFER_LETTER || category == DocumentCategory.OFFER_ACCEPTANCE;
    }

    private static boolean hasPdfHeader(byte[] bytes) {
        return bytes.length >= 5 && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D'
                && bytes[3] == 'F' && bytes[4] == '-';
    }

    StoredDocument downloadDocument(HrService.Person actor, String documentId) {
        DocumentProjection projection = jdbc.sql("""
                SELECT id, employee_id, file_name, category, content_type, retention_until, uploaded_at, content_base64
                FROM employee_documents WHERE id = :id AND company_id = :company
                """).param("id", documentId).param("company", actor.companyId())
                .query(DocumentProjection.class).optional().orElseThrow(() -> notFound("Document not found."));
        StoredDocument stored = storedDocument(projection);
        requireSelfOrAdmin(actor, stored.metadata().employeeId());
        return stored;
    }

    @Transactional
    void deleteDocument(HrService.Person actor, String documentId) {
        StoredDocument doc = downloadDocument(actor, documentId);
        if (isOfferDocument(doc.metadata().category()) && actor.role() != HrService.Role.COMPANY_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Company Owner can remove offer documents.");
        }
        if (doc.metadata().retentionUntil() != null && doc.metadata().retentionUntil().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This document is protected by its retention period.");
        }
        jdbc.sql("DELETE FROM employee_documents WHERE id = :id AND company_id = :company")
                .param("id", documentId).param("company", actor.companyId()).update();
    }

    List<LeavePolicy> leavePolicies(HrService.Person actor) {
        requireAdmin(actor);
        return jdbc.sql("""
                SELECT p.id, p.leave_type_id,
                       COALESCE(t.name, CASE p.leave_type_id WHEN 'ANNUAL' THEN 'Annual leave' WHEN 'CASUAL' THEN 'Casual leave'
                           WHEN 'SICK' THEN 'Sick leave' WHEN 'PERSONAL' THEN 'Personal leave'
                           WHEN 'UNPAID' THEN 'Unpaid leave' WHEN 'OTHER' THEN 'Other leave' END) AS name,
                       COALESCE(t.paid, CASE p.leave_type_id WHEN 'UNPAID' THEN FALSE ELSE TRUE END) AS paid,
                       p.annual_allowance, p.monthly_accrual,
                       p.carryover_limit, p.effective_on
                FROM leave_policies p
                LEFT JOIN company_leave_types t ON t.id = p.leave_type_id AND t.company_id = p.company_id
                WHERE p.company_id = :company ORDER BY t.name
                """).param("company", actor.companyId()).query(LeavePolicy.class).list();
    }

    LeaveResolutionSettings leaveResolutionSettings(HrService.Person actor) {
        requireAdmin(actor);
        return new LeaveResolutionSettings(loadLeaveResolutionSettings(actor.companyId()).getInsufficientBalanceAction());
    }

    @Transactional
    void updateLeaveResolutionSettings(HrService.Person actor, String action) {
        requireAdmin(actor);
        if (!List.of("ASK_MANAGER", "BLOCK").contains(action)) {
            throw badRequest("Choose whether excess leave requests go to the manager or are blocked.");
        }
        CompanyLeaveSettingsEntity settings = loadLeaveResolutionSettings(actor.companyId());
        settings.setInsufficientBalanceAction(action);
        companyLeaveSettings.save(settings);
    }

    @Transactional
    void submitLeaveRequest(HrService.Person actor, String typeId, LocalDate start, LocalDate end) {
        LeaveRequestCheck check = checkLeaveRequest(actor, typeId, start, end);
        hr.requestLeave(actor, typeId, start, end, check.insufficientBalance());
    }

    private LeaveRequestCheck checkLeaveRequest(HrService.Person actor, String typeId, LocalDate start, LocalDate end) {
        accounts.lockByIdAndCompanyId(actor.id(), actor.companyId())
                .orElseThrow(() -> notFound("Employee account not found."));
        boolean paid = hr.leaveTypes(actor).stream().filter(type -> type.id().equals(typeId))
                .findFirst().orElseThrow(() -> badRequest("Choose a leave type available in your company.")).paid();
        if (!paid) return new LeaveRequestCheck(false);
        LeaveBalance balance = leaveBalances(actor, actor.id()).stream()
                .filter(value -> value.leaveTypeId().equals(typeId)).findFirst()
                .orElse(new LeaveBalance(typeId, "Paid leave", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
        long requestedDays = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
        boolean insufficient = balance.available().compareTo(BigDecimal.valueOf(requestedDays)) < 0;
        if (insufficient && "BLOCK".equals(loadLeaveResolutionSettings(actor.companyId()).getInsufficientBalanceAction())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This request exceeds the available " + balance.name() + " balance of " + balance.available()
                            + " days. Ask the Company Owner or Manager to resolve it before submitting.");
        }
        return new LeaveRequestCheck(insufficient);
    }

    private CompanyLeaveSettingsEntity loadLeaveResolutionSettings(String companyId) {
        return companyLeaveSettings.findByCompanyId(companyId).orElseGet(() -> {
            CompanyLeaveSettingsEntity settings = new CompanyLeaveSettingsEntity();
            settings.setId(id());
            settings.setCompanyId(companyId);
            settings.setInsufficientBalanceAction("ASK_MANAGER");
            return companyLeaveSettings.save(settings);
        });
    }

    @Transactional
    void saveLeavePolicy(HrService.Person actor, String typeId, BigDecimal annualAllowance,
                         BigDecimal monthlyAccrual, BigDecimal carryoverLimit, LocalDate effectiveOn) {
        requireAdmin(actor);
        boolean exists = hr.leaveTypes(actor).stream().anyMatch(type -> type.id().equals(typeId));
        if (!exists) throw badRequest("Choose a leave type available in your company.");
        if (annualAllowance.signum() < 0 || monthlyAccrual.signum() < 0 || carryoverLimit.signum() < 0) {
            throw badRequest("Leave allowances and accrual values cannot be negative.");
        }
        String existing = jdbc.sql("SELECT id FROM leave_policies WHERE company_id = :company AND leave_type_id = :type")
                .param("company", actor.companyId()).param("type", typeId).query(String.class).optional().orElse(null);
        if (existing == null) {
            jdbc.sql("""
                    INSERT INTO leave_policies (id, company_id, leave_type_id, annual_allowance, monthly_accrual, carryover_limit, effective_on)
                    VALUES (:id, :company, :type, :annual, :monthly, :carryover, :date)
                    """).param("id", id()).param("company", actor.companyId()).param("type", typeId)
                    .param("annual", annualAllowance).param("monthly", monthlyAccrual)
                    .param("carryover", carryoverLimit).param("date", effectiveOn).update();
        } else {
            jdbc.sql("""
                    UPDATE leave_policies SET annual_allowance = :annual, monthly_accrual = :monthly,
                        carryover_limit = :carryover, effective_on = :date
                    WHERE id = :id AND company_id = :company
                    """).param("annual", annualAllowance).param("monthly", monthlyAccrual)
                    .param("carryover", carryoverLimit).param("date", effectiveOn)
                    .param("id", existing).param("company", actor.companyId()).update();
        }
    }

    List<LeaveBalance> leaveBalances(HrService.Person actor, String employeeId) {
        return leaveBalances(actor, employeeId, LocalDate.now());
    }

    List<LeaveBalance> leaveBalances(HrService.Person actor, String employeeId, LocalDate asOf) {
        requireSelfOrAdmin(actor, employeeId);
        LocalDate today = asOf == null ? LocalDate.now() : asOf;
        List<LeavePolicy> policies = jdbc.sql("""
                SELECT p.id, p.leave_type_id,
                       COALESCE(t.name, CASE p.leave_type_id WHEN 'ANNUAL' THEN 'Annual leave' WHEN 'CASUAL' THEN 'Casual leave'
                           WHEN 'SICK' THEN 'Sick leave' WHEN 'PERSONAL' THEN 'Personal leave'
                           WHEN 'UNPAID' THEN 'Unpaid leave' WHEN 'OTHER' THEN 'Other leave' END) AS name,
                       COALESCE(t.paid, CASE p.leave_type_id WHEN 'UNPAID' THEN FALSE ELSE TRUE END) AS paid,
                       p.annual_allowance, p.monthly_accrual,
                       p.carryover_limit, p.effective_on
                FROM leave_policies p LEFT JOIN company_leave_types t ON t.id = p.leave_type_id AND t.company_id = p.company_id
                WHERE p.company_id = :company ORDER BY t.name
                """).param("company", actor.companyId()).query(LeavePolicy.class).list();
        LocalDate employmentStart = accounts.findByIdAndCompanyId(employeeId, actor.companyId())
                .map(AccountEntity::getStartDate).orElse(null);
        LocalDate yearStart = LocalDate.of(today.getYear(), 1, 1);
        Map<String, Double> approvedDays = leaveRequests
                .findAllByCompanyIdAndEmployeeIdAndStatus(actor.companyId(), employeeId, "APPROVED")
                .stream().map(range -> Map.entry(
                        range.getLeaveTypeCode() == null ? range.getLeaveType() : range.getLeaveTypeCode(),
                        (double) Math.max(0, ChronoUnit.DAYS.between(
                                range.getStartOn().isAfter(yearStart) ? range.getStartOn() : yearStart,
                                range.getEndOn().isBefore(today) ? range.getEndOn() : today) + 1)))
                .collect(Collectors.groupingBy(Map.Entry::getKey, Collectors.summingDouble(Map.Entry::getValue)));
        return policies.stream().map(policy -> {
            LocalDate accrualStart = employmentStart == null || policy.effectiveOn().isAfter(employmentStart)
                    ? policy.effectiveOn() : employmentStart;
            if (yearStart.isAfter(accrualStart)) accrualStart = yearStart;
            long months = today.isBefore(accrualStart) ? 0
                    : ChronoUnit.MONTHS.between(accrualStart.withDayOfMonth(1), today.withDayOfMonth(1)) + 1;
            BigDecimal accrued = policy.monthlyAccrual().multiply(BigDecimal.valueOf(months))
                    .min(policy.annualAllowance().add(policy.carryoverLimit())).setScale(2, RoundingMode.DOWN);
            BigDecimal used = BigDecimal.valueOf(approvedDays.getOrDefault(policy.leaveTypeId(), 0.0)).setScale(2, RoundingMode.DOWN);
            BigDecimal adjustments = jdbc.sql("""
                    SELECT COALESCE(SUM(adjustment_days), 0) FROM employee_leave_adjustments
                    WHERE company_id = :company AND employee_id = :employee AND leave_type_id = :type
                    """).param("company", actor.companyId()).param("employee", employeeId)
                    .param("type", policy.leaveTypeId()).query(BigDecimal.class).single();
            return new LeaveBalance(policy.leaveTypeId(), policy.name(), accrued, used, adjustments,
                    accrued.add(adjustments).subtract(used).max(BigDecimal.ZERO));
        }).toList();
    }

    @Transactional
    void adjustLeaveBalance(HrService.Person actor, String employeeId, String typeId, BigDecimal days, String reason) {
        requireAdmin(actor);
        ensureEmployeeRecord(actor.companyId(), employeeId);
        if (days.signum() == 0) throw badRequest("Enter a non-zero balance adjustment.");
        if (reason == null || reason.isBlank()) throw badRequest("Provide a reason for the balance adjustment.");
        boolean valid = hr.leaveTypes(actor).stream().anyMatch(type -> type.id().equals(typeId));
        if (!valid) throw badRequest("Choose a leave type available in your company.");
        jdbc.sql("INSERT INTO employee_leave_adjustments (id, company_id, employee_id, leave_type_id, adjustment_days, reason) VALUES (:id, :company, :employee, :type, :days, :reason)")
                .param("id", id()).param("company", actor.companyId()).param("employee", employeeId)
                .param("type", typeId).param("days", days).param("reason", reason.strip()).update();
    }

    List<Goal> goals(HrService.Person actor, String employeeId) {
        requireSelfOrAdmin(actor, employeeId);
        return jdbc.sql("SELECT id, title, description, due_date, status FROM employee_goals WHERE company_id = :company AND employee_id = :employee ORDER BY due_date, created_at DESC")
                .param("company", actor.companyId()).param("employee", employeeId).query(Goal.class).list();
    }

    @Transactional
    void addGoal(HrService.Person actor, String employeeId, String title, String description, LocalDate dueDate) {
        requireSelfOrAdmin(actor, employeeId);
        ensureEmployeeRecord(actor.companyId(), employeeId);
        jdbc.sql("INSERT INTO employee_goals (id, company_id, employee_id, title, description, due_date) VALUES (:id, :company, :employee, :title, :description, :due)")
                .param("id", id()).param("company", actor.companyId()).param("employee", employeeId)
                .param("title", title.strip()).param("description", trimOrNull(description)).param("due", dueDate).update();
    }

    @Transactional
    void updateGoal(HrService.Person actor, String employeeId, String goalId, String status) {
        requireSelfOrAdmin(actor, employeeId);
        if (!List.of("OPEN", "IN_PROGRESS", "COMPLETE").contains(status)) {
            throw badRequest("Choose a valid goal status.");
        }
        int changed = jdbc.sql("UPDATE employee_goals SET status = :status WHERE id = :id AND company_id = :company AND employee_id = :employee")
                .param("status", status).param("id", goalId).param("company", actor.companyId()).param("employee", employeeId).update();
        if (changed == 0) throw notFound("Goal not found.");
    }

    List<PerformanceReview> reviews(HrService.Person actor, String employeeId) {
        requireSelfManagerOrAdmin(actor, employeeId);
        return jdbc.sql("""
                SELECT r.id, a.name AS reviewer_name, r.period_start, r.period_end, r.rating, r.summary, r.created_at
                FROM performance_reviews r JOIN accounts a ON a.id = r.reviewer_id AND a.company_id = r.company_id
                WHERE r.company_id = :company AND r.employee_id = :employee ORDER BY r.period_end DESC, r.created_at DESC
                """).param("company", actor.companyId()).param("employee", employeeId).query(PerformanceReview.class).list();
    }

    @Transactional
    void addReview(HrService.Person actor, String employeeId, LocalDate periodStart, LocalDate periodEnd,
                   BigDecimal rating, String summary) {
        requireAdminOrManager(actor, employeeId);
        ensureEmployeeRecord(actor.companyId(), employeeId);
        if (periodEnd.isBefore(periodStart) || (rating != null && (rating.signum() < 0 || rating.compareTo(BigDecimal.valueOf(5)) > 0))) {
            throw badRequest("Check the review dates and use a rating from 0 to 5.");
        }
        jdbc.sql("INSERT INTO performance_reviews (id, company_id, employee_id, reviewer_id, period_start, period_end, rating, summary) VALUES (:id, :company, :employee, :reviewer, :start, :end, :rating, :summary)")
                .param("id", id()).param("company", actor.companyId()).param("employee", employeeId)
                .param("reviewer", actor.id()).param("start", periodStart).param("end", periodEnd)
                .param("rating", rating).param("summary", summary.strip()).update();
    }

    List<DevelopmentItem> development(HrService.Person actor, String employeeId) {
        requireSelfOrAdmin(actor, employeeId);
        return jdbc.sql("SELECT id, item_type, title, provider, completed_on, expires_on, notes FROM employee_development WHERE company_id = :company AND employee_id = :employee ORDER BY completed_on DESC, title")
                .param("company", actor.companyId()).param("employee", employeeId).query(DevelopmentItem.class).list();
    }

    @Transactional
    void addDevelopment(HrService.Person actor, String employeeId, DevelopmentType type, String title,
                        String provider, LocalDate completedOn, LocalDate expiresOn, String notes) {
        requireSelfOrAdmin(actor, employeeId);
        ensureEmployeeRecord(actor.companyId(), employeeId);
        jdbc.sql("INSERT INTO employee_development (id, company_id, employee_id, item_type, title, provider, completed_on, expires_on, notes) VALUES (:id, :company, :employee, :type, :title, :provider, :completed, :expires, :notes)")
                .param("id", id()).param("company", actor.companyId()).param("employee", employeeId)
                .param("type", type.name()).param("title", title.strip()).param("provider", trimOrNull(provider))
                .param("completed", completedOn).param("expires", expiresOn).param("notes", trimOrNull(notes)).update();
    }

    List<EmploymentEvent> history(HrService.Person actor, String employeeId) {
        requireSelfOrAdmin(actor, employeeId);
        return jdbc.sql("SELECT id, event_type, effective_on, previous_value, new_value, notes, created_at FROM employee_history WHERE company_id = :company AND employee_id = :employee ORDER BY effective_on DESC, created_at DESC")
                .param("company", actor.companyId()).param("employee", employeeId).query(EmploymentEvent.class).list();
    }

    List<Absence> absences(HrService.Person actor, String employeeId) {
        requireSelfOrAdmin(actor, employeeId);
        return jdbc.sql("SELECT id, start_on, planned_end_on, actual_end_on, reason, created_at FROM employee_absences WHERE company_id = :company AND employee_id = :employee ORDER BY start_on DESC")
                .param("company", actor.companyId()).param("employee", employeeId).query(Absence.class).list();
    }

    private StoredDocument document(String companyId, String id) {
        DocumentProjection projection = jdbc.sql("SELECT id, employee_id, file_name, category, content_type, retention_until, uploaded_at, content_base64 FROM employee_documents WHERE id = :id AND company_id = :company")
                .param("id", id).param("company", companyId).query(DocumentProjection.class).optional()
                .orElseThrow(() -> notFound("Document not found."));
        return storedDocument(projection);
    }

    private StoredDocument storedDocument(DocumentProjection projection) {
        return new StoredDocument(new EmployeeDocument(projection.id(), projection.employeeId(), projection.fileName(),
                projection.category(), projection.contentType(), projection.retentionUntil(), projection.uploadedAt()),
                projection.contentBase64());
    }

    private void history(String companyId, String employeeId, String event, LocalDate date,
                         String previous, String next, String notes) {
        jdbc.sql("INSERT INTO employee_history (id, company_id, employee_id, event_type, effective_on, previous_value, new_value, notes) VALUES (:id, :company, :employee, :event, :date, :previous, :next, :notes)")
                .param("id", id()).param("company", companyId).param("employee", employeeId).param("event", event)
                .param("date", date).param("previous", previous).param("next", next).param("notes", notes).update();
    }

    private String organizationName(String companyId, String id, String table) {
        if (id == null) return null;
        return jdbc.sql("SELECT name FROM " + table + " WHERE id = :id AND company_id = :company")
                .param("id", id).param("company", companyId).query(String.class).optional().orElse(null);
    }

    private void validateOrgLink(String companyId, String id, String table, String label) {
        if (id == null || id.isBlank()) return;
        Long count = jdbc.sql("SELECT COUNT(*) FROM " + table + " WHERE id = :id AND company_id = :company")
                .param("id", id).param("company", companyId).query(Long.class).single();
        if (count == 0) throw badRequest("Choose a " + label.toLowerCase() + " from your company.");
    }

    private void ensureEmployeeRecord(String companyId, String employeeId) {
        Long count = jdbc.sql("SELECT COUNT(*) FROM accounts WHERE id = :id AND company_id = :company AND role IN ('EMPLOYEE', 'MANAGER')")
                .param("id", employeeId).param("company", companyId).query(Long.class).single();
        if (count == 0) throw notFound("Employee not found.");
    }

    private void requireSelfManagerOrAdmin(HrService.Person actor, String employeeId) {
        if (actor.role() == HrService.Role.COMPANY_ADMIN || actor.id().equals(employeeId)) return;
        requireDirectManager(actor, employeeId);
    }

    private void requireAdminOrManager(HrService.Person actor, String employeeId) {
        if (actor.role() == HrService.Role.COMPANY_ADMIN) return;
        requireDirectManager(actor, employeeId);
    }

    private void requireDirectManager(HrService.Person actor, String employeeId) {
        Long count = jdbc.sql("SELECT COUNT(*) FROM accounts WHERE id = :employee AND company_id = :company AND manager_id = :manager AND role = 'EMPLOYEE'")
                .param("employee", employeeId).param("company", actor.companyId()).param("manager", actor.id())
                .query(Long.class).single();
        if (count == 0) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only access your own records or those of your direct reports.");
    }

    private void requireSelfOrAdmin(HrService.Person actor, String employeeId) {
        if (actor.role() == HrService.Role.COMPANY_ADMIN || actor.id().equals(employeeId)) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only access your own records or those of your company.");
    }

    private void requireAdmin(HrService.Person actor) {
        if (actor.role() != HrService.Role.COMPANY_ADMIN) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    private void ensureEmployee(HrService.Person actor) {
        if (actor.role() != HrService.Role.EMPLOYEE && actor.role() != HrService.Role.MANAGER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private String trimOrNull(String value) { return value == null || value.isBlank() ? null : value.strip(); }
    private static String id() { return UUID.randomUUID().toString(); }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }
}
