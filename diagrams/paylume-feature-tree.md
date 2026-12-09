# PayLume — Product Feature Map

This is the detailed feature inventory. For a step-by-step view, start at the [diagram index](README.md) and open one focused workflow at a time. This map describes product capabilities, not a release timeline.

## 1. Company registration and user setup

Registering a company checks for a duplicate workspace, records acceptance of the draft Terms of Service and Privacy Policy, creates the Company Owner, and emails a verification link. The Owner must verify their email before sign-in. Guided setup saves progress across the company profile and logo, organization structure, and first team members. The Platform Owner is a separate platform-level account.

```mermaid
flowchart TD
    P["PayLume platform"] --> PO["Platform Owner<br/>Platform-level account"]
    P --> R["Company Registration<br/>Company name, Owner details,<br/>password confirmation, policy consent"]
    R --> CA["Company Owner<br/>First account in the company"]
    CA --> EV["Verify email<br/>One-time link before sign-in"]
    EV --> S["Guided setup<br/>Saved progress and review"]
    S --> TM["Team management<br/>One shared Add team member workflow"]
    S --> SP["Setup progress<br/>Profile, organization, team,<br/>leave settings, final review"]
    SP --> SK["Skip optional steps<br/>and finish later"]
    TM --> RA["Assign a role<br/>Company Owner chooses Manager or Employee"]
    RA --> M["Manager account<br/>Manager permissions"]
    RA --> E["Employee account<br/>Employee permissions and assigned approver"]
    M --> MA["Manager adds employee<br/>Automatically assigned to that Manager"]
    MA --> E
    E --> T["Approver assignment<br/>Active Manager when available;<br/>otherwise Company Owner temporarily"]
    classDef platform fill:#dbeafe,stroke:#2563eb,color:#1e3a8a
    classDef company fill:#dcfce7,stroke:#16a34a,color:#14532d
    classDef manager fill:#fef3c7,stroke:#d97706,color:#78350f
    classDef employee fill:#f3e8ff,stroke:#9333ea,color:#581c87
    class PO platform
    class R,CA,EV,S,TM,RA,T,SP,SK company
    class M,MA manager
    class E employee
```

## 2. Platform Owner

```mermaid
flowchart TD
    PO["Platform Owner"] --> P1["View registered companies"]
    PO --> P2["View company account counts"]
    PO --> P3["View platform overview"]
    PO --> P4["Manage own account and password"]
    classDef platform fill:#dbeafe,stroke:#2563eb,color:#1e3a8a
    class PO,P1,P2,P3,P4 platform
```

## 3. Company Owner

```mermaid
flowchart TD
    CA["Company Owner"] --> A1["Company setup<br/>Profile, logo, employees, managers,<br/>departments, teams, locations, reporting lines"]
    CA --> A2["Employee records and lifecycle<br/>Contacts, job details, compensation,<br/>onboarding, leave of absence, offboarding, rehire"]
    CA --> A3["Leave, documents and development<br/>Policies, balances, files, reviews,<br/>goals, training, certifications, skills"]
    CA --> A4["Company operations and account<br/>Holidays, audit log, dashboard,<br/>password and email reset"]
    CA --> A5["Role authorization<br/>Review permissions and change Manager or Employee roles"]
    classDef admin fill:#dcfce7,stroke:#16a34a,color:#14532d
    class CA,A1,A2,A3,A4,A5 admin
```

**Company Owner subcategories:** company name, country, time zone, industry, company size, business address, website, and logo; employee contact and emergency details; employment type, department, team, location, probation and compensation; planned start dates, onboarding tasks and documents; role or salary changes and transfers; leave of absence and return; offboarding and rehire history; leave types, policies, accrual, carryover and balance adjustments; contracts, tax forms, policy acknowledgements and payslips; performance reviews, goals, training, certifications and skills.

**Role assignment:** The Company Owner creates Managers or Employees through the same team-member form and can change either role later. If the company does not have an active Manager yet, the Owner can temporarily receive an Employee’s approvals and reassign that person later. Managers can create Employees assigned to themselves. The backend applies each role’s permissions; users cannot grant themselves more access. Demoting a Manager also requires choosing who receives their direct reports and pending approvals.

## 4. Manager

```mermaid
flowchart TD
    M["Manager"] --> M1["Company calendar and own leave<br/>View holidays; submit and track requests"]
    M --> M2["Team approvals<br/>Review requests assigned to this manager"]
    M --> M3["Own employee services<br/>Profile, documents, balances, goals,<br/>reviews, development and history"]
    M --> M4["Manager dashboard<br/>See team requests awaiting review"]
    M --> M5["Add employees to own team<br/>New accounts enter onboarding and are assigned to this Manager"]
    M --> M6["View own direct reports"]
    classDef manager fill:#fef3c7,stroke:#d97706,color:#78350f
    class M,M1,M2,M3,M4,M5,M6 manager
```

## 5. Employee

```mermaid
flowchart TD
    E["Employee"] --> E1["Leave and calendar<br/>View holidays; request and track leave"]
    E --> E2["My profile and records<br/>Update contact details; view balances<br/>and employment history"]
    E --> E3["My documents and development<br/>Documents, goals, reviews, training,<br/>certifications and skills"]
    E --> E4["Employee dashboard"]
    E --> E5["Account access<br/>Change password or request email reset"]
    classDef employee fill:#f3e8ff,stroke:#9333ea,color:#581c87
    class E,E1,E2,E3,E4,E5 employee
```

**Note:** The app displays the registering account as **Company Owner**. Its internal permission role remains `COMPANY_ADMIN`; this is not the separate Platform Owner role.

## Current implementation tree

```text
PayLume
├── Access and security
│   ├── Company registration, first Company Owner, and guided setup
│   ├── Draft Terms/Privacy consent, company profile, and logo
│   ├── Multi-company accounts and role-based access
│   ├── Session authentication, CSRF protection, password change
│   ├── Email-based forgot-password and one-time reset links
│   ├── Owner email verification and matching-workspace checks
│   ├── TOTP MFA with one-time recovery codes for Owners and Managers
│   ├── Email invitations with delivery status and resend
│   ├── Company Owner session review and account-wide session revocation
│   └── Company audit events and tenant isolation
├── HR management
│   ├── Employee records and self-service profile
│   ├── Company Owner and Managers can add employees; Managers are limited to their own team
│   ├── Role-based authorization for Company Owner, Manager, and Employee features
│   ├── Onboarding templates by role/department, assigned tasks, due dates, and reminders
│   ├── CSV team import with preview, validation, confirmation, and password setup links
│   ├── Setup progress saved across sessions and post-setup completion checklist
│   ├── Onboarding documents and employee activation
│   ├── Lifecycle history: leave of absence, return, offboarding, rehire
│   ├── Organization: departments, teams, locations, job titles, reporting preview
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
    ├── Manual attendance records for employees, managers, and owner
    ├── Owner payroll settings: legal name, state, currency, loss-of-pay divisor
    ├── Karnataka professional tax calculation with editable threshold and monthly/February rates
    ├── Optional Karnataka LWF employee/employer amounts (Owner confirms coverage)
    ├── Monthly payroll drafts, recurring pay components, adjustments, approval, and paid status
    └── Employee and Manager own paid payslips with company-logo print/PDF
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
- Terms of Service and Privacy Policy are draft pages for review and must be finalized before production launch.
- MFA with TOTP and recovery codes is implemented for Company Owners, Managers, and the Platform Owner. Session review and revocation are implemented for the Company Owner.
- Employee documents are access-controlled in the API and stored in the application database. Configure database security, backups, retention, and encryption at the hosting layer.
- Monthly payroll drafts calculate gross and net pay, loss-of-pay from attendance, configured Karnataka professional tax, and recorded recurring/variable components. Employees and Managers can view their own payslips after a run is marked paid. PF/ESI eligibility, income tax computation, statutory filing/remittance, benefits, and bank disbursement are not implemented.
