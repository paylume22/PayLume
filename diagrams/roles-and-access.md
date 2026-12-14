# Roles and access

```mermaid
flowchart TD
    APP["WorkHarbor"] --> PLATFORM["Platform Owner"]
    APP --> COMPANY["Company workspace"]
    COMPANY --> OWNER["Company Owner"]
    COMPANY --> MANAGER["Manager"]
    COMPANY --> EMPLOYEE["Employee"]

    PLATFORM --> P1["Platform overview and company list"]
    PLATFORM --> P2["Registered company and account counts"]

    OWNER --> O1["Company profile and organization settings"]
    OWNER --> O2["Create and manage Managers and Employees"]
    OWNER --> O3["Recruitment, employee lifecycle, documents and onboarding"]
    OWNER --> O4["Leave policies, balances and company approvals"]
    OWNER --> O5["Company attendance and payroll"]
    OWNER --> O6["Audit history and account sessions"]

    MANAGER --> M1["Add Employees to own team"]
    MANAGER --> M2["View own team and assigned approvals"]
    MANAGER --> M3["Review assigned leave requests"]
    MANAGER --> M4["Edit and confirm direct-report attendance"]
    MANAGER --> M5["Use own profile, leave and payslips"]

    EMPLOYEE --> E1["View and update own profile"]
    EMPLOYEE --> E2["View own documents and leave balances"]
    EMPLOYEE --> E3["Request leave and record own attendance"]
    EMPLOYEE --> E4["View own paid payslips"]

    classDef platform fill:#dbeafe,stroke:#2563eb,color:#1e3a8a
    classDef owner fill:#dcfce7,stroke:#16a34a,color:#14532d
    classDef manager fill:#fef3c7,stroke:#d97706,color:#78350f
    classDef employee fill:#f3e8ff,stroke:#9333ea,color:#581c87
    class PLATFORM,P1,P2 platform
    class OWNER,O1,O2,O3,O4,O5,O6 owner
    class MANAGER,M1,M2,M3,M4,M5 manager
    class EMPLOYEE,E1,E2,E3,E4 employee
```

## Access boundaries

The Platform Owner works at the platform level. Company roles work inside their own company. The server checks role and company scope for protected operations.

Managers can see direct reports and assigned approvals, but do not have the Company Owner's company settings or payroll salary screens. Employees use their own records and payslips.
