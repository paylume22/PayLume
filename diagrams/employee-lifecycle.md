# Employee lifecycle

```mermaid
stateDiagram-v2
    [*] --> Applied: Company Owner adds candidate
    Applied --> Shortlisted
    Shortlisted --> InterviewScheduled
    InterviewScheduled --> Offered
    Offered --> NeedsSetup: Company Owner hires candidate
    Applied --> Rejected
    Shortlisted --> Rejected
    InterviewScheduled --> Rejected
    Offered --> Rejected
    [*] --> NeedsSetup: Direct hire or import
    NeedsSetup --> Onboarding: Person opens setup link and sets password
    Onboarding --> Active: Company Owner updates employment status
    Active --> OnLeave: Company Owner records leave of absence
    OnLeave --> Active: Company Owner records return
    Active --> Offboarded: Company Owner records end date and reason
    Offboarded --> Onboarding: Company Owner rehires employee
    Offboarded --> [*]

    state Onboarding {
        [*] --> ProfileAndJob: Job and start details
        ProfileAndJob --> TasksAndDocuments: Assigned checklist
        TasksAndDocuments --> Ready: Complete onboarding work
    }
```

```mermaid
flowchart LR
    OWNER["Company Owner"] -->|Creates Manager or Employee| ACCOUNT["Company account and employee record"]
    OWNER --> CANDIDATE["Add candidate, shortlist, interview, record offer"]
    CANDIDATE -->|Hire and start onboarding| ACCOUNT
    MANAGER["Manager"] -->|Creates Employee for own team| ACCOUNT
    CSV["Owner imports Employee CSV"] --> ACCOUNT
    ACCOUNT --> LINK["Generate one-time password setup link"]
    LINK --> SHARE["Creator copies and shares link"]
    SHARE --> EMPLOYEE["Employee sets password"]
    EMPLOYEE --> PROFILE["Profile, job, department, team,<br/>location, manager and starting salary"]
    PROFILE --> TASKS["Onboarding tasks and documents"]
    PROFILE --> HISTORY["Employment history"]
    HISTORY --> CHANGE["Role, salary, reporting or department changes"]
    HISTORY --> ABSENCE["Leave of absence and return"]
    HISTORY --> EXIT["Offboard with reason and date"]
    EXIT --> SETTLEMENT["Create full and final settlement draft"]
    EXIT --> REHIRE["Rehire employee"]
    REHIRE --> PROFILE
```

The account setup link is shared manually; the current app does not email it. Offboarded employees leave normal company workflows and can access their paid payslips and paid final settlement during the Company Owner’s configured read-only period.
