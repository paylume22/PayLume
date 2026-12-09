# Payroll scope

```mermaid
flowchart LR
    HR["People and employment data"] --> COMP["Compensation and pay frequency fields"]
    HR --> BRAND["Company logo"]
    COMP --> FUTURE["Future: payroll configuration"]
    BRAND --> SLIP["Payslip document category and file access"]
    FUTURE --> LEGAL["Legal company name, payroll country,<br/>currency, tax IDs and pay schedule"]
    FUTURE --> RUN["Future: calculate and run payroll"]
    RUN --> TAX["Future: deductions, tax calculation<br/>and statutory reporting"]
    RUN --> BANK["Future: payment and bank disbursement"]
```

## Available now

- Store employee compensation and pay-frequency fields.
- Save the company logo for future payslip branding.
- Store and access payslip and tax-form files as employee documents.

## Still to build

- Payroll configuration for legal entity, payroll country, currency, tax identifiers, and pay schedule.
- Pay-run calculations, deductions, tax computation, statutory reporting, benefits, and bank disbursement.

Document categories and compensation records do not mean that PayLume calculates or pays wages today.
