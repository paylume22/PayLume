# Low-level design

## Backend components

| Component | Responsibility |
| --- | --- |
| `com.workharbor.hr.security` | Spring Security form login, cookie sessions, CSRF, route roles, session administration, and former employee access |
| `HrController` | JSON input records, validation, business routes, and error mapping |
| `HrService` | Owner initialization, tenant-scoped JDBC queries, assignments, and state transitions |
| `RecruitmentController` | Recruitment HTTP routes, validated request records, and error responses |
| `RecruitmentService` | Candidate stage rules, tenant checks, interview scheduling, and transactional employee provisioning |
| `RecruitmentCandidateRepository` | Spring Data JPA derived queries for company-scoped lists and locked candidate lookups |
| `schema.sql` | Initial tables, tenant foreign keys, uniqueness, and indexes |

## Data model

```mermaid
erDiagram
    COMPANY ||--o{ ACCOUNT : contains
    COMPANY ||--o{ RECRUITMENT_CANDIDATE : owns
    RECRUITMENT_CANDIDATE o|--o| ACCOUNT : becomes
    COMPANY ||--o{ HOLIDAY : publishes
    COMPANY ||--o{ LEAVE_REQUEST : owns
    ACCOUNT o|--o{ ACCOUNT : supervises
    ACCOUNT ||--o{ LEAVE_REQUEST : submits
    ACCOUNT ||--o{ LEAVE_REQUEST : reviews
```

| Entity | Keys and stored data |
| --- | --- |
| Company | ID, display name, registration date |
| Account | ID, globally unique normalized email, name, BCrypt hash, role, optional company and reviewer |
| Holiday | ID, company, name, date. Date is unique within the company. |
| Leave request | ID, company, requester, reviewer, type, start and end, status, created and decided timestamps, optional review note |
| Company audit event | ID, company, actor, action, affected record ID and display label, timestamp |
| Company leave type | ID, company, display name, case-normalized unique name, and paid classification |
| Recruitment candidate | ID, company, name, email, position, stage, interview time and location, optional employee link, and creation time |

Composite foreign keys bind reporting lines, requesters, and reviewers to the same company. UUIDs are generated server-side. The leave indexes cover company and actor lookups ordered by creation time.

## Invariants and error handling

- Registration writes the company and its initial admin in one transaction.
- Candidate updates lock the row using the candidate ID and the signed-in company ID. This prevents simultaneous hiring requests from creating separate employment records. The database also verifies that any linked employee belongs to the same company. Recruitment uses the same data source and transaction as the existing JDBC provisioning and audit writes.
- Account email is trimmed and lowercased. BCrypt input is limited to 72 UTF-8 bytes. Changing a password ends the active session used for that change.
- Creating a leave request locks the requester’s account during overlap validation and insert. Pending and approved requests occupy their inclusive date ranges.
- The assigned reviewer is captured when a request is submitted. A scoped conditional update moves only Pending requests to Approved or Rejected. Repeated decisions return a conflict.
- Manager reassignment and leave submission synchronize on the employee row. A submission captures the manager at the time of its write. Holiday changes lock the affected record. Audited mutations and their history entries use the same transaction.
- Authorization failures use 401 for sign-in and 403 for role or CSRF failure. Business errors return a JSON message with 400, 404, or 409. Cross-company records are outside the caller’s scope and return 404 on record-level operations.
- The app uses date-only holiday and leave values. Database timestamps capture creation and decision instants.
- Requests capture the selected type’s ID, name, and paid classification. The startup schema adds these fields to an existing database and older requests keep their original type. The calendar combines company holidays with the authenticated employee’s or manager’s own pending and approved leave.

The [OpenAPI contract](openapi.yaml) describes payloads and status codes. The [smoke test](../deployment-and-setup/smoke-test.mjs) exercises role restrictions, the employee-to-manager and manager-to-admin paths, and isolation across two companies.
