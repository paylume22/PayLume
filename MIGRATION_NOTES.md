# Database access notes

WorkHarbor uses Spring JDBC with `JdbcClient` and PostgreSQL. Spring Data JPA, Hibernate, and Flyway are not part of the runtime persistence stack. Keep the existing feature behavior and use the repository's JDBC access patterns for future work.

## Runtime schema

- `backend/src/main/resources/schema.sql` is the canonical schema. Spring Boot runs it on startup; statements use idempotent creation/add-column patterns and must preserve existing rows.
- There is no migration history table or versioned schema tool.
- Local development defaults to file-backed H2 (`jdbc:h2:file:./data/workharbor`). Production can supply `DATABASE_JDBC_URL`, `DATABASE_USER`, and `DATABASE_PASSWORD`; PostgreSQL is included at runtime.
- Services mark multi-step writes transactional. `JdbcClient` and repository operations use the same Spring datasource and transaction manager.
- IDs are UUID strings. Tenant-owned records carry `company_id`; queries for company data must include the authenticated company ID. A globally unique account email or token hash may be used for identity lookup, followed by company authorization where needed.

## JDBC code map

| File or package | Purpose | SQL access |
| --- | --- | --- |
| `CompanySetupService.java` | Company profile, logo, setup, audit events | Explicit parameterized `JdbcClient` operations |
| `EmployeeService.java` | Employee records, organization, onboarding, documents, leave, goals, reviews, development and history | JDBC-backed repositories for entity CRUD; `JdbcClientExecutor` for joined projections |
| `HrService.java` | Registration, accounts, roles, lifecycle, leave, holidays and audit | JDBC-backed repositories for entity CRUD; `JdbcClientExecutor` for joined projections |
| `PayrollService.java` | Attendance, payroll runs and items, adjustments, payslips and settlement | JDBC-backed repositories for entity CRUD; `JdbcClientExecutor` for aggregate/projection queries |
| `AccountSetupService.java` | Account setup links and password reset tokens | JDBC-backed repositories; token hashes are parameterized lookups |
| `SecurityConfig.java` | Sign-in account lookup | JDBC-backed account repository |
| `SecuritySessionController.java` | Company account list and session revocation | JDBC-backed account repository plus Spring Security `SessionRegistry` |
| `backend/src/main/java/com/workharbor/hr/repository/` | Typed repository contracts used by services | Registered by `JdbcRepositoryRegistrar`; CRUD and derived predicates execute through `JdbcClient` |
| `persistence/JdbcRepositoryFactory.java` | Maps the plain model classes and repository method predicates to bound SQL | `JdbcClient`; no EntityManager or ORM |
| `JdbcClientExecutor.java` | Maps explicit SQL projections to DTO records | `JdbcClient` |

Repository predicate methods that handle tenant-owned records include `companyId` in their method name and arguments. Review company scope whenever adding a repository method or query. Explicit SQL joins in services also include company predicates on tenant records.

## Development and tests

Full database testing is deferred until feature development is complete, as requested. When that phase begins, run the backend suite against PostgreSQL using the configured test database variables. Do not point destructive or isolated test setup at the live production database.

## Change cautions

- Keep table and column names stable. Schema changes must be additive and idempotent through `schema.sql`.
- Preserve legacy payroll totals and payslip fields when adding named payroll lines. Paid historical runs are immutable snapshots.
- Keep all company reads and writes scoped by `company_id`.
- Keep bank, PAN, and document encryption, salary-access logging, email verification enforcement, proxy-safe IP handling, and the full test run in the end-of-development hardening pass.
- Before any hosted schema change, verify the datasource target and take a backup. Keep database URLs and credentials out of source control and logs.
