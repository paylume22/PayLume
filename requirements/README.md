# Product requirements

## Roles and access

| Action | Platform owner | Company admin | Manager | Employee |
| --- | --- | --- | --- | --- |
| See registered companies and account counts | Yes | | | |
| Create managers and employees in own company | | Yes | | |
| Publish or remove company holidays | | Yes | | |
| View own company’s holiday calendar | | Yes | Yes | Yes |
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

## Acceptance criteria

- Platform owners see registration summaries. Employee, holiday, and leave records stay within their company and the actor’s permission scope.
- The server rejects a manager assignment from another company.
- Each company can publish one holiday per date.
- End dates must fall on or after start dates. A request cannot overlap the same requester’s pending or approved leave.
- The assigned reviewer can decide a request once. Earlier rejected requests do not block a new request for the same dates.
- Type and date range are required. Reviewers can leave a note visible to the requester.
- The API verifies role and record access on every request. Browser writes require a CSRF token.

## Release scope

This release tracks full-date requests and company holidays. Leave dates are stored as submitted. Accrual, balances, working-day calculations, payroll, notifications, account invitations, cancellation, multi-stage approvals, and jurisdiction-specific holiday rules are future scope.
