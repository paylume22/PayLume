# Leave request and approval

```mermaid
flowchart TD
    U["Manager or Employee"] --> REQ["Submit leave type and date range"]
    REQ --> R{"Assigned reviewer"}
    R -->|Has assigned Manager| M["That Manager"]
    R -->|No active Manager| O["Company Owner"]
    M --> DEC{"Review request"}
    O --> DEC
    DEC -->|Approve| AP["Mark approved"]
    DEC -->|Decline| NO["Mark declined with review outcome"]
    DEC -->|Request changes| PEND["Keep pending for follow-up"]
    AP --> BAL["Update leave balance"]
    NO --> HIST["Keep request in history"]
    PEND --> HIST
    AP --> HIST
    AS["Company Owner updates employee's Manager"] --> NEXT["Future requests route to new Manager"]
    AS -. "Existing requests keep their original reviewer" .-> HIST
```

The employee or Manager can track their own requests. Managers see requests assigned to them; the Company Owner can administer company leave policies, balances, and requests assigned to the Owner. Holiday calendars and leave policies are configured per company.
