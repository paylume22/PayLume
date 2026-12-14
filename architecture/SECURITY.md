# Security and access management

## Sign-in and sessions

- Spring Security authenticates accounts by normalized email. BCrypt hashes are stored in the database. Initial passwords require at least 12 characters and must fit the 72-byte BCrypt input limit. The platform owner is bootstrapped by deployment secrets.
- Authentication uses a server-side session with a 30-minute idle timeout. The cookie is HttpOnly and SameSite=Lax. HTTPS deployments use `SESSION_COOKIE_SECURE=true`. Signing out ends the current session. A password change expires the account’s browser sessions registered on the server. A service restart ends all in-memory sessions.
- Mutations require the session’s CSRF token. The React app and Swagger obtain it from the same origin just before a write. The security filter denies unmatched routes by default.

## Roles and company isolation

The [security package](../backend/src/main/java/com/workharbor/hr/security/) holds the Spring Security filter chain, session administration, the former employee access filter, and the password-reset IP limiter. `SecurityConfig` maps account roles to Spring Security authorities and defines the API route rules. Services then enforce company, employee, and reviewer access using the signed-in account. Recruitment loads a candidate by both candidate ID and company ID and returns 404 for a record outside the caller’s company. Composite foreign keys reinforce same-company reporting, reviewer assignments, and recruitment-to-employee links.

| Role | Access boundary |
| --- | --- |
| Platform Owner (`OWNER`) | Registered company names, registration dates, and member counts |
| Company Owner (`COMPANY_ADMIN`) | Own company recruitment, staff and organization, lifecycle changes, calendars and leave policies, assigned approvals, payroll, audit, and session administration |
| Manager (`MANAGER`) | Own employee workspace, own leave and pay records, direct reports, team attendance, and approvals assigned to the manager |
| Employee (`EMPLOYEE`) | Own profile and permitted records, onboarding tasks, attendance, holidays, leave, and published personal pay records |
| Former employee (`FORMER_EMPLOYEE`) | Own paid payslips and paid settlements during the company’s configured access window |

The React workspace uses role-specific navigation. Every API call still passes through Spring Security and the service’s record checks. Former employee access is checked against current employment status on protected requests so offboarding also affects existing sessions.

## API access tokens

JWT support is opt-in for API clients. The JWT contains an account and token-session identifier. The server checks the signature, issuer, audience, expiry, token session, and current account before applying the same route and data permissions as browser sessions. The JWT does not grant additional roles or workspace views.

Access tokens default to 15 minutes. A refresh session defaults to seven days from sign-in. Each successful refresh replaces the previous refresh secret without extending that deadline. Store refresh secrets in the API client's secure storage. WorkHarbor stores a hash of the refresh secret and can revoke the token session immediately. Account role changes, offboarding, password changes or resets, and Company Owner session revocation invalidate affected API sessions. Browser sign-in continues to use the session cookie and CSRF.

`X-Request-ID` links responses to server logs through MDC. The filter accepts a short identifier containing letters, digits, hyphens, or underscores and generates a UUID when it needs a replacement.

## Employee documents

A Company Owner can upload an offer-letter PDF to an employee's record. It appears in the employee's **My documents** with a PDF download. Contracts, tax forms, policy acknowledgements, payslips uploaded as documents, and other supported files can also be downloaded. Access is limited to the employee and their Company's Owner. Issued offer letters can be removed only by a Company Owner, subject to retention.

Monthly and final-settlement payslip PDF endpoints reuse the existing employee and company authorization rules and send private, non-cacheable attachments. Drafts and approved but unpaid records are unavailable as payslip PDFs. Former employees can download eligible documents during the configured read-only window. Payroll notifications contain the document type and pay period, with read status scoped to the signed-in employee.

Managers and Company Owners can select Employee in the workspace switch at the bottom of the sidebar. `GET /api/me` returns `workspaceViews` for navigation alongside the account's authenticated `role`. For example, a Manager gets `["MANAGER", "EMPLOYEE"]` as view choices. Attendance and its edit history support a self-only scope resolved from the signed-in account. The Company Owner account has no leave approver, so its personal view omits leave requests.

The server validates that a replacement manager belongs to the employee’s company and has the manager role. Reassignment affects new requests. Existing pending and decided requests retain their assigned reviewer.

## Audit history

The Company Owner can see their company’s 100 most recent administrative events. Events cover new company registration, staff account creation, manager changes, leave type creation, and holiday publishing, editing, and removal. Each event records the actor, timestamp, action, and affected record. The event and the underlying change commit together, so rejected or rolled-back changes produce no event. Existing records are preserved on upgrade and earlier administrative actions are absent from the log.

The audit log stores admin and record display names. Leave reasons and review notes, credentials, hashes, and session tokens are outside the log. Leave decisions retain their own record and timestamps. The application exposes a read endpoint and provides no endpoint to modify audit entries. Database administrators retain access according to their database privileges.

## Production controls

### Payroll identifiers at rest

The `app.security.payroll-encryption.enabled` feature flag enables AES-256-GCM at the JDBC boundary. Protected values are tied to the table, column, and record ID. The application applies the same role, ownership, masking, and reveal-audit rules to the decrypted values. Authorized bank exports contain payment-routing data and are sent with private, no-store cache headers.

The first enabled startup encrypts existing values and saves an encrypted key check in the same transaction. Later starts verify that key check, and an encrypted database cannot start with the flag off or a different key. [Migration and deployment steps](../deployment-and-setup/README.md#enable-payroll-field-encryption)

For real employee data, configure HTTPS, encrypted database storage, verified database TLS, secret rotation, backups with recovery tests, and alerts. Add MFA or SSO, account recovery and offboarding, abuse controls, and longer-term audit retention and access policies before a production rollout. A shared session store is required to scale across app instances, and password changes currently revoke the session used for the change.

[Deployment options](../deployment-and-setup/ENTERPRISE-HOSTING.md) · [Role requirements](../requirements/README.md)
