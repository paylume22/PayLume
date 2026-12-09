# Product requirements

## Roles and access

| Action | Platform owner | Company Owner | Manager | Employee |
| --- | --- | --- | --- | --- |
| See registered companies and account counts | Yes | | | |
| Create managers and employees in own company | | Yes | | |
| Temporarily receive employee approvals until a Manager is available | | Yes | | |
| Change Manager/Employee roles and permissions | | Yes | | |
| Add employees assigned to self and view own direct reports | | | Yes | |
| View employee records | All company employees | Assigned direct reports | Own record |
| View employee documents | All company employee files | Own files | Own files |
| Manage company settings and leave policies | Yes | | |
| Approve leave requests | Requests assigned to Owner | Requests assigned to Manager | |
| Activate onboarding employees and offboard employees | | Yes | | |
| Manage employee contact, emergency, employment, compensation, and organization details | | Yes | | Own contact details |
| Maintain departments, teams, and locations | | Yes | | |
| Create and complete onboarding tasks | | Yes | Assigned tasks | Own assigned tasks |
| Upload and access employee documents | | Yes | Own documents | Own documents |
| Configure leave policies and adjust balances | | Yes | | |
| View leave balances and employment history | | Yes | Own history | Own history |
| Manage employee goals, reviews, training, certifications, and skills | | Yes | Own goals and reviews | Own goals and development |
| Publish, edit, or remove company holidays | | Yes | | |
| Reassign an employee’s manager within the company | | Yes | | |
| View recent company audit events | | Yes | | |
| View own company’s holiday calendar | | Yes | Yes | Yes |
| View own leave on the month calendar | | | Yes | Yes |
| Add custom paid or unpaid leave types | | Yes | | |
| Submit leave and view own status | | | Yes | Yes |
| Decide requests assigned to this account | | Yes | Yes | |
| Change own password | Yes | Yes | Yes | Yes |
| Request an email password reset | Company accounts | Yes | Yes | Yes |

Company registration collects the company name, Company Owner’s name, work email, password and confirmation, and acceptance of the Terms of Service and Privacy Policy. It creates the initial Company Owner account (internally assigned the `COMPANY_ADMIN` permission role) and sends a one-time email verification link; sign-in is disabled until verification succeeds. The platform owner account is created from deployment settings. Each login email belongs to one account across the platform. Registration checks for an exact company-name match and a matching business email domain without disclosing existing company details; a possible match directs the user to sign in or ask the existing Company Owner for an invitation.

## Core workflows

1. A company representative registers a workspace, accepts the Terms of Service and Privacy Policy, and becomes its Company Owner.
2. Guided setup collects country and time zone, and can collect industry, company size, business address, website, and company logo. The logo is saved for future payslip branding. Legal name, tax or registration IDs, and payroll currency are deferred until payroll setup.
2a. Guided setup tracks progress across the company profile, organization, first team members, leave settings, and a review step. The Owner can skip optional setup steps and return later, then explicitly confirm the setup summary.
2b. The current setup step is saved in the company record. If the Owner signs out or closes the browser, the next sign-in resumes at that step. After setup, the dashboard shows incomplete profile, organization, first-team, and leave-policy tasks with links to finish them.
3. The Company Owner can create departments, locations, teams, managers, and employees during setup or later using one team-member form with role assignment. Employees report to an active Manager when available; otherwise the Owner can temporarily receive their approvals and reassign them later. A manager’s own reviewer is the Company Owner. Managers can also add employees, who are automatically assigned to that Manager; the Manager can see only their own direct reports in the People page.
3a. Team-member records can include a job title, department, team, location, and reporting manager. The organization view previews reporting lines. Company Owners can define reusable onboarding task and document templates by role and optional department; generated items include an assignee and due date. Assigned users see their tasks, and overdue items trigger email reminders.
3b. Company Owners can import up to 100 team members from a CSV. The interface previews rows and validation before explicit confirmation; imported accounts receive a password setup link rather than credentials in the CSV.
3c. Team member creation sends the invited Manager or Employee a one-time account setup link. Company Owners can review invitation delivery/acceptance status and resend a link. Following the link verifies the invitee’s email and lets them set a password.
3d. The team page shows the built-in role permission matrix before account creation. Company Owners can choose reporting managers and see reporting lines in the organization preview; authorization is checked on the server for protected actions.
4. The Company Owner publishes holidays and company members view them by year.
5. The employee submits a leave type and an inclusive date range. The request appears in the assigned manager’s approval queue with a Pending status.
6. The assigned reviewer approves or rejects it, optionally adding a note. The requester sees the updated decision in My Leave.
7. The Company Owner creates an employee onboarding record with planned start date, job title, department, and reporting manager, assigns onboarding tasks, adds required documents, then activates the employee on or after the start date.
8. Company Owners maintain each employee’s personal and emergency contact details, employment type, department, team, location, probation date, and compensation details. Employees can update their own contact details.
9. Company Owners configure paid leave allowances, accrual, carryover, and adjustments. Employees can view their balances and request leave; approved leave reduces the balance.
10. Company Owners record reviews and development items, and employees can view their own goals, reviews, training, certifications, and skills.
11. The Company Owner can place an active employee on a leave of absence with a planned return date, record their return, offboard them, and later rehire them into onboarding. Employment events and absence history remain available.
12. Employees can access their own documents and download their payslips and tax forms when those files are uploaded by an authorized user.
12. A company account holder who cannot sign in can request a one-time reset link by email. The link expires after 30 minutes and can be used once. The response does not reveal whether the email is registered.
13. Company Owners can review account session activity and revoke all active sessions for another account. Changes to company profile/logo, onboarding templates, role assignments, and reporting relationships are recorded in company audit history.
14. Company Owners, Managers, and the Platform Owner must enroll an authenticator app and verify a TOTP code at sign-in. The app issues one-time recovery codes and temporarily locks MFA verification after repeated failed codes. MFA secrets are encrypted with a deployment-provided key.

## Acceptance criteria

- Registration requires a company name, Company Owner’s name, unique work email, password confirmation, and checked Terms of Service and Privacy Policy boxes. The password and confirmation must match, and the accepted draft policy versions and timestamps are recorded.
- Company Owner email must be verified through a one-time link before sign-in. Verification links expire after 24 hours, can be resent with a generic response, and are rate-limited. Registration checks exact company-name duplicates and business-domain matches without returning company identity; the user is directed to sign in or request an Owner invitation to join an existing workspace.
- The registering user is shown as Company Owner, receives company-wide administration access, and is taken to guided setup before the dashboard. Country and time zone are required to finish setup; organization items and initial team members can be added now or later.
- Guided setup collects the company profile (country, time zone, optional industry, size, address, and website) and supports an optional PNG/JPEG/WebP logo up to 5 MB. The Company Owner can change the profile or logo later. The saved logo is available for future payslip branding.
- Payroll legal name, tax or registration identifiers, and payroll currency are not required during company registration; collect them when payroll configuration is implemented.
- Platform owners see registration summaries. Employee, holiday, and leave records stay within their company and the actor’s permission scope.
- The server rejects a manager assignment from another company.
- Managers can create employee accounts only, and the server assigns each created employee to that Manager regardless of a submitted manager ID. Managers can list only their own direct reports; they cannot create managers or perform Company Owner lifecycle actions.
- The Company Owner can assign Manager or Employee roles from the shared team-member form. If there is no active Manager, the Owner can be assigned temporarily as an employee’s approver, then reassign the employee later.
- The Company Owner can change a Manager or Employee role from the team directory. The Company Owner and Platform Owner roles cannot be reassigned. Demoting a Manager requires choosing an active replacement Manager or the Company Owner; the Manager’s active direct reports and pending leave approvals are reassigned in the same transaction. Offboarded accounts cannot be changed.
- A role change is audited, recorded in employment history, and invalidates the affected account’s existing sessions so old permissions do not remain active.
- Role permissions are enforced by the backend as well as reflected in the interface: Company Owners manage company-wide records and settings; Managers can add Employees to their own teams and review requests assigned to them; Employees use their own self-service features. Document access remains limited to the Company Owner or the individual account holder.
- Changing an employee’s manager routes future leave requests to the new manager. Existing requests remain with the reviewer assigned at submission.
- Employees move through Onboarding, Active, and Offboarded states. Offboarded employees cannot sign in or submit future leave, and remain visible in the directory with their employment dates and reason.
- Employees can move between Active and On Leave, return to Active, and later be Offboarded or Rehired into Onboarding. Leave of absence dates and lifecycle changes are recorded in employment history.
- Only the Company Owner can activate onboarding employees or offboard active employees. Offboarding requires a reason and a date no earlier than the start date.
- The Company Owner can see the latest 100 administrative events for their company, including holiday and reporting changes.
- Company Owners can view account session counts and latest activity and revoke a selected account's sessions; self-revocation is blocked to prevent accidental lockout.
- Guided setup shows progress and a confirmation summary; optional organization, team-member, and leave-policy steps may be skipped and completed later.
- Guided setup progress persists across sessions. Once setup is complete, the Company Owner dashboard links to unfinished profile, organization, team invitation, and leave-policy items.
- Creating a Manager or Employee generates a random server-side password and sends a one-time password-setup link. Company Owners can review invitation status and resend unaccepted or failed invitations; accepting the link verifies the team member’s email and marks the invitation accepted.
- Owners, Managers, and the Platform Owner cannot access protected API operations until MFA is enrolled and the current session passes a TOTP challenge. MFA secrets are AES-GCM encrypted with `PAYLUME_MFA_ENCRYPTION_KEY`; ten one-time recovery codes are shown on enrollment, codes are single-use, and repeated failed codes trigger a temporary lockout.
- Reporting previews show each person's assigned manager. Team-member creation supports job title, department, team, and location assignments.
- Onboarding templates can be scoped by role and department and contain task or document checklist items, an assignee role, and a due-day offset. Generated items appear in the assigned user's dashboard, and overdue items receive at most one reminder attempt per company-local day.
- CSV import validates a preview of up to 100 rows, requires explicit confirmation, and sends password setup links instead of including passwords in the file.
- Audit history records company profile/logo changes, role changes, reporting assignments, and onboarding template changes.
- Each company can publish one holiday per date.
- Annual, casual, sick, personal, unpaid, and other leave are built in. The Company Owner can add a custom name, pay classification, annual allowance, monthly accrual, carryover limit, and effective date. The owner can adjust individual balances with a reason. Approved requests reduce the current-year balance by inclusive calendar days.
- The month calendar shows company holidays and the signed-in user's own pending and approved requests. Leave forms can start with the calendar's selected date.
- End dates must fall on or after start dates. A request cannot overlap the same requester’s pending or approved leave.
- The assigned reviewer can decide a request once. Earlier rejected requests do not block a new request for the same dates.
- Type and date range are required. Reviewers can leave a note visible to the requester.
- The API verifies role and record access on every request. Browser writes require a CSRF token.
- Password reset links use random one-time tokens stored as hashes, expire after 30 minutes, and are limited to three requests per account in 15 minutes. SMTP settings must be configured for delivery.
- Company logos accept PNG, JPEG, or WebP up to 5 MB. Upload is optional during guided setup and can be changed later. Registration requires acceptance of the Terms of Service and Privacy Policy versions shown.

## Release scope and limitations

This release includes company email verification, duplicate-workspace checks, persistent guided setup, team invitations and resend status, enforced MFA, employee records, lifecycle history, templated onboarding tasks and reminders, organization records, document access, performance and development records, self-service, leave policies and balances, CSV team import, company audit history, and Owner session review/revocation. Company-logo storage is available for future payslip branding. Leave accrual and usage use calendar days and current-year calculations. Payroll calculations, tax filing, benefits administration, custom roles, document encryption at rest, cancellation, multi-stage approvals, and jurisdiction-specific holiday rules are future scope. Uploaded documents are access-controlled and stored in the application database; administrators must apply their deployment’s database backup, encryption, and retention controls. SMTP must be configured for verification and invitations. `PAYLUME_MFA_ENCRYPTION_KEY` must be configured as a stable secret before Owners or Managers can pass MFA enrollment.
