# Security and access management

## Sign-in and sessions

- Spring Security authenticates accounts by normalized email. BCrypt hashes are stored in the database. Initial passwords require at least 12 characters and must fit the 72-byte BCrypt input limit. The platform owner is bootstrapped by deployment secrets.
- Authentication uses a server-side session with a 30-minute idle timeout. The cookie is HttpOnly and SameSite=Lax. HTTPS deployments use `SESSION_COOKIE_SECURE=true`. Signing out or changing a password ends the current session. A service restart ends all in-memory sessions.
- Mutations require the session’s CSRF token. The React app and Swagger obtain it from the same origin just before a write. The security filter denies unmatched routes by default.

## Roles and company isolation

The API checks role permissions before business logic runs. Database queries derive company membership from the signed-in account. Clients can choose a record identifier, and the server resolves it within that company. Composite foreign keys also enforce same-company reporting and reviewer assignments.

| Role | Access boundary |
| --- | --- |
| Platform owner | Registered company names, registration dates, and member counts |
| Company Owner (`COMPANY_ADMIN`) | Own company directory, staff provisioning and employee manager assignment, holiday calendar, audit log, and reviews assigned to that account |
| Manager | Own company holiday calendar, own leave, and reviews assigned to that account |
| Employee | Own company holiday calendar and own leave history |

The server validates that a replacement manager belongs to the employee’s company and has the manager role. Reassignment affects new requests. Existing pending and decided requests retain their assigned reviewer.

## Audit history

The Company Owner can see their company’s 100 most recent administrative events. Events cover new company registration, staff account creation, manager changes, leave type creation, and holiday publishing, editing, and removal. Each event records the actor, timestamp, action, and affected record. The event and the underlying change commit together, so rejected or rolled-back changes produce no event. Existing records are preserved on upgrade and earlier administrative actions are absent from the log.

The audit log stores admin and record display names. Leave reasons and review notes, credentials, hashes, and session tokens are outside the log. Leave decisions retain their own record and timestamps. The application exposes a read endpoint and provides no endpoint to modify audit entries. Database administrators retain access according to their database privileges.

## Production controls

For real employee data, configure HTTPS, encrypted database storage, verified database TLS, secret rotation, backups with recovery tests, and alerts. Add MFA or SSO, account recovery and offboarding, abuse controls, and longer-term audit retention and access policies before a production rollout. A shared session store is required to scale across app instances, and password changes currently revoke the session used for the change.

[Deployment options](../deployment-and-setup/ENTERPRISE-HOSTING.md) · [Role requirements](../requirements/README.md)
