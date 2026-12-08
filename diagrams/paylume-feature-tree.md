# PayLume HR & Payroll — Feature Development Map

This map describes the capabilities implemented in the repository today. It is a product feature tree, not a release timeline.

```mermaid
mindmap
  root((PayLume HR & Payroll))
    Platform and access
      Multi-company workspaces
      Company registration and administrator account
      Roles: platform owner, company admin, manager, employee
      Sign in, sign out, change password
      Email password reset
        One-time hashed token
        30-minute expiry
        SMTP delivery configuration
      Session and CSRF protection
      Tenant-scoped access control
      Company audit history
    Employee lifecycle
      Employee directory and records
      Personal and emergency contacts
      Job title, department, manager, start date
      Employment type, location, probation, compensation fields
      Onboarding
        Planned start date
        Onboarding tasks
        Document collection
        Activation
      Employment changes
        Role and salary history
        Department transfers
        Leave of absence and return
        Offboarding with reason and last day
        Rehire into onboarding
      Organization structure
        Departments
        Teams
        Locations
        Reporting lines
    Leave and time away
      Company holiday calendar
      Built-in and custom leave types
      Leave policies
        Annual allowance
        Monthly accrual
        Carryover limit
        Effective date
      Balance adjustments with reason
      Employee leave requests
      Manager and admin approvals
      Leave balances and history
      Current balance uses calendar-day calculations
    Employee services
      Self-service profile updates
      Personal document access
      Goals
      Performance review history
      Training, certifications, and skills
      Payslip and tax-form document categories
    Dashboards
      Company administrator workforce overview
      Employee and manager personal overview
      Platform owner company overview
    Payroll scope
      Compensation and pay-frequency fields
      Payslip file storage and access
      Payroll calculation and pay runs not implemented
      Tax calculation and filing not implemented
```

## Current implementation tree

```text
PayLume
├── Access and security
│   ├── Multi-company accounts and role-based access
│   ├── Session authentication, CSRF protection, password change
│   ├── Email-based forgot-password and one-time reset links
│   └── Company audit events and tenant isolation
├── HR management
│   ├── Employee records and self-service profile
│   ├── Onboarding tasks, employee documents, and activation
│   ├── Lifecycle history: leave of absence, return, offboarding, rehire
│   ├── Organization: departments, teams, locations, reporting lines
│   ├── Leave: policies, accrual, carryover, adjustments, requests, approvals
│   └── Growth: goals, reviews, training, certifications, skills
├── Employee experience
│   ├── Admin workforce dashboard
│   ├── Employee and manager dashboard
│   ├── Holiday calendar and leave request history
│   └── Documents, balances, profile, and development records
└── Payroll foundation
    ├── Compensation and pay frequency fields
    ├── Payslip and tax-form document categories
    └── Payroll runs, calculations, and tax filing remain future scope
```

## Repository areas

| Area | Implementation |
| --- | --- |
| Frontend | React workspace, role-specific dashboards, employee and admin screens, Swagger UI |
| Backend | Spring Boot API, authentication, authorization, lifecycle and HR services |
| Data | H2/PostgreSQL schema for accounts, HR records, leave, history, documents, and reset tokens |
| Product requirements | Role permissions, workflows, acceptance criteria, and scope limits |
| Architecture | OpenAPI contract, security notes, and application design |
| Deployment | Local setup, Docker, hosting configuration, SMTP setup, and operational guidance |

## Scope notes

- Password reset email delivery requires SMTP settings in the deployment.
- Employee documents are access-controlled in the API and stored in the application database. Configure database security, backups, retention, and encryption at the hosting layer.
- Pay amounts and pay frequency can be recorded, and payslip or tax-form files can be stored. Pay runs, deductions, tax computation, statutory reporting, benefits, and bank disbursement are not implemented yet.
