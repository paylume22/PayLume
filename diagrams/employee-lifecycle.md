# Employee lifecycle

```mermaid
stateDiagram-v2
    [*] --> Invited: Company Owner or Manager adds Employee
    Invited --> Onboarding: Employee accepts invite and sets password
    Onboarding --> Active: Company Owner activates on/after start date
    Active --> LeaveOfAbsence: Company Owner records leave and return date
    LeaveOfAbsence --> Active: Company Owner records return
    Active --> Offboarded: Company Owner records reason and end date
    Offboarded --> Onboarding: Company Owner rehires employee
    Offboarded --> [*]

    state Onboarding {
        [*] --> ProfileAndJob
        ProfileAndJob --> TasksAndDocuments
        TasksAndDocuments --> ReadyForActivation
    }
```

```mermaid
flowchart LR
    CO["Company Owner"] -->|Creates Manager or Employee| INV["Invitation and account setup"]
    M["Manager"] -->|Creates Employee for own team| INV
    INV --> EMP["Employee record"]
    EMP --> ORG["Job title, department,<br/>team, location, manager"]
    EMP --> TASK["Onboarding task and document checklist"]
    EMP --> HIST["Employment event history"]
    HIST --> CHG["Role, salary or department change"]
    HIST --> ABS["Leave of absence and return"]
    HIST --> OFF["Offboarding with reason and date"]
    OFF --> RE["Rehire into onboarding"]
    RE --> EMP
```

Offboarded accounts cannot sign in or submit new leave requests, but remain in the directory with their employment history. A Manager can create Employees only; the Company Owner controls activation, offboarding, rehire, and company-wide lifecycle records.
