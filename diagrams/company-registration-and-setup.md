# Company registration and setup

```mermaid
flowchart TD
    V["Visitor"] --> R["Register a company<br/>Company name, owner name, work email,<br/>password and policy consent"]
    R --> D{"Possible existing workspace?"}
    D -->|Yes| J["Prompt to sign in<br/>or ask the existing owner for an invitation"]
    D -->|No| C["Create workspace and Company Owner"]
    C --> EV["Send owner email verification link"]
    EV --> CP["Post-registration confirmation page<br/>Check inbox and spam folder"]
    CP -->|Link received| V["Owner opens one-time link"]
    CP -->|Email missing or expired| RS["Resend verification email here"]
    RS --> CP
    V --> S["Sign in and start guided setup"]
    S --> P["Company profile<br/>Country, time zone, optional details and logo"]
    P --> O["Organization<br/>Departments, teams, locations and reporting"]
    O --> T["Team members<br/>Add a Manager or Employee, or import CSV"]
    T --> I["Send one-time account setup invitations"]
    I --> L["Leave settings"]
    L --> REV["Review setup summary"]
    REV -->|Confirm| DONE["Company dashboard<br/>Incomplete tasks can be finished later"]
    P -. "Optional steps can be skipped and resumed" .-> DONE
    O -. "Optional steps can be skipped and resumed" .-> DONE
    T -. "Optional steps can be skipped and resumed" .-> DONE
    L -. "Optional steps can be skipped and resumed" .-> DONE
```

The Company Owner creates both Managers and Employees. Managers can add Employees to their own team. A Manager or Employee receives a one-time link to set a password; credentials are not sent in the invitation. The Company Owner can resend the verification email on the post-registration confirmation page.

Payroll legal details, tax identifiers, currency, and pay schedule belong to the later payroll setup—not basic company registration.
