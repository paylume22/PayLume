# Product requirements

## Roles and access

| Action | Platform owner | Company admin | Manager | Employee |
| --- | --- | --- | --- | --- |
| See registered companies and account counts | Yes | | | |
| Create managers and employees in own company | | Yes | | |
| Activate onboarding employees and offboard employees | | Yes | | |
| Publish, edit, or remove company holidays | | Yes | | |
| Reassign an employee’s manager within the company | | Yes | | |
| View recent company audit events | | Yes | | |
| View own company’s holiday calendar | | Yes | Yes | Yes |
| View own leave on the month calendar | | | Yes | Yes |
| Add custom paid or unpaid leave types | | Yes | | |
| Submit leave and view own status | | | Yes | Yes |
| Decide requests assigned to this account | | Yes | Yes | |
| Change own password | Yes | Yes | Yes | Yes |

Company registration creates the initial company admin account. The platform owner account is created from deployment settings. Each login email belongs to one account across the platform.

## Core workflows

1. A company representative registers a workspace and becomes its company admin.
2. The admin creates a manager, then creates an employee and assigns that manager. A manager’s own reviewer is the company admin who created the account.
3. The admin publishes holidays and company members view them by year.
4. The employee submits a leave type and an inclusive date range. The request appears in the assigned manager’s approval queue with a Pending status.
5. The assigned reviewer approves or rejects it, optionally adding a note. The requester sees the updated decision in My Leave.
6. The admin creates an employee onboarding record with planned start date, job title, department, and reporting manager, then activates the employee on or after the start date.
7. The admin offboards an active employee with a last working day and reason. Sign-in is disabled and existing leave and audit records are retained.

## Acceptance criteria

- Platform owners see registration summaries. Employee, holiday, and leave records stay within their company and the actor’s permission scope.
- The server rejects a manager assignment from another company.
- Changing an employee’s manager routes future leave requests to the new manager. Existing requests remain with the reviewer assigned at submission.
- Employees move through Onboarding, Active, and Offboarded states. Offboarded employees cannot sign in or submit future leave, and remain visible in the directory with their employment dates and reason.
- Only company admins can activate onboarding employees or offboard active employees. Offboarding requires a reason and a date no earlier than the start date.
- Company admins can see the latest 100 admin events for their company, including holiday and reporting changes.
- Each company can publish one holiday per date.
- Annual, casual, sick, personal, unpaid, and other leave are built in. Company admins can also add a custom name and pay classification. Employees and managers select from their own company's list.
- The month calendar shows company holidays and the signed-in user's own pending and approved requests. Leave forms can start with the calendar's selected date.
- End dates must fall on or after start dates. A request cannot overlap the same requester’s pending or approved leave.
- The assigned reviewer can decide a request once. Earlier rejected requests do not block a new request for the same dates.
- Type and date range are required. Reviewers can leave a note visible to the requester.
- The API verifies role and record access on every request. Browser writes require a CSRF token.

## Release scope

This release tracks full-date requests and company holidays. Leave dates are stored as submitted. Accrual, balances, working-day calculations, payroll, notifications, account invitations, cancellation, multi-stage approvals, and jurisdiction-specific holiday rules are future scope.
