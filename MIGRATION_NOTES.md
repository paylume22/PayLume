# Database access inventory

The database-access inventory was captured in task 1a for the incremental Spring Data JPA migration. Task 1b adds Flyway without changing table access. New code must use JPA; a table must not be read through `JdbcClient` and JPA in the same transaction. Existing access remains unchanged until that table is migrated in its own tested task.

## Runtime database setup

- `backend/src/main/resources/db/migration/V1__baseline.sql` is the Flyway baseline migration, copied from the pre-Flyway `schema.sql` definition. Fresh databases apply it. Existing non-empty databases without Flyway history are baselined at version 1 and do not replay it.
- Spring Boot SQL script initialization is disabled. Flyway is the sole schema initializer and records history in `flyway_schema_history`.
- Flyway uses PostgreSQL 18-compatible version 11.14.1. PostgreSQL 18 support is required because the Neon database backup identified its server as PostgreSQL 18.7.
- `application.properties` defaults to file-backed H2 (`jdbc:h2:file:./data/paylume`). Production can supply `DATABASE_JDBC_URL`, `DATABASE_USER`, and `DATABASE_PASSWORD`; PostgreSQL is a runtime dependency.
- Before task 1a, the integration test overrode the datasource to in-memory H2. Task 1a moved test infrastructure to PostgreSQL Testcontainers; task 1b uses PostgreSQL 18 to match the current Neon database major version.
- Spring JDBC is `spring-boot-starter-jdbc`; all application queries found in the inventory use `JdbcClient`. There is no `JdbcTemplate`, direct `java.sql.Connection`, JPA, repository, DAO, Flyway, or Liquibase usage.
- Services generally mark writes `@Transactional`; reads are not consistently marked `readOnly = true`. `JdbcClient` participates in the Spring-managed datasource transaction.
- IDs are UUID strings. Multi-tenant tables generally carry `company_id`; account email and reset/verification token hashes are globally unique lookup keys.

## Application access inventory

Company scoping below describes the predicates/joins used by the service for tenant-owned records. Identity and token lookups use globally unique email, account ID, or token hash; they must still resolve to a company account where the operation is company-only.

| File | Access purpose | Tables touched | Company-scope pattern |
| --- | --- | --- | --- |
| `CompanySetupService.java` | Company profile and logo read/write; setup changes and audit records | `companies`, `company_audit_events`, `accounts` | Company reads/writes use the authenticated `company_id`; audit events carry company and actor IDs. |
| `EmailVerificationService.java` | Create and consume email verification tokens; set account verification state | `accounts`, `email_verification_tokens` | Token hash is globally unique; account changes use the token’s account ID and require a company account. |
| `EmployeeService.java` | Employee profiles, org links, tasks/templates, documents, leave policies and balances, goals, reviews, development, history, absences | `accounts`, `employee_profiles`, `org_departments`, `org_teams`, `org_locations`, `onboarding_templates`, `onboarding_template_items`, `onboarding_tasks`, `employee_documents`, `leave_policies`, `company_leave_types`, `leave_requests`, `employee_leave_adjustments`, `employee_goals`, `performance_reviews`, `employee_development`, `employee_history`, `employee_absences`, `company_audit_events` | Employee reads and writes use authenticated company plus employee ID; organization and template lookups use company plus ID. Profile helper guards self/Owner access. Some shared account lookups use globally unique account ID and should retain explicit tenant verification during migration. |
| `HrService.java` | Registration, identity/role/member records, lifecycle, org assignments, leave requests/reviews, holidays, audit, onboarding | `accounts`, `companies`, `employee_profiles`, `employee_absences`, `employee_history`, `leave_requests`, `company_leave_types`, `holidays`, `company_audit_events`, `org_departments`, `org_teams`, `onboarding_templates`, `onboarding_template_items`, `onboarding_tasks` | Tenant lists and mutations use `company_id`; person queries use authenticated company plus ID. Registration and account-email collision checks are global by unique email/name/domain by design. The Platform Owner’s company list is platform-scoped. |
| `InvitationController.java` | List and resend team invitations | `account_invitations`, `accounts` | Invitation list/resend is scoped to the Owner’s `company_id`; account join also includes company. |
| `MfaService.java` | MFA enrollment, verification, recovery-code state | `accounts`, `mfa_recovery_codes` | MFA records are keyed by globally unique authenticated account ID; company data is not returned. |
| `OnboardingReminderService.java` | Find due tasks and send reminder email | `onboarding_tasks`, `accounts`, `companies` | Scheduler selects company/task relationships and task/account joins include company IDs. |
| `PasswordResetService.java` | Issue, resend, and consume password-reset/setup links; update invitations | `accounts`, `password_reset_tokens`, `account_invitations` | Token hash is globally unique; account update requires a company account and uses the token’s account ID. Invitation writes include company and account IDs. Rate limit is currently per account, not per IP. |
| `PayrollService.java` | Attendance, recurring pay components, settings, monthly runs/items, totals, and payslips | `attendance_records`, `accounts`, `employee_pay_components`, `payroll_settings`, `payroll_runs`, `payroll_run_items`, `employee_profiles`, `companies` | Payroll run/item queries and writes include company ID; employee and component queries combine company and employee IDs. Payslip access filters by company and employee unless the actor is the Company Owner. |
| `SecurityConfig.java` | Load login credentials and role state | `accounts` | Lookup uses the globally unique normalized email. Only credentials and account state are returned; tenant data is not loaded. |
| `SecuritySessionController.java` | List company account sessions and revoke sessions | `accounts` plus Spring Security `SessionRegistry` | Account list and lookup use the authenticated Owner’s company ID; session registry operations then use that account principal. |

There are no separate DAO classes. Controllers mostly delegate to these services; `SecurityConfig` and `InvitationController` contain direct `JdbcClient` access themselves.

## Characterization and isolation tests in task 1a

The PostgreSQL integration suite is intended to preserve existing behavior before schema or persistence changes:

1. Registration, email verification, MFA enrollment, guided setup, invitations, and Manager authorization.
2. Employee profile compensation persistence and activation.
3. Attendance creation and Manager/team visibility, including half-day LOP calculation.
4. Monthly payroll totals, configured Karnataka professional tax and LWF, recurring earning/deduction totals, draft adjustment, approval, and paid state.
5. Legacy totals-only payslip JSON field set and amounts, so later named payroll lines cannot silently alter payslips from old runs.
6. Employee-only payslip visibility and Manager/Employee denial of Owner payroll endpoints.
7. Leave request, review, and balance usage; attendance remains unchanged by approval in the current implementation (the future leave-to-attendance task will deliberately change this behavior).
8. Company A vs Company B profile, attendance, pay component, run/item, and payslip read/write isolation.
9. Fresh PostgreSQL schema creation through Flyway, plus a legacy-schema baseline check proving existing data remains and V1 is not re-executed.

All application data access in task 1a tests uses public API requests; tests do not seed data with raw SQL. The database engine is PostgreSQL 16 in Testcontainers.

## Migration cautions

- Preserve table and column names. Flyway must baseline the currently deployed PostgreSQL schema before applying additive migrations.
- Keep legacy payroll totals and payslip fields readable when separate named payroll lines are introduced. Paid historical runs are immutable snapshots.
- Keep every tenant repository/query company-scoped. For each migrated API, characterize both the allowed same-company operation and a cross-company denied/not-found operation.
- Do not combine JDBC and JPA writes/reads for a migrated table inside one transaction. Move the table’s full transactional access boundary together and retain PostgreSQL tests before committing.
- Before deploying Flyway against production, verify the datasource targets the PayLume database, take a custom-format `pg_dump`, inspect it with `pg_restore --list`, and restore it to a disposable database to validate recovery. Do not treat an archive listing alone as a complete restore test.
