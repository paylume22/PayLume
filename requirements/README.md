# Product requirements

## Roles and access

| Action | Platform owner | Company admin | Manager | Employee |
| --- | --- | --- | --- | --- |
| See registered companies and account counts | Yes | | | |
| Create managers and employees in own company | | Yes | | |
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

Company registration creates the initial company admin account. The platform owner account is created from deployment settings. Each login email belongs to one account across the platform.

## Core workflows

1. A company representative registers a workspace and becomes its company admin.
2. The admin creates a manager, then creates an employee and assigns that manager. A manager’s own reviewer is the company admin who created the account.
3. The admin publishes holidays and company members view them by year.
4. The employee submits a leave type and an inclusive date range. The request appears in the assigned manager’s approval queue with a Pending status.
5. The assigned reviewer approves or rejects it, optionally adding a note. The requester sees the updated decision in My Leave.
6. The admin creates an employee onboarding record with planned start date, job title, department, and reporting manager, assigns onboarding tasks, adds required documents, then activates the employee on or after the start date.
7. Admins maintain each employee’s personal and emergency contact details, employment type, department, team, location, probation date, and compensation details. Employees can update their own contact details.
8. Admins configure paid leave allowances, accrual, carryover, and adjustments. Employees can view their balances and request leave; approved leave reduces the balance.
9. Admins record reviews and development items, and employees can view their own goals, reviews, training, certifications, and skills.
10. The admin can place an active employee on a leave of absence with a planned return date, record their return, offboard them, and later rehire them into onboarding. Employment events and absence history remain available.
11. Employees can access their own documents and download their payslips and tax forms when those files are uploaded by an authorized user.
12. A company account holder who cannot sign in can request a one-time reset link by email. The link expires after 30 minutes and can be used once. The response does not reveal whether the email is registered.

## Acceptance criteria

- Platform owners see registration summaries. Employee, holiday, and leave records stay within their company and the actor’s permission scope.
- The server rejects a manager assignment from another company.
- Changing an employee’s manager routes future leave requests to the new manager. Existing requests remain with the reviewer assigned at submission.
- Employees move through Onboarding, Active, and Offboarded states. Offboarded employees cannot sign in or submit future leave, and remain visible in the directory with their employment dates and reason.
- Employees can move between Active and On Leave, return to Active, and later be Offboarded or Rehired into Onboarding. Leave of absence dates and lifecycle changes are recorded in employment history.
- Only company admins can activate onboarding employees or offboard active employees. Offboarding requires a reason and a date no earlier than the start date.
- Company admins can see the latest 100 admin events for their company, including holiday and reporting changes.
- Each company can publish one holiday per date.
- Annual, casual, sick, personal, unpaid, and other leave are built in. Company admins can add a custom name, pay classification, annual allowance, monthly accrual, carryover limit, and effective date. Admins can adjust individual balances with a reason. Approved requests reduce the current-year balance by inclusive calendar days.
- The month calendar shows company holidays and the signed-in user's own pending and approved requests. Leave forms can start with the calendar's selected date.
- End dates must fall on or after start dates. A request cannot overlap the same requester’s pending or approved leave.
- The assigned reviewer can decide a request once. Earlier rejected requests do not block a new request for the same dates.
- Type and date range are required. Reviewers can leave a note visible to the requester.
- The API verifies role and record access on every request. Browser writes require a CSRF token.
- Password reset links use random one-time tokens stored as hashes, expire after 30 minutes, and are limited to three requests per account in 15 minutes. SMTP settings must be configured for delivery.

## Release scope and limitations

This release includes employee records, lifecycle history, onboarding tasks, organization records, document access, performance and development records, self-service, leave policies, and balances. Leave accrual and usage use calendar days and current-year calculations. Payroll calculations, tax filing, benefits administration, notifications, account invitations, document encryption at rest, cancellation, multi-stage approvals, and jurisdiction-specific holiday rules are future scope. Uploaded documents are access-controlled and stored in the application database; administrators must apply their deployment’s database backup, encryption, and retention controls.
