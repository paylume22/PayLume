# Leave request and approval

```mermaid
flowchart TD
    PERSON["Employee or Manager"] --> REQUEST["Submit leave type and date range"]
    REQUEST --> REVIEWER{"Assigned reviewer"}
    REVIEWER -->|Manager assigned| MANAGER["Assigned Manager"]
    REVIEWER -->|No Manager assigned| OWNER["Company Owner"]
    MANAGER --> DECISION{"Review request"}
    OWNER --> DECISION
    DECISION -->|Approve| APPROVED["Mark approved"]
    DECISION -->|Reject| REJECTED["Mark rejected"]
    DECISION -->|Still pending| PENDING["Keep request pending"]
    APPROVED --> DAYS["Find company working days<br/>Skip configured weekly offs and holidays"]
    DAYS --> ATTENDANCE["Create linked attendance records<br/>Paid or unpaid status from leave type"]
    REJECTED --> HISTORY["Keep request in leave history"]
    PENDING --> HISTORY
    ATTENDANCE --> HISTORY
    PERSON --> CANCEL["Requester cancels request"]
    CANCEL --> REMOVE["Remove linked leave attendance<br/>when month is open and records unchanged"]
```

## What the app checks

- The Company Owner manages company leave types, policies, and balances.
- Approval creates attendance for requested working days; configured weekly-off days and company holidays are skipped.
- Approval stops when existing attendance conflicts with requested dates, or the attendance month is locked. Resolve the conflict or have the Company Owner reopen the month.
- Managers review requests assigned to them. The Company Owner can review requests assigned to the Owner.
- Employees and Managers can see and track their own requests.
