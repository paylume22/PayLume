# Company registration and setup

```mermaid
flowchart TD
    V["Visitor"] --> R["Register company<br/>Company name, Owner name and email,<br/>password, confirmation and policy consent"]
    R --> CHECK{"Name or email domain<br/>matches a workspace?"}
    CHECK -->|Possible match| EXIST["Show workspace match notice<br/>Sign in or contact its Company Owner"]
    CHECK -->|No match| CREATE["Create company and first account<br/>Role shown as Company Owner"]
    CREATE --> LOGIN["Sign in automatically<br/>No email verification step"]
    LOGIN --> PROFILE["Company profile<br/>Country, time zone, details and logo"]
    PROFILE --> ORG["Organization<br/>Departments, teams, locations and reporting"]
    ORG --> PEOPLE["Add Managers and Employees<br/>capture starting monthly salary<br/>or import team members from CSV"]
    PEOPLE --> LINKS["Generate one-time account setup links<br/>Copy and share links directly"]
    LINKS --> LEAVE["Set leave types, policies and balances"]
    LEAVE --> REVIEW["Review setup progress and finish"]
    REVIEW --> WORKSPACE["Company workspace"]
    PROFILE -. "Save progress; skip optional setup and return later" .-> WORKSPACE
    ORG -. "Save progress; skip optional setup and return later" .-> WORKSPACE
    PEOPLE -. "Save progress; skip optional setup and return later" .-> WORKSPACE
    LEAVE -. "Save progress; skip optional setup and return later" .-> WORKSPACE
```

## How team accounts are created

- The Company Owner can add a Manager or Employee. A Manager can add Employees to their own team.
- The Company Owner can import Employees from CSV and review the import before creating accounts.
- During guided setup, the Company Owner enters a starting monthly salary for each Manager or Employee. WorkHarbor creates the first effective-dated salary revision using the company payroll currency and the person’s start date.
- If a later Manager-added or CSV-imported team member has no salary effective for the selected month, Payroll lists that person and blocks draft creation until the Company Owner adds the salary.
- Creating a team account creates the company account and employee record. The app generates a one-time password setup link; the creator copies and shares it with that person.
- No invitation or verification email is sent by the current setup flow. A fresh link can be generated for accounts that still need password setup.

Payroll-specific details such as legal name, payroll country, currency, tax identifiers, and pay schedule belong in payroll setup, after the company workspace is created.
