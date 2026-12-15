# WorkHarbor — current feature tree

This map follows workflows available in the current application. It separates current capabilities from items outside the current workflow.

```mermaid
mindmap
  root((WorkHarbor))
    Company workspace
      Company registration
      First account is Company Owner
      Duplicate workspace check
      Guided setup progress
      Company profile and logo
      Departments teams locations management
      Reporting structure tree
      Organization changes in audit history
      Team member and CSV setup
      Offer letter generated from onboarding and salary details
      Offer letter saved to employee documents for download
      Owner records offer acceptance date and optional signed copy
      Employee setup link becomes available after offer acceptance
      Owner activates employee on or after the planned start date
      Manager completes onboarding tasks assigned by the Owner
      Manual password setup links
    Roles and access
      Platform Owner
      Company Owner
      Manager
      Employee
      Company scoped permissions
    People operations
      Employee records
      Employee self service
      Onboarding tasks and documents
      Salary revisions
      Employment history
      Leave of absence and return
      Offboarding and rehire
      Goals reviews and development
    Leave and attendance
      Leave types and policies
      Balances accrual and adjustments
      Holidays and weekly offs
      Leave approval creates attendance
      Team daily attendance entry
      Attendance confirmation
      Attendance lock and reopen
      Attendance edit history
    Payroll
      Monthly drafts approval paid runs
      Earnings and deductions
      Professional tax and optional LWF
      Configurable ESI and PF calculations
      ESI and PF monthly CSV summaries
      Loss of pay and minimum wage warnings
      Bonus advances and loan recovery
      Paid run corrections
      Full and final settlement
      Gratuity calculator
      Payslips
      Bank transfer CSV export
```

## Current application tree

```text
WorkHarbor
├── Workspace and access
│   ├── Company registration and Company Owner workspace
│   ├── Duplicate workspace check and guided setup progress
│   ├── Company profile and logo
│   ├── Departments, teams and locations with edit and guarded removal
│   ├── Reporting structure tree and organization change audit history
│   ├── Platform Owner, Company Owner, Manager and Employee roles
│   └── One-time account setup links shared manually
├── People operations
│   ├── Employee records, profile and self-service
│   ├── Add Employees by Company Owner or their Manager
│   ├── CSV import, onboarding templates, tasks and documents
│   ├── Owner-generated offer letter PDF from job, start date and salary details
│   ├── Owner records acceptance date and may upload the signed offer copy
│   ├── Employee account setup link is generated after offer acceptance
│   ├── Owner activates the Employee on or after their planned start date
│   ├── Manager completes onboarding tasks assigned by the Owner
│   ├── Salary revisions and employment history
│   ├── Leave of absence, return, offboarding, settlement and rehire
│   └── Goals, reviews, training, certifications and skills
├── Leave and attendance
│   ├── Leave types, policies, balances, accrual, carryover and adjustments
│   ├── Company holiday calendar and configurable weekly-off days
│   ├── Approved leave creates linked paid or unpaid attendance
│   ├── Employee, Manager and Company Owner attendance workflows
│   ├── Manager and Owner daily team attendance entry
│   ├── Monthly confirmation, draft-triggered lock and reasoned reopen
│   └── Attendance change history
└── Payroll
    ├── Effective-dated salary and recurring pay components
    ├── Monthly draft, review, approval and paid status
    ├── Loss-of-pay, professional tax and optional LWF configuration
    ├── Configurable ESI/PF named lines and payroll-run snapshots
    ├── ESI and PF CSV summaries after approval
    ├── Deduction rules, variable pay, bonus, advance and loan recovery
    ├── Minimum-wage warnings and paid-run corrections
    ├── Full and final settlement and gratuity calculator
    ├── Payslip self-service and browser print/PDF
    └── Bank transfer CSV export (no payment execution)
```

## Outside the current workflow

- Outbound email for verification, invitations, password setup, or reminders. Team setup links are generated for the creator to copy and share.
- Actual bank disbursement, statutory returns or remittance, and income-tax calculations. WorkHarbor prepares configurable ESI/PF calculations and reports but does not file or remit them; confirm settings with a CA.
- Biometric or geofenced attendance capture and automated performance-review cycles.
- Security hardening deferred in the development roadmap; do not read a deferred item as an active feature.

## Repository map

| Area | Current code location |
| --- | --- |
| Frontend | `frontend/src` — React workspace and role-specific screens |
| Backend API and workflows | `backend/src/main/java/com/workharbor/hr` |
| Database schema | `backend/src/main/resources/schema.sql` |
| Database access | Company-scoped JDBC repository layer using Spring JDBC/JdbcClient |
| Diagrams | `diagrams/` |
| Deployment | Docker configuration and Render service settings |
