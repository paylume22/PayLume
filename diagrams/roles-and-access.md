# Roles and access

```mermaid
flowchart LR
    P["PayLume"] --> PO["Platform Owner"]
    P --> C["Company workspace"]
    C --> CO["Company Owner"]
    C --> M["Manager"]
    C --> E["Employee"]

    PO --> P1["Platform overview"]
    PO --> P2["Registered companies and account counts"]
    PO --> P3["Own account and security"]

    CO --> C1["Company profile, organization and settings"]
    CO --> C2["All employee records and lifecycle"]
    CO --> C3["Roles, invitations and reporting assignments"]
    CO --> C4["Leave policies, balances and approvals assigned to Owner"]
    CO --> C5["Company documents, audit history and sessions"]

    M --> M1["Add Employees to own team"]
    M --> M2["View direct reports and assigned employee details"]
    M --> M3["Review leave requests assigned to this Manager"]
    M --> M4["Use own profile, leave and employee services"]

    E --> E1["Update own contact details"]
    E --> E2["View own records, documents and leave balance"]
    E --> E3["Request leave and track its status"]
    E --> E4["View own development records"]

    classDef platform fill:#dbeafe,stroke:#2563eb,color:#1e3a8a
    classDef owner fill:#dcfce7,stroke:#16a34a,color:#14532d
    classDef manager fill:#fef3c7,stroke:#d97706,color:#78350f
    classDef employee fill:#f3e8ff,stroke:#9333ea,color:#581c87
    class PO,P1,P2,P3 platform
    class CO,C1,C2,C3,C4,C5 owner
    class M,M1,M2,M3,M4 manager
    class E,E1,E2,E3,E4 employee
```

Access is company-scoped and enforced by the server for protected actions. Managers cannot create other Managers or change company-wide settings. Employees can access only their own self-service records. The Platform Owner's platform view does not make them a Company Owner in a customer's workspace.

Company Owners, Managers, and the Platform Owner use MFA. Company Owners can review account sessions and revoke another account's active sessions.
