# WorkHarbor Master Roadmap — checklist

- [x] 1. Small fixes — commit: 4670c8f
- [x] 2. Attendance confirmation and locking (Spec Part B) — commits: 7426193, 28c5cda
- [x] 3. Leave fills attendance (Spec Part C) — commit: d36e205
- [x] 4. Statutory wage base (50% rule) — commit: 82fbfac
- [x] 5. Configurable deduction rules (Spec Part A) — commit: 6f2e76c
- [x] 6. Corrections after paid (Spec Part D) — commit: 0fa8ba5
- [x] 7. Salary revisions with effective dates — commit: a210c5d
- [x] 8. Company details, bank details and PAN (Spec Part G, including configurable field encryption and migration) — initial commit: 4a7ff10
- [x] 9. Bank transfer file — commit: a4c9e25
- [x] 10. Owner receives a salary (Spec Part F) — commit: 252cf92
- [x] 11. Full and final settlement and gratuity (Spec Part E) — commits: 110d063, b13b71e, 1edc4d7
- [x] 12. Bonus, advances, loans and reimbursements — commit: a72893f
- [x] 13. Karnataka minimum wage warning — commit: 674e7a6
- [x] 14. ESI calculation and report — commit: 0b40280
- [x] 15. PF calculation and report — commit: 0b40280
- [ ] 16. Dashboards — commit: pending
- [ ] 17. Check-in/out, mobile-friendly, and PWA — commit: pending
- [ ] 18. WFH requests — commit: pending
- [ ] 19. Notifications — commit: pending
- [ ] 20. CSV reports — commit: pending
- [ ] 21. Announcements — commit: pending
- [ ] 22. Expense claims — commit: pending
- [ ] 23. Shifts and overtime — commit: pending
- [ ] 24. CSV salary and attendance import/export — commit: pending
- [ ] 25. Headcount question at registration — commit: pending
- [ ] 26. Versioned Terms and Privacy pages — commit: pending
- [ ] 27. Encrypt documents at rest — commit: pending
- [ ] 28. Ownership transfer and locked-out Owner procedure — commit: pending
- [ ] 29. Email verification production flag — commit: pending
- [ ] 30. Salary and bank data access log — commit: pending

---

# Original roadmap prompt
# WorkHarbor Master Roadmap (prompt for Codex)

## Setup (do this first, before any feature)
1. Save the attached spec as `docs/WorkHarbor-Spec.md`. It describes Parts A to I in detail. Parts A to H are referred to below as "spec Part X".
2. Save this whole document as `docs/ROADMAP.md`. Keep a checkbox list of the 30 items below at the top of it and tick each item when it is finished, with the commit id. This file is the single place that records what is done and what is left.
3. Check the existing code before each item. Reuse what exists. Do not duplicate screens, tables or services.

## Working rules (apply to every item)
- Work on main. Commit and push after each item.
- Use Spring Data JPA derived methods for Recruitment and Spring JDBC/JdbcClient repositories for the existing modules. Keep database changes in the checked-in SQL schema and run the integration tests against PostgreSQL.
- Never use `findAll()` or `findById()` for company data. Use only methods that include the company id.
- Put every statutory number (rates, ceilings, thresholds, rounding rules, multipliers) in one configuration place, never scattered in code. Mark each with "confirm with CA" in the code and in the UI where the owner sees it.
- Never print or log passwords, bank details, PAN, or real personal data.
- Salary, bank and PAN data are visible only to the Owner and to the employee themselves. Managers never see them.
- Do not build: employee monitoring, live location, GPS or geo-fencing, call tracking, biometric integration, asset management, AI features, statutory e-filing, or direct bank API payments.
- Recruitment covers company-managed candidates, shortlisting, interview scheduling, offer recording, and handoff to employee onboarding.
- After each item: stop, then tell me (a) what changed in a few lines, (b) 3 to 5 things to try in the app, including one privacy check (another role or another company must not see the data), and (c) any decision you need from me. Then wait for me to say "next". If I say "continue with the next 3 items", do them one after another, each with its own commit.

## Decisions already made (do not ask again)
- When a leave balance is not enough, the extra days are not automatically unpaid. Ask the manager to resolve it (a company setting, default "ask the manager").
- Former employees keep read-only access to their payslips for 90 days after exit, then the login is disabled (a company setting).
- Overtime multiplier default is 2.0, ESI and PF numbers are configuration, all marked "confirm with CA".
- Email verification and outbound email are deferred during feature development. Reintroduce them only under item 29 / the hardening pass.

---

# The 30 items, in build order

## Phase 1: Payroll correctness

### 1. Small fixes
- Add `.classpath`, `.project`, `*.userlibraries` and `*.eml` to `.gitignore`. Do not commit those files.
- Password reset: per-IP rate limiting on reset requests, and sign out all other active sessions after a successful reset.
- Update `MIGRATION_NOTES.md` so the PostgreSQL version matches what the tests use.

### 2. Attendance confirmation and locking (spec Part B)
Build all of Part B: statuses, source, confirmed_by and confirmed_at, monthly state (open, confirmed, locked), manager confirmation, owner warning before drafting, lock on draft creation, reopen with a reason and "needs recalculation", edit history, and the screens.

### 3. Leave fills attendance (spec Part C)
Build all of Part C: approved leave creates attendance records, conflicts block approval, cancellation reverts them, loss-of-pay days = absent + 0.5 x half_day + on_unpaid_leave, using the existing divisor setting once.

Implementation note: The Company Owner can choose any combination of weekly off days; new companies default to Sunday only. Company holidays are also skipped. Insufficient paid leave defaults to Manager review and can be configured to block new requests. Excess is never silently converted to unpaid leave.

### 4. Statutory wage base (50% rule)
- Add a flag on each pay component: "counts as wages". Defaults: basic and dearness allowance yes; other allowances no. The Owner can change it.
- Statutory wages = wage components + any excess of excluded components over 50% of total remuneration. In other words, wages are never less than 50% of total remuneration.
- Show statutory wages on the payroll item and the payslip detail.
- This becomes the `statutory_wages` base used by deduction rules (spec Part A), ESI, PF and gratuity. Keep the rule in one function and mark it "confirm with CA".

### 5. Configurable deduction rules (spec Part A)
Build all of Part A, including statutory presets, caps, start and end months, assigned employees, named payslip lines, employer contributions shown separately, validations and audit. ESI and PF presets here are rule templates only. Their automatic eligibility is built in items 14 and 15.

### 6. Corrections after paid (spec Part D)
Build Part D. Start with adjustment lines (arrears, recovery, correction) in a later month, then the reopen-with-reason flow for paid runs with revisions and superseded payslips.

### 7. Salary revisions with effective dates
- Employee salary becomes effective-dated: effective_from, components, and a reason. History is visible to the Owner.
- Payroll uses the salary effective in the payroll month. A revision starting mid-month is prorated by days.
- A backdated revision creates arrears (difference x affected days) as an adjustment line (item 6), with a preview before the Owner confirms.
- Only the Owner can create a revision. Every change is audit-logged.

## Phase 2: Money in and out

### 8. Company details, bank details and PAN (spec Part G)
- Company fields: PAN, TAN (optional), registered address, state, PF establishment code (optional), ESI code (optional). The state sets the default professional tax rules.
- Build all of Part G for employees: bank fields, PAN, encryption, masking, change requests approved by the Owner, audited reveal, notifications.
- Also add optional employee fields: UAN and ESI IP number.

### 9. Bank transfer file
- The Owner downloads a CSV for an approved or paid run: employee name, account number, IFSC, net pay, narration.
- Block the download and list the employees with missing bank details. The export is audit-logged. Do not integrate any bank API.

### 10. Owner receives a salary (spec Part F)
Build all of Part F.

### 11. Full and final settlement and gratuity (spec Part E)
Build all of Part E, including the exit fields, settlement screen, leave encashment, gratuity eligibility and calculation (as a standalone calculator the Owner can also open), notice period handling, recoveries, final payslip, and the 90-day read-only access setting.

### 12. Bonus, advances, loans and reimbursements
- Bonus: a one-off named earning line for an employee in a chosen month. Add a "confirm with CA" note about tax treatment.
- Advance or loan: amount, recovery start month and number of installments. It automatically creates the fixed deduction schedule (using the Part A rule engine), shows the remaining balance, stops at zero, and any balance is recovered in the settlement (item 11).
- Reimbursements come from expense claims (item 22).

### 13. Karnataka minimum wage warning
- The Owner configures a minimum monthly wage per employee (single value to start). Do not hardcode Karnataka rates, because they vary by industry and zone and the latest revision is under legal challenge.
- Show a warning in the payroll draft when an employee's earnings fall below it. A warning only, not a block.

## Phase 3: Statutory calculations

### 14. ESI calculation and report
- Applies when the company has the ESI setting on and the employee's statutory wages (item 4) are within the ceiling (configuration, currently 21,000 per month, 25,000 for persons with disability).
- Employee share 0.75%, employer share 3.25%, both configuration. Employees with an average daily wage within the exemption limit (configuration, currently 176) pay no employee share.
- Contribution period rule: if wages cross the ceiling during a contribution period (April to September, October to March), the employee stays covered until the period ends. Confirm with CA.
- The company setting "ESI applies" defaults from headcount (10 or more) and can be changed with a reason. Skipping an eligible employee needs a reason and shows the warning from the spec ("ESI usually applies to this employee. Skipping it can lead to penalties.").
- The employer share never reduces the employee's net pay. Rounding is a setting (default round up to the next rupee, confirm with CA).
- Named lines on the payslip, plus a monthly ESI CSV report: employee name, IP number, days worked, wages, employee share, employer share. No filing.

### 15. PF calculation and report
- Employee 12% and employer 12% (rates in configuration). Employer split: EPS 8.33% up to the wage ceiling, the rest to EPF, plus admin charge and EDLI rates in configuration.
- The PF wage ceiling is configuration. Reports conflict on the current value (15,000 or 25,000), so do not choose a default: require the Owner to confirm the value before PF can be turned on, and mark it "confirm with CA".
- Option per employee: contribute on actual statutory wages instead of the ceiling.
- Company setting "PF applies" (default on at 20 or more employees, voluntary otherwise).
- Monthly PF CSV report: name, UAN, wages, EPF, EPS, employer shares. Build a plain CSV first, and the official ECR format only after I confirm it. No filing.

## Phase 4: Competitive features

### 16. Dashboards
- Owner: total employees, present today, absent today, on leave today, pending leave approvals, unconfirmed attendance, current month payroll status (none, draft, approved, paid), upcoming holidays, joiners and exits this month.
- Manager: team present, absent and on leave today, pending leave requests. No salary figures.
- Employee: today's attendance status, leave balances, latest payslip link, upcoming holidays.

### 17. Check-in and check-out, mobile-friendly
- "Check in" and "Check out" buttons on the employee home screen. Store in time, out time, hours worked and work type (office or WFH). No GPS or location.
- Respect Part B: only while the month is open.
- Every employee and manager screen works at 360px width, and the app is installable (PWA manifest and icons).

### 18. WFH requests
Employee requests WFH for dates, the manager approves, and approval marks attendance as present with work type WFH. Same conflict rules as Part C.

### 19. Notifications
- In-app notification centre plus email for: leave requested, approved or rejected; WFH and expense decisions; attendance awaiting manager confirmation; payroll paid (payslip ready); announcements.
- Users can turn off non-essential email notifications. Put the sending code behind an interface so a WhatsApp or SMS channel can be added later. Do not integrate any now.

### 20. Reports (CSV export)
- Owner: payroll register for a month (with a monthly summary row), professional tax and LWF summary, ESI and PF reports (from items 14 and 15), attendance summary, leave balances, headcount by department, team and location, joiners and leavers.
- Manager: attendance and leave reports for direct reports only, with no salary data.
- Every export is audit-logged.

### 21. Announcements
The Owner posts an announcement (title, text, optional expiry, audience all or one team). It shows on the employee home screen. No comments.

### 22. Expense claims
- Employee submits a claim (date, category, amount, description, optional receipt with size and type limits). The manager or Owner approves or rejects with a reason.
- Approved claims go into the next payroll draft as a separate "Reimbursement" line, shown separately on the payslip. Mark "tax treatment: confirm with CA" in the code and the UI.

### 23. Shifts and overtime
- Shift definitions (name, start, end, grace minutes, weekly offs) assigned to employees. Mark late check-ins for display only.
- The manager enters or approves overtime hours per month. Overtime pay = hours x hourly rate x multiplier (company setting, default 2.0, "confirm with CA"). It appears as a named payslip line.

## Phase 5: Launch readiness

### 24. CSV import and export for salary and attendance
- Downloadable templates. Upload shows a preview with row-level errors, then the Owner confirms before anything is saved. Employee import already exists, so reuse it.
- Attendance import respects the Part B lock. Salary import creates salary revisions (item 7). Every import and export is audit-logged.

### 25. Headcount question at registration
- Ask for the number of employees at registration and store it.
- Show a clear message based on what is currently built, driven by feature flags (ESI_SUPPORTED, PF_SUPPORTED): for example, if PF is not yet supported and the headcount is 20 or more, say "WorkHarbor does not yet support PF for companies of this size."

### 26. Terms and Privacy pages
- Build the pages with versioned content. Record which version each account accepted, and when, at registration.
- Do not invent legal text. Use clearly marked placeholders ("legal review required") that I will replace.

### 27. Encryption of documents at rest
- Encrypt uploaded employee documents (AES-GCM) with a key from environment or secret configuration. Migrate existing documents. Only authorised users get the decrypted file on download. Enforce file type and size limits.

### 28. Ownership transfer and locked-out Owner (rest of spec Part H)
Build ownership transfer with acceptance, the "at least one Owner" rule, and a documented support-assisted recovery procedure for a locked-out Owner (a document in `docs/`, not a code backdoor).

### 29. Email verification switched back on
- Email verification and outbound email are currently deferred during feature development. Reintroduce registration verification with a configuration flag `REQUIRE_EMAIL_VERIFICATION`: off in the development profile, on in the production profile. With the flag on, an Owner cannot run payroll until the email is verified, and resend works.
- Add a check that fails the production start-up if SMTP is not configured when email delivery is implemented.

### 30. Salary and bank data access log
- Log every view of salary, payroll, bank and PAN data: who, what, which employee, when. The Owner can view and filter this log. Do not log the values themselves.

---

## Deferred (do not start)
Running the full PostgreSQL test suite, biometric and geo features, WhatsApp and SMS integration, direct bank payments, and statutory e-filing. No JPA or schema migration framework is planned.

## Hardening pass (end of development)

- Re-enable the per-IP password reset rate limit outside development.
- Encrypt employee documents at rest. Bank details and PAN already have a separate rollout flag and migration.
- Add the salary, payroll, bank, and PAN access log (roadmap item 30).
- Enforce email verification in production (roadmap item 29).
- Add the SMTP configuration check on startup.
- Add proxy-safe client IP handling before using IP-based limits behind a proxy.
- Reintroduce MFA for Owners, Managers, and the Platform Owner, including its stable encryption key, enrollment, recovery codes, and sign-in enforcement.
- Run the full PostgreSQL test suite.

Do not start these items until the product owner asks for the hardening pass. Development disables password reset IP and per-account throttles using `application-dev.properties`; those controls remain available and default on outside the development profile.
