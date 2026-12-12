# Company registration and setup

```mermaid
flowchart TD
    V["Visitor"] --> R["Register a company<br/>Company name, owner name, work email,<br/>password and policy consent"]
    R --> D{"Possible existing workspace?"}
    D -->|Yes| J["Prompt to sign in<br/>or ask the existing owner for an invitation"]
    D -->|No| C["Create workspace and Company Owner"]
    C --> S["Owner signs in and starts guided setup<br/>No email verification required"]
    S --> P["Company profile<br/>Country, time zone, optional details and logo"]
    P --> O["Organization<br/>Departments, teams, locations and reporting"]
    O --> T["Team members<br/>Add a Manager or Employee, or import CSV"]
    T --> I["Generate one-time account setup links<br/>Owner copies and shares directly"]
    I --> L["Leave settings"]
    L --> REV["Review setup summary"]
    REV -->|Confirm| DONE["Company dashboard<br/>Incomplete tasks can be finished later"]
    P -. "Optional steps can be skipped and resumed" .-> DONE
    O -. "Optional steps can be skipped and resumed" .-> DONE
    T -. "Optional steps can be skipped and resumed" .-> DONE
    L -. "Optional steps can be skipped and resumed" .-> DONE
```

The Company Owner creates both Managers and Employees. Managers can add Employees to their own team. PayLume generates a one-time password setup link after account creation; the Company Owner copies and shares it with the team member. No email is sent. Company registration signs the Owner in directly. Email-based password recovery and onboarding reminders are deferred until email delivery is implemented.

Payroll legal details, tax identifiers, currency, and pay schedule belong to the later payroll setup—not basic company registration.
