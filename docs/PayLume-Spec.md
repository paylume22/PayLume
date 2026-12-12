# PayLume: Payroll Improvements Spec (for Codex)

This document has nine parts:
- Part A: Configurable deduction rules
- Part B: Attendance confirmation and locking
- Part C: Leave to attendance link
- Part D: Corrections after payroll is paid
- Part E: Offboarding and full and final settlement
- Part F: Owner receives a salary
- Part G: Bank details and PAN
- Part H: Owner account recovery and ownership transfer
- Part I: Technical migration to Spring Data JPA and Java 25

## Current development scope note

This document records intended product requirements, including later email-dependent features. Outbound email is currently deferred: the application has no SMTP integration. Team members receive one-time setup links that the Company Owner copies and shares manually. Email verification, email-based password recovery, and onboarding email reminders will be revisited after feature development.

## How to use this with Codex
1. First ask Codex to read the existing code (payroll draft, pay components, payslip, loss-of-pay, attendance, leave, professional tax, LWF, auth and roles) and summarise how it works today. Do not code yet.
2. Ask it to propose a plan that reuses existing patterns, naming and database conventions.
3. Implement one part at a time, in the order under "Overall build order" at the end. Give Codex one part per task, not the whole document.
4. Do not let it change unrelated features. Every rule below needs automated tests.
5. Rule for all new code: no new raw SQL. Use Spring Data JPA (see Part I).

# Part A: Configurable deduction rules

## Goal
Let the Company Owner define deductions and employer contributions as rules. Payroll applies them every month. This covers ESI, PF and TDS entered by the owner, plus advances, loans and custom items, without hardcoding each one.

## Who can do what
- Owner: create, edit, disable and assign rules.
- Manager and Employee: no access to rules. Employees only see the resulting lines on their own payslip.
- Every create, edit, disable and assign action is written to the audit history (who, when, old value, new value, reason).

## Rule fields
| Field | Details |
|---|---|
| name | Text, required. Example: "Advance recovery" |
| category | `employee_deduction` or `employer_contribution` |
| kind | `statutory_preset` or `custom` |
| value_type | `percentage` or `fixed` |
| value | Number greater than 0. Percentage is 0 to 100 |
| based_on | Required only for percentage: `basic`, `gross_earned`, or `statutory_wages` |
| applies_to | `all_employees` or a selected list of employees |
| start_month, end_month | Month the rule starts. End month is optional (blank means ongoing) |
| max_cap | Optional rupee amount. The deduction per employee per month never exceeds this |
| active | True or false |

### Bases for percentage rules
- `basic`: the employee's basic pay for the month.
- `gross_earned`: total earnings for the month after loss-of-pay is applied.
- `statutory_wages`: for now, the same as `gross_earned`. Leave a clear TODO and a single function to replace later, when the labour-code 50% wage rule is built.

## Calculation rules
1. Calculate per employee, per payroll month, only for rules that are active, assigned to that employee, and inside the start and end month window.
2. Percentage rule: `amount = base * value / 100`. Fixed rule: `amount = value`.
3. If `max_cap` is set, `amount = min(amount, max_cap)`.
4. Round to 2 decimals, half up, in one shared function. Flag statutory rounding (ESI is commonly rounded up to the next rupee) as a setting to confirm with a CA. Do not hardcode it silently.
5. `employee_deduction` lines reduce net pay.
6. `employer_contribution` lines never reduce net pay. They appear on the payslip and in reports as a company cost only.
7. Net pay = total earnings minus all employee deductions (including professional tax and LWF as today).
8. Fixed-amount rules are prorated only if the owner chose that option on the rule. Default is no proration.
9. Rules with a start and end month (like loan recovery) apply only in those months.

## Statutory presets (ESI, PF, TDS)
- Provide presets with the legal rates pre-filled. Keep rates, wage ceilings and thresholds in one configuration place, not scattered in code, so they can be updated. Mark each value "confirm with CA".
- ESI preset: employee share 0.75%, employer share 3.25%, applies only if the employee's statutory wages are within the ESI ceiling (currently 21,000 per month).
- Statutory rule rates are locked. The owner can change them only by entering a reason, and the change is audit-logged.
- Do not provide a plain "skip ESI" switch. If the owner excludes an eligible employee, require a reason and show a warning: "ESI usually applies to this employee. Skipping it can lead to penalties."
- The employer share must never be deducted from the employee's salary.
- TDS: owner enters the amount manually for each employee. Do not calculate income tax.
- PF: manual rule only for now (voluntary PF). Do not build the full PF calculation yet.

## Payroll draft behaviour
- When a draft is created, calculate all applicable rule lines and store them as separate lines on that run.
- Take a snapshot of each applied line (rule name, rate, base, amount) into the run. Editing a rule later must not change runs already approved or paid.
- Owner can still manually adjust a line in the draft, with the adjustment visible.

## Validation and warnings
- Block approval if net pay for any employee is below zero.
- Show a warning (not a block) if total employee deductions exceed 50% of that employee's gross earned for the month. This limit is based on the Code on Wages. Keep it as a configurable value and confirm with a CA.
- Block saving a percentage rule without `based_on`.
- Block saving a rule where end month is before start month.
- Warn if two active rules have the same name and the same employee.

## Payslip
- Show each employee deduction as its own named line.
- Show employer contributions in a separate section titled "Employer contributions (not deducted from your pay)".
- Keep existing professional tax and LWF lines unchanged.

## Out of scope for this feature
Automatic PF or TDS calculation, filing or remittance, bank files, and new HR features.

## Build order
1. Data model and permissions, with audit logging.
2. Calculation engine as a pure function with unit tests (no UI).
3. Integration into payroll draft and snapshot lines.
4. Owner UI to create, edit and assign rules.
5. Payslip display.
6. ESI and PF presets, with the locked rate and reason-to-override flow.

## Test cases (all must pass)
1. Percentage of basic: basic 20,000, rule 0.75% of basic, result 150.
2. Fixed amount: rule 500 fixed, result 500.
3. Cap: gross earned 40,000, rule 10% of gross, cap 2,500. Result 2,500 (not 4,000).
4. Date window: advance recovery Dec 2026 to Mar 2027. Deducts in Dec, Jan, Feb, Mar. Does not deduct in Nov 2026 or Apr 2027.
5. Employer contribution: gross earned 18,000, ESI employee 0.75% gives 135, employer 3.25% gives 585. Net pay is 17,865. The 585 appears separately and does not reduce net pay.
6. ESI ceiling: employee with statutory wages 30,000 gets no ESI line. Employee with 18,000 does.
7. Loss of pay: with 2 absent days, `gross_earned` base uses the reduced earnings, not the full salary.
8. Assigned employees only: a rule assigned to employee A produces no line for employee B.
9. Snapshot: change a rule's rate after a run is approved. The approved run's amounts do not change.
10. Negative net pay: approval is blocked.
11. Deductions over 50% of gross: warning shown, approval still allowed.
12. Permissions: Manager and Employee cannot create or edit rules. Employee sees only their own payslip lines.
13. Audit: editing a statutory rate requires a reason and creates an audit entry.
14. Disabled rule: produces no lines in new drafts.

# Part B: Attendance confirmation and locking

## Problem
Employees mark their own attendance and nothing checks it. Attendance can also be changed after payroll is calculated.

## Attendance statuses
`present`, `absent`, `half_day`, `on_paid_leave`, `on_unpaid_leave`, `holiday`, `weekly_off`.
Each record also stores `source` (`self`, `manager`, `owner`, `leave_approval`), `confirmed_by`, `confirmed_at`.

## Monthly attendance state (per company, per month)
`open` then `confirmed` then `locked`.

## Rules
1. Employees can mark or edit their own attendance only while the month is `open`, and only for dates up to today.
2. Managers can edit and confirm attendance for their direct reports. Confirming means "I checked this team's month". Store who and when.
3. Before creating a payroll draft, the Owner sees a list of teams or employees with unconfirmed attendance. They can proceed after acknowledging the warning. The acknowledgement is audit-logged.
4. Creating a payroll draft sets that month to `locked`. Nobody (including the Owner) can edit attendance for a locked month.
5. To change a locked month, the Owner uses "Reopen attendance" and must enter a reason. This is audit-logged, and the existing draft is marked "needs recalculation".
6. Every attendance edit stores old value, new value, editor and time.

## Tests
1. Employee marks themselves present for tomorrow: rejected.
2. Employee edits attendance after the month is locked: rejected.
3. Manager edits an employee who is not their direct report: rejected.
4. Draft creation with unconfirmed teams: warning shown, proceeds only after acknowledgement.
5. After the draft is created, an attendance edit by the Owner is rejected until "Reopen attendance" with a reason is used.
6. Reopen marks the existing draft "needs recalculation", and approval is blocked until it is recalculated.

# Part C: Leave to attendance link

## Problem
Approved unpaid leave and attendance can both reduce pay, so pay may be reduced twice or not at all.

## Rules
1. Payroll reads only attendance, never leave requests directly. This guarantees each day counts once.
2. When a leave request is approved, create attendance records for each working day in the range. Skip holidays and weekly offs. Status is `on_paid_leave` or `on_unpaid_leave` based on an `is_paid` flag on the leave type.
3. If any day in the range already has an attendance record that conflicts (for example `present`), block approval and show the conflict so the manager can resolve it.
4. If an approved leave is cancelled, remove or revert its attendance records. If the month is locked, this requires the Part B reopen flow.
5. Loss-of-pay days = `absent` + 0.5 x `half_day` + `on_unpaid_leave`. `on_paid_leave` does not reduce pay.
6. Reuse the existing loss-of-pay day divisor setting (calendar days or working days). Do not introduce a second divisor.
7. Decision needed from the product owner: when a leave balance is not enough, are the extra days automatically unpaid, or must the employee request unpaid leave separately? Implement as a company setting with default "ask the manager to resolve".

## Tests
1. Salary 30,000, 30-day month, 2 days approved unpaid leave: deduction is 2,000, counted once.
2. 2 days approved paid leave: no deduction.
3. 1 half day absent plus 1 day unpaid leave: 1.5 LOP days.
4. Leave range includes a holiday and a Sunday: attendance records are created only for working days.
5. Leave overlapping an existing "present" record: approval blocked with a clear message.
6. Cancelling approved leave in an open month removes its attendance records. In a locked month it is blocked until reopened.

# Part D: Corrections after payroll is paid

## Problem
Once a run is marked paid, there is no way to fix a mistake.

## Build two options
**Option 1: Reopen a paid run (Owner only)**
1. Reopening requires a reason. Status changes from `paid` to `reopened`, and the run gets a new revision number.
2. Old payslips are kept as history and marked "superseded". Employees see only the latest revision by default.
3. After fixing, the Owner approves and marks paid again. The new payslip shows "Revised" and the revision date.
4. Use optimistic locking (`@Version`) so two people cannot edit the same run at once.

**Option 2: Adjustment lines in the next month (build this first, it is simpler)**
1. The Owner adds an adjustment line (type `arrears`, `recovery` or `correction`) to a later draft.
2. Each adjustment stores a reference to the original run, the employee and a mandatory reason.
3. Adjustments appear as named lines on the payslip.

## Tests
1. Owner reopens a paid run without a reason: rejected.
2. Manager or Employee tries to reopen: rejected.
3. After reopen and re-approval, the employee sees the new revision, and the old one is stored as superseded.
4. Adjustment of +10,000 arrears for March added in April: appears as a separate April payslip line, and March's payslip is unchanged.
5. Two users editing the same reopened run: the second save fails with a clear conflict message.
6. Every reopen and adjustment appears in the audit history.

# Part E: Offboarding and full and final settlement

## Fields on the employee
`last_working_day`, `exit_reason` (`resignation`, `termination`, `end_of_contract`, `other`), `notice_period_days`, `notice_days_served`.

## Settlement calculation (a draft the Owner reviews and approves)
1. **Salary for worked days:** from the 1st of the month to the last working day, reusing existing proration and loss-of-pay logic.
2. **Leave encashment:** unused encashable leave days x per-day rate. The rate basis (basic or gross) is a company setting, and encashment can be turned off per leave type.
3. **Gratuity (if eligible):** the company has 10 or more employees and the employee has 5 or more years of continuous service (1 year for fixed-term employees). Formula: 15/26 x last drawn wages x completed years, with part-years over 6 months rounded up, subject to the statutory cap. Keep the eligibility years, the cap and the wage definition in one configuration place. Mark them "confirm with CA", since the labour codes changed the wage definition.
4. **Notice period shortfall:** if notice served is less than required, the Owner chooses to recover the shortfall or waive it. If the company asks the employee to leave early, the Owner can add notice pay.
5. **Pending recoveries:** outstanding balances of advances and loans from the Part A rules.
6. **Manual lines:** the Owner can add other earnings or deductions with a reason.
7. Show the full calculation on one screen. After approval, mark paid and generate a final payslip labelled "Full and final settlement".

## Access after exit
Decision needed from the product owner. Suggested default: the former employee's login stays read-only for payslips for 90 days, then is disabled. Implement as a company setting.

## Rehire
Reactivating an exited employee keeps the earlier history and starts a new employment period.

## Tests
1. Last working day on the 18th of a 30-day month, salary 30,000: pay for 18 days = 18,000.
2. 6 unused encashable leave days at 1,000 per day: leave encashment = 6,000.
3. Gratuity: 6 years and 8 months service counts as 7 years. 5 years and 3 months counts as 5 years. Under 5 years gives 0 (non-fixed-term).
4. Company with fewer than 10 employees: no gratuity line, with a note shown to the Owner.
5. Notice shortfall of 10 days with recovery chosen: deduction equals 10 days of the agreed rate. With waiver chosen: no deduction.
6. An outstanding advance balance is recovered in the settlement.
7. Only the Owner can create, approve and mark paid a settlement.
8. Setting the last working day does not change pay of past paid runs.

# Part F: Owner receives a salary

## Rules
1. Add a company setting: "I also receive a salary".
2. When turned on, the Owner gets an employee record linked to their user account. They appear in payroll, and they can view their own payslips like any other employee.
3. Changes to the Owner's own salary are audit-logged like any other change.
4. Show this note on the setting: "Directors and partners may be treated differently for tax and statutory contributions. Confirm with your CA." Do not automatically change any statutory treatment.
5. Turning the setting off does not delete past payslips or history.

## Tests
1. Setting on: Owner appears in the payroll draft and can open their payslip.
2. Setting off after use: past payslips are still visible to the Owner.
3. A change to the Owner's salary creates an audit entry.
4. A Manager cannot see the Owner's salary.

# Part G: Bank details and PAN

## Fields on the employee
Account holder name, bank name, account number, IFSC, PAN. All optional now, but required before the future bank payment file.

## Who can see and change
1. Visible to: the Owner and the employee themselves. Not Managers, not other employees, not the Platform Owner.
2. Employee can submit a change request, and the Owner approves it. The Owner can also edit directly. Every change is audit-logged, and an email notification goes to the employee and the Owner.
3. Display masked (last 4 digits only). Full values are shown only on an explicit "reveal" action, and each reveal is logged.

## Security
1. Store account number and PAN encrypted (AES-GCM) using a JPA `AttributeConverter`. The key comes from environment or secret configuration, never from source code. Never log these values.
2. Validate formats: IFSC (4 letters, 0, then 6 alphanumeric characters) and PAN (5 letters, 4 digits, 1 letter).
3. Never include these fields in list endpoints or in any export that does not need them.

## Tests
1. Manager requests an employee's bank details: denied.
2. Employee changes their account number: it stays pending until the Owner approves, and both get an email.
3. Invalid PAN or IFSC: rejected with a clear message.
4. The database column does not contain the plain account number (check the stored value).
5. API responses show masked values by default, and a reveal creates an audit log entry.
6. Account numbers and PAN do not appear in application logs.

# Part H: Owner account recovery and ownership transfer

## Password reset
1. Reset link by email, single-use, expires in 30 to 60 minutes. Store only a hash of the token.
2. The response to "forgot password" is the same whether or not the email exists.
3. Rate-limit requests per email and per IP.
4. After a reset, sign out all other sessions. Owner multi-factor authentication is deferred until the hardening pass.

## Ownership transfer
1. The current Owner picks an existing active Manager or Employee, or enters a new email. They confirm with their password (and multi-factor code once the hardening pass enables MFA).
2. The new person receives an email link and must accept within a limited time (for example 7 days).
3. On acceptance, the new person becomes Owner. The old Owner becomes Manager or Employee (their choice at transfer time), or is removed.
4. A company must always have at least one Owner. Block deactivating or demoting the last Owner.
5. Audit-log every step. Email both people at start and completion.

## Locked-out Owner (lost email access)
Decision needed from the product owner. This needs a manual, support-assisted process with identity and company document verification. It must be logged. The Platform Owner may change the account email for recovery but still cannot view HR or payroll data. Write this as a documented internal procedure before the first customers.

## Tests
1. Reset token used twice: second use fails.
2. Reset token after expiry: fails.
3. "Forgot password" for an unknown email returns the same message as for a known email.
4. Ownership transfer without the password check: rejected.
5. Transfer not accepted within the time limit: expires and nothing changes.
6. Deleting or demoting the last Owner: blocked.
7. Reset signs out other active sessions.

# Part I: Technical migration to Spring Data JPA and Java 25

## Goal
Replace hand-written SQL access with Spring Data JPA, and move the project to Java 25 (the current long-term-support release). Behaviour must not change. This is a refactor, so it needs tests before and after.

## Step 0: Tests first
1. Do not migrate a module until it has characterization tests that capture current behaviour: payroll calculation, loss-of-pay, professional tax, LWF, payslip data, leave balances, attendance and permissions.
2. Run tests against the same database engine as production, using Testcontainers.

## Step 1: Inventory
List every place that uses `JdbcTemplate`, raw JDBC, native SQL strings or DAO classes. For each one record: file, query purpose, tables used, and whether it filters by company. Save this as `MIGRATION_NOTES.md`, and keep it updated.

## Step 2: Java 25 upgrade (do this before the JPA migration, as its own change)
1. Move to JDK 25: Gradle toolchain or Maven `release` set to 25. Update the Dockerfile base image and CI.
2. Check which Spring Boot version officially supports Java 25 and upgrade Spring Boot, Hibernate and build plugins to compatible versions. Verify this from the official documentation, not from memory.
3. Fix compiler warnings (`-Xlint:all`), replace deprecated APIs, and remove dead code.
4. Do not use preview features.

## Step 3: Database schema management
1. Use Flyway or Liquibase with a baseline of the current schema.
2. Set `spring.jpa.hibernate.ddl-auto=validate`. Never use `update` or `create` outside local development.
3. Do not rename tables or columns during this migration.

## Step 4: Entities
1. Map entities to existing tables and columns.
2. Money fields use `BigDecimal` with explicit precision and scale (for example `numeric(12,2)`). Never `double` or `float`.
3. Dates use `LocalDate`. Months use `YearMonth` with a converter.
4. Enums are stored as `STRING`.
5. Associations are lazy by default. Do not use Lombok `@Data` on entities. Define `equals` and `hashCode` carefully.
6. Add `@Version` to payroll runs, monthly attendance state and settlements (Parts B, D, E).

## Step 5: Repositories
1. Use `JpaRepository`, derived query methods, and JPQL with `@Query` for complex queries.
2. Use interface or record projections for reports and list screens, so full entities are not loaded.
3. Use native SQL only when JPQL cannot do it, with a comment saying why. Always use bind parameters. Never build SQL by joining strings.
4. Prevent N+1 queries with `@EntityGraph` or `join fetch`. Use `Pageable` for lists.
5. Use batch inserts and updates for payroll lines (`hibernate.jdbc.batch_size`).
6. Add indexes for common filters, starting with `company_id` combined with the other filter columns, and for foreign keys.

## Step 6: Company data isolation (critical)
1. Every repository method must be scoped by `company_id`, either as an explicit parameter or through a Hibernate filter. No repository method may return data across companies.
2. For every repository and API endpoint, add a test proving Company A cannot read or change Company B's data.

## Step 7: Transactions and configuration
1. Put `@Transactional` on the service layer. Use `readOnly = true` for queries. A payroll draft calculation runs in a single transaction.
2. Set `spring.jpa.open-in-view=false`.

## Step 8: Use modern Java where it simplifies code
1. Use records for DTOs and immutable value objects, but not for JPA entities.
2. Use sealed interfaces with pattern-matching `switch` for closed sets such as deduction rule types (percentage or fixed) and settlement line types.
3. Use switch expressions and text blocks (for any remaining native SQL).
4. Virtual threads: evaluate `spring.threads.virtual.enabled=true` only if load testing shows a benefit. Do not add it by default.

## Step 9: Migrate module by module
Order: settings and lookups, employees, attendance and leave, payroll, payslips and reports. Each module is a separate change with all tests green.

## Performance checks
1. In tests, assert the number of SQL queries for a payroll draft with 20 employees, to prove there is no N+1.
2. Report query counts and timings before and after.

## Tests
1. All characterization tests pass before and after each module migration, with identical results.
2. Payroll calculation results are identical to the old implementation for a set of at least 10 sample employees.
3. Company isolation tests pass for every repository.
4. The application starts with `ddl-auto=validate` against the migrated schema.
5. No `double` or `float` is used for money anywhere (add a check or review step).

# Overall build order
0. Characterization tests, Flyway baseline, and the Java 25 upgrade (Part I, steps 0 to 3).
1. Password reset (Part H, first section). It is small and a security basic.
2. Attendance locking (Part B) and the leave link (Part C). They affect pay correctness.
3. Deduction rules (Part A).
4. Corrections after paid (Part D), starting with adjustment lines.
5. Bank details and PAN (Part G).
6. Offboarding and settlement (Part E).
7. Owner receives a salary (Part F) and ownership transfer (Part H, the rest).
8. JPA migration of old code (Part I, steps 4 to 9), module by module, alongside the work above. New features are written in JPA from the start.
