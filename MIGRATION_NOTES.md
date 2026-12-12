# Database access inventory

The application uses Spring Data JPA for persistence. Token tables use JPA entities and repositories; complex projections and existing business queries use parameterized native SQL through `JpaQueryExecutor` and the JPA `EntityManager`. No application service uses `JdbcClient`, and no schema migration framework is used.

## Runtime database setup

- `backend/src/main/resources/schema.sql` is the canonical idempotent schema definition. It creates missing tables and adds supported missing columns with `IF NOT EXISTS` when the application starts.
- Spring Boot SQL script initialization runs on every startup. There is no migration history table or versioned schema migration tool; the schema script must remain safe to re-run and must not drop or rewrite existing data.
- `application.properties` defaults to file-backed H2 (`jdbc:h2:file:./data/paylume`). Production can supply `DATABASE_JDBC_URL`, `DATABASE_USER`, and `DATABASE_PASSWORD`; PostgreSQL is a runtime dependency.
- PostgreSQL integration tests connect to the configured Neon development server using `PAYLUME_TEST_DATABASE_JDBC_URL`, `PAYLUME_TEST_DATABASE_USER`, and `PAYLUME_TEST_DATABASE_PASSWORD`. Each test run creates a unique schema and drops only that schema afterward. The tests do not pin a PostgreSQL server major version or use a local container image; the exact version is the server reported by `SHOW server_version` on the configured Neon branch.
- Run those integration tests with `mvn -f backend/pom.xml test` after setting all three `PAYLUME_TEST_DATABASE_*` variables. The container image build compiles test sources but skips test execution because its build environment does not receive the isolated Neon test credentials.
- Spring Data JPA is the application persistence layer. `mfa_recovery_codes` and `password_reset_tokens` use JPA repositories; parameterized native queries run through `JpaQueryExecutor`. Company registration does not use email-verification tokens. There is no direct JDBC client or `java.sql.Connection` in production code.
- Services generally mark writes `@Transactional`; reads are not consistently marked `readOnly = true`. JPA queries participate in the Spring-managed datasource transaction.
- IDs are UUID strings. Multi-tenant tables generally carry `company_id`; account email and password-reset token hashes are globally unique lookup keys.

## Application access inventory

Company scoping below describes the predicates/joins used by the service for tenant-owned records. Identity and token lookups use globally unique email, account ID, or token hash; they must still resolve to a company account where the operation is company-only.

| File | Access purpose | Tables touched | Company-scope pattern |
| --- | --- | --- | --- |
| `CompanySetupService.java` | Company profile and logo read/write; setup changes and audit records | `companies`, `company_audit_events`, `accounts` | Company reads/writes use the authenticated `company_id`; audit events carry company and actor IDs. |
| `EmployeeService.java` | Employee profiles, org links, tasks/templates, documents, leave policies and balances, goals, reviews, development, history, absences | `accounts`, `employee_profiles`, `org_departments`, `org_teams`, `org_locations`, `onboarding_templates`, `onboarding_template_items`, `onboarding_tasks`, `employee_documents`, `leave_policies`, `company_leave_types`, `leave_requests`, `employee_leave_adjustments`, `employee_goals`, `performance_reviews`, `employee_development`, `employee_history`, `employee_absences`, `company_audit_events` | Employee reads and writes use authenticated company plus employee ID; organization and template lookups use company plus ID. Profile helper guards self/Owner access. Some shared account lookups use globally unique account ID and should retain explicit tenant verification during migration. |
| `HrService.java` | Registration, identity/role/member records, lifecycle, org assignments, leave requests/reviews, holidays, audit, onboarding | `accounts`, `companies`, `employee_profiles`, `employee_absences`, `employee_history`, `leave_requests`, `company_leave_types`, `holidays`, `company_audit_events`, `org_departments`, `org_teams`, `onboarding_templates`, `onboarding_template_items`, `onboarding_tasks` | Tenant lists and mutations use `company_id`; person queries use authenticated company plus ID. Registration and account-email collision checks are global by unique email/name/domain by design. The Platform Owner’s company list is platform-scoped. |
| `InvitationController.java` | List and resend team invitations | `account_invitations`, `accounts` | Invitation list/resend is scoped to the Owner’s `company_id`; account join also includes company. |
| `MfaService.java` | MFA enrollment, verification, recovery-code state | `accounts`, `mfa_recovery_codes` | Recovery codes use `MfaRecoveryCodeRepository`; account MFA settings and recovery-code lookups are keyed by the authenticated account. Company data is not returned. |
| `OnboardingReminderService.java` | Find due tasks and send reminder email | `onboarding_tasks`, `accounts`, `companies` | Scheduler selects company/task relationships and task/account joins include company IDs. |
| `PasswordResetService.java` | Issue, resend, and consume password-reset/setup links; update invitations | `accounts`, `password_reset_tokens`, `account_invitations` | Token hash is globally unique; account update requires a company account and uses the token’s account ID. Invitation writes include company and account IDs. Reset requests are limited to 3 per account and 10 per source IP per 15 minutes; a successful reset expires the account’s other active sessions after commit. |
| `PayrollService.java` | Attendance, recurring pay components, settings, monthly runs/items, totals, and payslips | `attendance_records`, `accounts`, `employee_pay_components`, `payroll_settings`, `payroll_runs`, `payroll_run_items`, `employee_profiles`, `companies` | Payroll run/item queries and writes include company ID; employee and component queries combine company and employee IDs. Payslip access filters by company and employee unless the actor is the Company Owner. |
| `SecurityConfig.java` | Load login credentials and role state | `accounts` | Lookup uses the globally unique normalized email. Only credentials and account state are returned; tenant data is not loaded. |
| `SecuritySessionController.java` | List company account sessions and revoke sessions | `accounts` plus Spring Security `SessionRegistry` | Account list and lookup use the authenticated Owner’s company ID; session registry operations then use that account principal. |

Most controllers delegate to these services. `SecurityConfig` and `InvitationController` use `JpaQueryExecutor`. `MfaRecoveryCodeRepository` and `PasswordResetTokenRepository` are Spring Data repositories; the other complex service queries use JPA native SQL.

## Characterization and isolation tests in task 1a

The PostgreSQL integration suite is intended to preserve existing behavior before schema or persistence changes:

1. Registration without email verification, MFA enrollment, guided setup, invitations, and Manager authorization.
2. Employee profile compensation persistence and activation.
3. Attendance creation and Manager/team visibility, including half-day LOP calculation.
4. Monthly payroll totals, configured Karnataka professional tax and LWF, recurring earning/deduction totals, draft adjustment, approval, and paid state.
5. Legacy totals-only payslip JSON field set and amounts, so later named payroll lines cannot silently alter payslips from old runs.
6. Employee-only payslip visibility and Manager/Employee denial of Owner payroll endpoints.
7. Leave request, review, and balance usage; attendance remains unchanged by approval in the current implementation (the future leave-to-attendance task will deliberately change this behavior).
8. Company A vs Company B profile, attendance, pay component, run/item, and payslip read/write isolation.
9. Idempotent PostgreSQL schema initialization: run `schema.sql` on a fresh schema and again after inserting legacy data, confirming the existing row remains.

Workflow characterization tests use public API requests against the isolated test schema. The schema initialization test uses a second isolated schema within the same Neon `PayLume` database.

## Schema update cautions

- Preserve table and column names. Schema changes must be additive and idempotent so the startup script can update the single configured database without dropping existing data.
- Keep legacy payroll totals and payslip fields readable when separate named payroll lines are introduced. Paid historical runs are immutable snapshots.
- Keep every tenant repository/query company-scoped. For each migrated API, characterize both the allowed same-company operation and a cross-company denied/not-found operation.
- Keep all writes within JPA-managed transactions and retain PostgreSQL tests before committing.
- Before deploying schema changes to the hosted database, verify the datasource target and take a backup. Keep the database URL and credentials out of source control and logs.
