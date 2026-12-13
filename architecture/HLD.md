# High-level design

## System context

```mermaid
flowchart LR
    O[Platform owner]
    C[Company Owner (COMPANY_ADMIN)]
    M[Manager]
    E[Employee]
    UI[React workspace and Swagger UI]
    API[Spring Boot API and Spring Security]
    DB[(PostgreSQL or local H2)]
    O --> UI
    C --> UI
    M --> UI
    E --> UI
    UI -->|Same-origin HTTPS in hosting| API
    API -->|Spring Data JPA and JDBC over TLS in hosting| DB
```

The hosted artifact is one Docker image. It builds the React assets, packages them in the Spring Boot JAR, and serves UI and API on the same origin. Development can run Vite and Spring Boot independently through Vite’s local API proxy.

## Main components

| Component | Responsibility |
| --- | --- |
| React workspace | Role-specific navigation, forms, calendars, request history, and approval queues |
| Spring Security | Session authentication, password hashing, route authorization, and CSRF protection |
| Spring MVC controllers | Validate HTTP inputs and delegate to application services |
| Application services | Apply company and record access rules, enforce workflow transitions, and coordinate transactions |
| Persistence | Spring Data JPA for recruitment, with JDBC repositories for existing HR and payroll workflows |
| SQL database | Durable company profiles and logos, accounts, HR history, holidays, leave, and document metadata with foreign keys and indexes |
| Swagger UI | Browser-based API reference backed by the checked-in OpenAPI contract |

## Recruitment and employee lifecycle

The Company Owner adds candidates, shortlists them, schedules interviews, and records offers. Hiring creates the employee record, prepares a one-time account setup link, and marks the candidate hired in one database transaction. Employee administration then continues in People through onboarding, active employment, leave of absence, offboarding, and rehire. [Employee lifecycle diagram](../diagrams/employee-lifecycle.md)

## Approval path

```mermaid
sequenceDiagram
    actor Employee
    participant API as Spring Boot
    participant DB as Database
    actor Manager
    Employee->>API: Submit type and date range
    API->>DB: Check overlaps and create assigned request
    DB-->>API: Pending request committed
    Manager->>API: Load assigned queue
    API-->>Manager: Pending request
    Manager->>API: Approve or reject
    API->>DB: Store terminal status, timestamp, and optional note
    Employee->>API: View request history
    API-->>Employee: Decision and note
```

## Trust and deployment boundaries

- Company membership comes from the authenticated account. Business queries use the company and, for leave, the employee or assigned reviewer.
- The platform owner sees company names, registration dates, and membership counts.
- The single application instance holds sessions in memory. Restarting it signs users out. Hosted business records persist in PostgreSQL.
- The free hosting profile is intended for a pilot. A company rollout requires managed backups and restore drills, owner and admin MFA or SSO, login and registration abuse controls, account recovery and offboarding, operational monitoring, and a capacity target verified under load. Multiple replicas also require a shared session store and versioned migrations.
