# PayLume HR & Payroll — Feature Development Map

This page separates **who gets access** from **what each role can do**. Each diagram is intentionally small so it stays readable in GitHub’s preview.

## 1. Company registration and user setup

Registering a company creates the workspace, records acceptance of the draft Terms of Service and Privacy Policy, and makes the registering person its **Company Owner**. Guided setup collects the company profile and logo, organization structure, and any first managers or employees. The Platform Owner is a separate platform-level account.

```mermaid
flowchart TD
    P["PayLume platform"] --> PO["Platform Owner<br/>Platform-level account"]
    P --> R["Company Registration<br/>Company name, Owner details,<br/>password confirmation, policy consent"]
    R --> CA["Company Owner<br/>First account in the company"]
    CA --> S["Guided setup<br/>Country, time zone, company profile,<br/>logo, departments, teams, locations"]
    S --> M["Manager<br/>Added by Company Owner"]
    S --> E["Employee<br/>Added by Company Owner"]
    classDef platform fill:#dbeafe,stroke:#2563eb,color:#1e3a8a
    classDef company fill:#dcfce7,stroke:#16a34a,color:#14532d
    class PO platform
    class R,CA,S,M,E company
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
    classDef admin fill:#dcfce7,stroke:#16a34a,color:#14532d
    class CA,A1,A2,A3,A4 admin
```

**Company Owner subcategories:** company name, country, time zone, industry, company size, business address, website, and logo; employee contact and emergency details; employment type, department, team, location, probation and compensation; planned start dates, onboarding tasks and documents; role or salary changes and transfers; leave of absence and return; offboarding and rehire history; leave types, policies, accrual, carryover and balance adjustments; contracts, tax forms, policy acknowledgements and payslips; performance reviews, goals, training, certifications and skills.

## 4. Manager

```mermaid
flowchart TD
    M["Manager"] --> M1["Company calendar and own leave<br/>View holidays; submit and track requests"]
    M --> M2["Team approvals<br/>Review requests assigned to this manager"]
    M --> M3["Own employee services<br/>Profile, documents, balances, goals,<br/>reviews, development and history"]
    M --> M4["Manager dashboard<br/>See team requests awaiting review"]
    classDef manager fill:#fef3c7,stroke:#d97706,color:#78350f
    class M,M1,M2,M3,M4 manager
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
- Terms of Service and Privacy Policy are draft pages for review and must be finalized before production launch.
- Employee documents are access-controlled in the API and stored in the application database. Configure database security, backups, retention, and encryption at the hosting layer.
- Pay amounts and pay frequency can be recorded, and payslip or tax-form files can be stored. Pay runs, deductions, tax computation, statutory reporting, benefits, and bank disbursement are not implemented yet.
