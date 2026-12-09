# Payroll, attendance, and payslips

```mermaid
flowchart LR
    TEAM["Employee and Manager records"] --> PAY["Company Owner sets monthly salary and pay components"]
    TEAM --> ATT["Team attendance and employee self-attendance"]
    ATT --> DRAFT["Create monthly draft payroll"]
    PAY --> DRAFT
    DRAFT --> REVIEW["Review pay, loss-of-pay, PT and deductions"]
    REVIEW --> APPROVE["Company Owner approves"]
    APPROVE --> PAID["Company Owner marks paid"]
    PAID --> SLIP["Employee views and prints payslip"]
    KA["Karnataka PT settings"] --> DRAFT
    LWF["LWF: disabled until Owner confirms applicability"] --> DRAFT
```

## Implemented workflow

- The Company Owner configures legal name, payroll state/currency, loss-of-pay divisor, Karnataka professional tax, and optional Labour Welfare Fund contributions.
- The Owner records monthly recurring earnings, employee deductions, and employer contributions. Base salary and monthly pay frequency come from the employee profile.
- Employees and Managers record their own attendance. The Owner can manage company attendance; Managers can manage direct reports. Recorded absent and half days feed into loss-of-pay days in a new draft.
- The Owner creates one monthly draft, reviews each employee’s variable earnings, loss-of-pay, tax withholding, and other deductions, then approves and marks it paid.
- Employees and Managers can access only their own paid payslips. Company logo branding appears when a logo has been uploaded. Payslips can be printed or saved as PDF from the browser.
- Drafts snapshot employee pay components and settings. Changes to a profile or payroll settings do not rewrite earlier runs.

## Karnataka configuration and scope

- Professional tax defaults to the Karnataka threshold of ₹25,000 monthly salary, ₹200 per month, and ₹300 in February. The Company Owner can turn it off or adjust values; verify current rules before processing payroll.
- Labour Welfare Fund is disabled until the Company Owner confirms that the business is covered. The default annual amounts are ₹50 employee and ₹100 employer, deducted in December when enabled. Coverage depends on establishment type and applicable law.
- PF, ESI, income tax withholding, statutory eligibility, filing, remittance, bank transfers, and year-end reporting are not calculated or submitted by PayLume in this release. Record applicable amounts as recurring components or payroll adjustments after qualified review.
- Attendance is a manual attendance register, not a biometric or geofenced clock. Approved leave is not automatically translated into attendance or loss-of-pay days.

This is a payroll preparation tool, not a statutory filing or payment service. The Company Owner should confirm calculations and obligations with a qualified payroll professional before paying employees.
