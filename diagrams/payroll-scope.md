# Payroll, attendance, and payslips

```mermaid
flowchart TD
    SETTINGS["Company payroll settings<br/>Legal details, currency, LOP divisor,<br/>PT and optional LWF configuration"] --> RUN["Create monthly payroll draft"]
    SALARY["Effective-dated salary and pay components"] --> RUN
    LEAVE["Approved leave linked to attendance"] --> ATT["Record and confirm attendance"]
    ATT --> READY["Owner checks unconfirmed attendance"]
    READY -->|All confirmed| RUN
    READY -->|Acknowledge warning| RUN
    RUN --> LOCK["Lock attendance month"]
    LOCK --> REVIEW["Review payroll lines and warnings"]
    REVIEW --> APPROVE["Company Owner approves"]
    APPROVE --> PAID["Company Owner marks run paid"]
    PAID --> SLIP["Employee or Manager views own payslip"]
    PAID --> CSV["Owner can export bank transfer CSV<br/>when required bank details are present"]
    REOPEN["Owner reopens attendance with a reason"] --> RECALC["Draft marked as needing recalculation"]
    RECALC --> RUN
    PAID --> CORRECTION["Owner creates correction draft<br/>for a paid run"]
    CORRECTION --> APPROVE
    EXIT["Employee offboarding"] --> FNF["Full and final settlement draft<br/>and gratuity calculator"]
```

## Attendance rules

- Attendance statuses are present, absent, half day, paid leave, unpaid leave, holiday, and weekly off.
- The Company Owner configures weekly-off days (Sunday by default); the setting is used when leave and loss-of-pay determine working days.
- Employees can edit their own attendance only for today or earlier while the month is open. Managers can edit and confirm direct reports. The Company Owner can manage company attendance.
- A monthly attendance period is open, confirmed, or locked. Before draft creation, the Owner sees unconfirmed people and can acknowledge the warning to continue. Creating the draft locks that attendance month.
- The Company Owner can reopen a locked month with a required reason. The draft is marked as needing recalculation and cannot be approved until recalculated.
- Attendance edits retain the before and after values, editor, and time.

## Payroll capabilities and boundaries

Monthly drafts combine effective-dated salary, recurring and variable pay components, loss-of-pay, configured professional tax and optional Labour Welfare Fund, rule-based deductions or contributions, bonus, and advance or loan recovery lines. The app can show a Karnataka minimum-wage warning when configured minimum wages exceed recorded wage earnings.

After a paid run, the Company Owner can create a correction draft. A correction does not rewrite the original paid payslip; the corrected run follows approval and paid steps. Offboarding creates a full and final settlement draft. The app includes a standalone gratuity calculator; eligibility and cap settings require qualified review.

Employees and Managers can view their own paid payslips. Company logo branding is included when available; payslips can be printed or saved as PDF from the browser. The Company Owner can export a bank transfer CSV for an approved or paid run after required bank details are provided; the file does not execute a payment.

PayLume prepares payroll data but does not submit statutory filings or remit payroll taxes. PF, ESI, income-tax calculations, statutory filing, and remittance are outside the current workflow. Attendance is recorded manually, not through biometric or geofenced clocks. Review Karnataka settings and legal calculations with a qualified payroll professional before use.
