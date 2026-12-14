# Product requirements

## Roles and access

| Action | Platform owner | Company Owner | Manager | Employee |
| --- | --- | --- | --- | --- |
| See registered companies and account counts | Yes | | | |
| Create managers and employees in own company | | Yes | | |
| Add candidates, shortlist, schedule interviews, record offers, and start onboarding | | Yes | | |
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
| Recover an account password by email | Deferred | Deferred | Deferred | Deferred |

Company registration collects the company name, Company Owner’s name, work email, password and confirmation, and acceptance of the Terms of Service and Privacy Policy. It creates the initial Company Owner account (internally assigned the `COMPANY_ADMIN` permission role), then signs the owner in without requiring email verification or SMTP delivery. The platform owner account is created from deployment settings. Each login email belongs to one account across the platform. Registration checks for an exact company-name match and a matching business email domain without disclosing existing company details; a possible match directs the user to sign in or ask the existing Company Owner for an invitation.

## Core workflows

1. A company representative registers a workspace, accepts the Terms of Service and Privacy Policy, and becomes its Company Owner.
2. Guided setup collects country and time zone, and can collect industry, company size, business address, website, and company logo. The logo is available for payslip branding. Legal name and payroll currency are collected later in payroll settings.
2a. Guided setup tracks progress across the company profile, organization, first team members, leave settings, and a review step. The Owner can skip optional setup steps and return later, then explicitly confirm the setup summary.
2b. The current setup step is saved in the company record. If the Owner signs out or closes the browser, the next sign-in resumes at that step. After setup, the dashboard shows incomplete profile, organization, first-team, and leave-policy tasks with links to finish them.
3. The Company Owner can create departments, locations, teams, managers, and employees during setup or later using one team-member form with role assignment. Employees report to an active Manager when available; otherwise the Owner can temporarily receive their approvals and reassign them later. A manager’s own reviewer is the Company Owner. Managers can also add employees, who are automatically assigned to that Manager; the Manager can see only their own direct reports in the People page.
3a. Team-member records can include a job title, department, team, location, and reporting manager. The organization view previews reporting lines. Company Owners can define reusable onboarding task and document templates by role and optional department; generated items include an assignee and due date. Assigned users see their tasks. Email reminders are deferred.
3b. Company Owners can import up to 100 team members from a CSV. The interface previews rows and validation before explicit confirmation; imported accounts receive a password setup link rather than credentials in the CSV.
3c. Team-member creation generates a one-time account setup link. The Company Owner copies and shares it directly; WorkHarbor does not send email. The invitee uses the link to set a password. This does not verify the email address.
3d. The team page shows the built-in role permission matrix before account creation. Company Owners can choose reporting managers and see reporting lines in the organization preview; authorization is checked on the server for protected actions.
3e. Company Owners track candidates in Recruitment by name, email, position, and stage. Shortlisting enables interview scheduling, recording an offer enables hiring, and hiring creates one employee record in onboarding with an account setup link. A candidate is visible only to their own Company Owner.
4. The Company Owner publishes holidays and company members view them by year.
5. The employee submits a leave type and an inclusive date range. The request appears in the assigned manager’s approval queue with a Pending status.
6. The assigned reviewer approves or rejects it, optionally adding a note. The requester sees the updated decision in My Leave.
7. The Company Owner creates an employee onboarding record with planned start date, job title, department, and reporting manager, assigns onboarding tasks, adds required documents, then activates the employee on or after the start date.
8. Company Owners maintain each employee’s personal and emergency contact details, employment type, department, team, location, probation date, and compensation details. Employees can update their own contact details.
9. Company Owners configure paid leave allowances, accrual, carryover, and adjustments. Employees can view their balances and request leave; approved leave reduces the balance.
10. Company Owners record reviews and development items, and employees can view their own goals, reviews, training, certifications, and skills.
11. The Company Owner can place an active employee on a leave of absence with a planned return date, record their return, offboard them, and later rehire them into onboarding. Employment events and absence history remain available.
12. Employees can access their own documents and download their payslips and tax forms when those files are uploaded by an authorized user.
12. Email-based password recovery is deferred. A team member who has not set a password asks the Company Owner to generate a fresh one-time setup link. Recovery for a locked-out Company Owner is deferred.
13. Company Owners can review account session activity and revoke all active sessions for another account. Changes to company profile/logo, onboarding templates, role assignments, and reporting relationships are recorded in company audit history.
14. **Deferred until the hardening pass:** Company Owners, Managers, and the Platform Owner may enroll an authenticator app, verify a TOTP code at sign-in, and use one-time recovery codes. MFA secrets must be encrypted with a deployment-provided key.

## Acceptance criteria

- Registration requires a company name, Company Owner’s name, unique work email, password confirmation, and checked Terms of Service and Privacy Policy boxes. The password and confirmation must match, and the accepted draft policy versions and timestamps are recorded.
- Company registration does not require email verification. Registration checks exact company-name duplicates and business-domain matches without returning company identity; the user is directed to sign in or request an Owner invitation to join an existing workspace.
- The registering user is shown as Company Owner, receives company-wide administration access, and is taken to guided setup before the dashboard. Country and time zone are required to finish setup; organization items and initial team members can be added now or later.
- Guided setup collects the company profile (country, time zone, optional industry, size, address, and website) and supports an optional PNG/JPEG/WebP logo up to 5 MB. The Company Owner can change the profile or logo later. The saved logo is available for future payslip branding.
- Payroll legal name and currency are not required during registration; the Company Owner can enter them in payroll settings.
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
- Creating a Manager or Employee generates a random server-side password and one-time password-setup link. The Company Owner copies and shares the link; no email is sent. Using the link sets the password and marks the invitation accepted. Email ownership verification is not performed.
- **Deferred until the hardening pass:** MFA enrollment and enforcement for Owners, Managers, and the Platform Owner, including TOTP verification, recovery codes, encryption-key configuration, and MFA lockout.
- Reporting previews show each person's assigned manager. Team-member creation supports job title, department, team, and location assignments.
- Onboarding templates can be scoped by role and department and contain task or document checklist items, an assignee role, and a due-day offset. Generated items appear in the assigned user's dashboard. Email reminders are deferred.
- CSV import validates a preview of up to 100 rows, requires explicit confirmation, and sends password setup links instead of including passwords in the file.
- Audit history records company profile/logo changes, role changes, reporting assignments, and onboarding template changes.
- Each company can publish one holiday per date.
- Annual, casual, sick, personal, unpaid, and other leave are built in. The Company Owner can add a custom name, pay classification, annual allowance, monthly accrual, carryover limit, and effective date. The owner can adjust individual balances with a reason. Approved requests reduce the current-year balance by inclusive calendar days.
- The month calendar shows company holidays and the signed-in user's own pending and approved requests. Leave forms can start with the calendar's selected date.
- End dates must fall on or after start dates. A request cannot overlap the same requester’s pending or approved leave.
- The assigned reviewer can decide a request once. Earlier rejected requests do not block a new request for the same dates.
- Type and date range are required. Reviewers can leave a note visible to the requester.
- The API verifies role and record access on every request. Browser writes require a CSRF token.
- Account setup links use random one-time tokens stored as hashes, expire after 30 minutes, and are limited to three generations per account in 15 minutes. Email-based password recovery is deferred; no SMTP configuration is used.
- Company logos accept PNG, JPEG, or WebP up to 5 MB. Upload is optional during guided setup and can be changed later. Registration requires acceptance of the Terms of Service and Privacy Policy versions shown.

## Release scope and limitations

This release includes duplicate-workspace checks, persistent guided setup, manually shared team setup links, employee records, lifecycle history, onboarding tasks, organization records, document access, performance and development records, employee self-service, leave policies and balances, CSV team import, company audit history, attendance registers, monthly payroll preparation, Karnataka professional tax calculations, optional owner-confirmed LWF contributions, and employee payslips. Company registration does not require email verification. Outbound email, email-based password recovery, onboarding reminder delivery, and MFA are deferred during feature development. Payroll preparation is not statutory filing or remittance. PF/ESI eligibility, income tax computation, benefits, bank disbursement, custom roles, document encryption at rest, cancellation, multi-stage approvals, and jurisdiction-specific holiday rules remain future scope. Uploaded documents are access-controlled and stored in the application database; administrators must apply their deployment’s database backup, encryption, and retention controls.
