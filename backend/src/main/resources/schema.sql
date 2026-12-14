CREATE TABLE IF NOT EXISTS companies (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    created_on DATE NOT NULL,
    setup_completed BOOLEAN NOT NULL DEFAULT FALSE,
    country VARCHAR(100),
    timezone VARCHAR(80),
    industry VARCHAR(120),
    company_size VARCHAR(20),
    business_address VARCHAR(500),
    website VARCHAR(254),
    logo_content_type VARCHAR(40),
    logo_data TEXT,
    terms_accepted_at TIMESTAMP WITH TIME ZONE,
    privacy_accepted_at TIMESTAMP WITH TIME ZONE,
    terms_version VARCHAR(40),
    privacy_version VARCHAR(40),
    owner_email_domain VARCHAR(254),
    setup_step INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS company_by_owner_domain ON companies(owner_email_domain);

CREATE TABLE IF NOT EXISTS accounts (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) REFERENCES companies(id),
    manager_id VARCHAR(36),
    email VARCHAR(254) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('OWNER', 'COMPANY_ADMIN', 'MANAGER', 'EMPLOYEE')),
    employment_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
        CHECK (employment_status IN ('ONBOARDING', 'ACTIVE', 'ON_LEAVE', 'OFFBOARDED')),
    start_date DATE,
    job_title VARCHAR(120),
    department VARCHAR(120),
    end_date DATE,
    offboarding_reason VARCHAR(500),
    leave_until DATE,
    UNIQUE (company_id, id),
    FOREIGN KEY (company_id, manager_id) REFERENCES accounts(company_id, id),
    CHECK (
        (role = 'OWNER' AND company_id IS NULL AND manager_id IS NULL)
        OR (role = 'COMPANY_ADMIN' AND company_id IS NOT NULL AND manager_id IS NULL)
        OR (role IN ('MANAGER', 'EMPLOYEE') AND company_id IS NOT NULL AND manager_id IS NOT NULL)
    )
);

CREATE TABLE IF NOT EXISTS api_token_sessions (
    id VARCHAR(36) PRIMARY KEY,
    account_id VARCHAR(36) NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
    refresh_hash VARCHAR(64) NOT NULL,
    credential_hash VARCHAR(64) NOT NULL,
    account_role VARCHAR(20) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS api_token_sessions_by_account ON api_token_sessions(account_id, expires_at);

CREATE TABLE IF NOT EXISTS recruitment_candidates (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    position_title VARCHAR(120) NOT NULL,
    stage VARCHAR(24) NOT NULL CHECK (stage IN ('APPLIED', 'SHORTLISTED', 'INTERVIEW_SCHEDULED', 'OFFERED', 'HIRED', 'REJECTED')),
    interview_at TIMESTAMP WITH TIME ZONE,
    interview_location VARCHAR(300),
    employee_id VARCHAR(36),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    CHECK ((stage = 'HIRED' AND employee_id IS NOT NULL) OR (stage <> 'HIRED' AND employee_id IS NULL))
);

CREATE INDEX IF NOT EXISTS recruitment_by_company ON recruitment_candidates(company_id, created_at, id);

CREATE TABLE IF NOT EXISTS account_invitations (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    account_id VARCHAR(36) NOT NULL,
    invited_by VARCHAR(36) NOT NULL,
    invited_email VARCHAR(254) NOT NULL,
    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'ACCEPTED')),
    sent_at TIMESTAMP WITH TIME ZONE,
    accepted_at TIMESTAMP WITH TIME ZONE,
    FOREIGN KEY (company_id, account_id) REFERENCES accounts(company_id, id) ON DELETE CASCADE,
    FOREIGN KEY (company_id, invited_by) REFERENCES accounts(company_id, id),
    UNIQUE (company_id, account_id)
);
CREATE INDEX IF NOT EXISTS invitations_by_company ON account_invitations(company_id, status, invited_email);

CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id VARCHAR(36) PRIMARY KEY,
    account_id VARCHAR(36) NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    used_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX IF NOT EXISTS password_reset_by_account ON password_reset_tokens(account_id, created_at);

CREATE TABLE IF NOT EXISTS holidays (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    name VARCHAR(120) NOT NULL,
    holiday_on DATE NOT NULL,
    UNIQUE (company_id, holiday_on)
);

CREATE TABLE IF NOT EXISTS leave_requests (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    employee_id VARCHAR(36) NOT NULL,
    reviewer_id VARCHAR(36) NOT NULL,
    leave_type VARCHAR(20) NOT NULL CHECK (leave_type IN ('ANNUAL', 'SICK', 'PERSONAL', 'OTHER')),
    start_on DATE NOT NULL,
    end_on DATE NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    review_note VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    decided_at TIMESTAMP WITH TIME ZONE,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, reviewer_id) REFERENCES accounts(company_id, id),
    CHECK (start_on <= end_on AND employee_id <> reviewer_id)
);

CREATE INDEX IF NOT EXISTS leave_by_employee ON leave_requests(company_id, employee_id, created_at);
CREATE INDEX IF NOT EXISTS leave_by_reviewer ON leave_requests(company_id, reviewer_id, created_at);

ALTER TABLE leave_requests ADD COLUMN IF NOT EXISTS leave_type_code VARCHAR(36);
ALTER TABLE leave_requests ADD COLUMN IF NOT EXISTS leave_type_name VARCHAR(80);
ALTER TABLE leave_requests ADD COLUMN IF NOT EXISTS leave_type_paid BOOLEAN;
ALTER TABLE leave_requests ADD COLUMN IF NOT EXISTS cancelled_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE leave_requests ADD COLUMN IF NOT EXISTS insufficient_balance BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE leave_requests DROP CONSTRAINT IF EXISTS leave_requests_status_check;
ALTER TABLE leave_requests ADD CONSTRAINT leave_requests_status_check
    CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'));

CREATE TABLE IF NOT EXISTS company_leave_types (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    name VARCHAR(80) NOT NULL,
    name_key VARCHAR(160) NOT NULL,
    paid BOOLEAN NOT NULL,
    UNIQUE (company_id, name_key)
);

CREATE TABLE IF NOT EXISTS company_leave_settings (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL UNIQUE REFERENCES companies(id),
    insufficient_balance_action VARCHAR(30) NOT NULL DEFAULT 'ASK_MANAGER'
        CHECK (insufficient_balance_action IN ('ASK_MANAGER', 'BLOCK'))
);

CREATE TABLE IF NOT EXISTS company_audit_events (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    actor_id VARCHAR(36) NOT NULL,
    action VARCHAR(32) NOT NULL,
    target_id VARCHAR(36) NOT NULL,
    target_label VARCHAR(120) NOT NULL,
    details VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (company_id, actor_id) REFERENCES accounts(company_id, id)
);

CREATE INDEX IF NOT EXISTS audit_by_company ON company_audit_events(company_id, created_at, id);
ALTER TABLE company_audit_events ADD COLUMN IF NOT EXISTS details VARCHAR(1000);

CREATE TABLE IF NOT EXISTS attendance_records (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    leave_request_id VARCHAR(36),
    work_date DATE NOT NULL,
    check_in TIME,
    check_out TIME,
    status VARCHAR(20) NOT NULL DEFAULT 'PRESENT',
    note VARCHAR(500),
    updated_by VARCHAR(36) NOT NULL,
    source VARCHAR(20) NOT NULL DEFAULT 'OWNER',
    confirmed_by VARCHAR(36),
    confirmed_at TIMESTAMP WITH TIME ZONE,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    UNIQUE (company_id, employee_id, work_date),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, updated_by) REFERENCES accounts(company_id, id),
    CHECK (check_in IS NULL OR check_out IS NULL OR check_out >= check_in)
);
CREATE INDEX IF NOT EXISTS attendance_by_company_date ON attendance_records(company_id, work_date, employee_id);
ALTER TABLE attendance_records ADD COLUMN IF NOT EXISTS source VARCHAR(20) NOT NULL DEFAULT 'OWNER';
ALTER TABLE attendance_records ADD COLUMN IF NOT EXISTS confirmed_by VARCHAR(36);
ALTER TABLE attendance_records ADD COLUMN IF NOT EXISTS confirmed_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE attendance_records ADD COLUMN IF NOT EXISTS leave_request_id VARCHAR(36);
CREATE INDEX IF NOT EXISTS attendance_by_leave_request ON attendance_records(company_id, leave_request_id);
ALTER TABLE attendance_records DROP CONSTRAINT IF EXISTS attendance_records_status_check;
ALTER TABLE attendance_records DROP CONSTRAINT IF EXISTS CONSTRAINT_F;
ALTER TABLE attendance_records DROP CONSTRAINT IF EXISTS attendance_status_values;
ALTER TABLE attendance_records ADD CONSTRAINT attendance_status_values
    CHECK (status IN ('PRESENT', 'ABSENT', 'HALF_DAY', 'ON_PAID_LEAVE', 'ON_UNPAID_LEAVE', 'HOLIDAY', 'WEEKLY_OFF'));

CREATE TABLE IF NOT EXISTS attendance_months (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    period_year INTEGER NOT NULL,
    period_month INTEGER NOT NULL CHECK (period_month BETWEEN 1 AND 12),
    status VARCHAR(20) NOT NULL CHECK (status IN ('OPEN', 'CONFIRMED', 'LOCKED')),
    confirmed_by VARCHAR(36),
    confirmed_at TIMESTAMP WITH TIME ZONE,
    locked_at TIMESTAMP WITH TIME ZONE,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    UNIQUE (company_id, period_year, period_month)
);
CREATE INDEX IF NOT EXISTS attendance_months_by_company ON attendance_months(company_id, period_year, period_month);

CREATE TABLE IF NOT EXISTS company_work_schedules (
    company_id VARCHAR(36) PRIMARY KEY REFERENCES companies(id),
    weekly_off_days VARCHAR(100) NOT NULL DEFAULT 'SUNDAY'
);

CREATE TABLE IF NOT EXISTS attendance_edit_history (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    attendance_record_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    work_date DATE NOT NULL,
    old_status VARCHAR(20),
    new_status VARCHAR(20) NOT NULL,
    old_check_in TIME,
    new_check_in TIME,
    old_check_out TIME,
    new_check_out TIME,
    old_note VARCHAR(500),
    new_note VARCHAR(500),
    old_source VARCHAR(20),
    new_source VARCHAR(20) NOT NULL,
    old_confirmed_by VARCHAR(36),
    new_confirmed_by VARCHAR(36),
    old_confirmed_at TIMESTAMP WITH TIME ZONE,
    new_confirmed_at TIMESTAMP WITH TIME ZONE,
    edited_by VARCHAR(36) NOT NULL,
    edited_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, edited_by) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS attendance_history_by_company_date ON attendance_edit_history(company_id, work_date, edited_at);
ALTER TABLE attendance_edit_history ADD COLUMN IF NOT EXISTS old_confirmed_by VARCHAR(36);
ALTER TABLE attendance_edit_history ADD COLUMN IF NOT EXISTS new_confirmed_by VARCHAR(36);
ALTER TABLE attendance_edit_history ADD COLUMN IF NOT EXISTS old_confirmed_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE attendance_edit_history ADD COLUMN IF NOT EXISTS new_confirmed_at TIMESTAMP WITH TIME ZONE;

CREATE TABLE IF NOT EXISTS employee_pay_components (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    name VARCHAR(100) NOT NULL,
    component_type VARCHAR(30) NOT NULL CHECK (component_type IN ('EARNING', 'EMPLOYEE_DEDUCTION', 'EMPLOYER_CONTRIBUTION')),
    monthly_amount DECIMAL(14,2) NOT NULL CHECK (monthly_amount >= 0),
    statutory_code VARCHAR(20),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS pay_components_by_employee ON employee_pay_components(company_id, employee_id, active);
ALTER TABLE employee_pay_components ADD COLUMN IF NOT EXISTS counts_as_wages BOOLEAN;
UPDATE employee_pay_components
SET counts_as_wages = (
    LOWER(TRIM(name)) IN ('basic', 'basic pay', 'basic salary', 'dearness allowance', 'da')
    OR UPPER(COALESCE(statutory_code, '')) IN ('BASIC', 'DA')
)
WHERE counts_as_wages IS NULL;
ALTER TABLE employee_pay_components ALTER COLUMN counts_as_wages SET DEFAULT FALSE;
ALTER TABLE employee_pay_components ALTER COLUMN counts_as_wages SET NOT NULL;

CREATE TABLE IF NOT EXISTS payroll_settings (
    company_id VARCHAR(36) PRIMARY KEY REFERENCES companies(id),
    legal_name VARCHAR(160),
    state_code VARCHAR(2) NOT NULL DEFAULT 'KA',
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    lop_day_divisor DECIMAL(7,2) NOT NULL DEFAULT 30 CHECK (lop_day_divisor > 0),
    pt_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    pt_salary_threshold DECIMAL(12,2) NOT NULL DEFAULT 25000,
    pt_monthly_amount DECIMAL(10,2) NOT NULL DEFAULT 200,
    pt_february_amount DECIMAL(10,2) NOT NULL DEFAULT 300,
    lwf_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    lwf_employee_amount DECIMAL(10,2) NOT NULL DEFAULT 50,
    lwf_employer_amount DECIMAL(10,2) NOT NULL DEFAULT 100,
    lwf_deduction_month INTEGER NOT NULL DEFAULT 12 CHECK (lwf_deduction_month BETWEEN 1 AND 12),
    employee_deduction_warning_percent DECIMAL(5,2) NOT NULL DEFAULT 50 CHECK (employee_deduction_warning_percent BETWEEN 0 AND 100),
    statutory_rounding_mode VARCHAR(32) NOT NULL DEFAULT 'CEILING_RUPEE' CHECK (statutory_rounding_mode IN ('HALF_UP_2_DECIMALS', 'CEILING_RUPEE')),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS employee_deduction_warning_percent DECIMAL(5,2) NOT NULL DEFAULT 50
    CHECK (employee_deduction_warning_percent BETWEEN 0 AND 100);
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS statutory_rounding_mode VARCHAR(32) NOT NULL DEFAULT 'HALF_UP_2_DECIMALS'
    CHECK (statutory_rounding_mode IN ('HALF_UP_2_DECIMALS', 'CEILING_RUPEE'));
ALTER TABLE payroll_settings ALTER COLUMN statutory_rounding_mode SET DEFAULT 'CEILING_RUPEE';
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS company_pan VARCHAR(10);
ALTER TABLE payroll_settings ALTER COLUMN company_pan SET DATA TYPE VARCHAR(1024);
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS company_tan VARCHAR(10);
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS registered_address VARCHAR(500);
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS pf_establishment_code VARCHAR(40);
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS esi_code VARCHAR(40);
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS owner_salary_enabled BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS owner_salary_start_date DATE;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS leave_encashment_basis VARCHAR(10) NOT NULL DEFAULT 'BASIC'
    CHECK (leave_encashment_basis IN ('BASIC', 'GROSS'));
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS former_employee_read_only_days INTEGER NOT NULL DEFAULT 90
    CHECK (former_employee_read_only_days BETWEEN 0 AND 365);
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS esi_enabled BOOLEAN;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS esi_employee_rate DECIMAL(6,4) NOT NULL DEFAULT 0.75;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS esi_employer_rate DECIMAL(6,4) NOT NULL DEFAULT 3.25;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS esi_wage_ceiling DECIMAL(14,2) NOT NULL DEFAULT 21000;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS esi_disabled_person_ceiling DECIMAL(14,2) NOT NULL DEFAULT 25000;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS esi_daily_wage_exemption DECIMAL(14,2) NOT NULL DEFAULT 176;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS pf_enabled BOOLEAN;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS pf_employee_rate DECIMAL(6,4) NOT NULL DEFAULT 12;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS pf_employer_rate DECIMAL(6,4) NOT NULL DEFAULT 12;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS pf_eps_rate DECIMAL(6,4) NOT NULL DEFAULT 8.33;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS pf_wage_ceiling DECIMAL(14,2);
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS pf_edli_rate DECIMAL(6,4) NOT NULL DEFAULT 0.5;
ALTER TABLE payroll_settings ADD COLUMN IF NOT EXISTS pf_admin_rate DECIMAL(6,4) NOT NULL DEFAULT 0.5;

CREATE TABLE IF NOT EXISTS leave_encashment_settings (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    leave_type_id VARCHAR(36) NOT NULL,
    encashable BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (company_id, leave_type_id)
);

CREATE TABLE IF NOT EXISTS full_final_settlements (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    last_working_day DATE NOT NULL,
    employment_start_date DATE NOT NULL,
    exit_reason VARCHAR(30) NOT NULL CHECK (exit_reason IN ('RESIGNATION', 'TERMINATION', 'END_OF_CONTRACT', 'OTHER')),
    notice_period_days INTEGER NOT NULL DEFAULT 0 CHECK (notice_period_days >= 0),
    notice_days_served INTEGER NOT NULL DEFAULT 0 CHECK (notice_days_served >= 0),
    notice_decision VARCHAR(10) NOT NULL DEFAULT 'WAIVE' CHECK (notice_decision IN ('RECOVER', 'WAIVE')),
    notice_pay_days INTEGER NOT NULL DEFAULT 0 CHECK (notice_pay_days >= 0),
    fixed_term BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(12) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'PAID')),
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    worked_calendar_days INTEGER NOT NULL DEFAULT 0,
    salary_worked_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    salary_lop_days DECIMAL(8,2) NOT NULL DEFAULT 0,
    salary_lop_deduction DECIMAL(14,2) NOT NULL DEFAULT 0,
    salary_payable DECIMAL(14,2) NOT NULL DEFAULT 0,
    leave_encashment_basis VARCHAR(10) NOT NULL DEFAULT 'BASIC' CHECK (leave_encashment_basis IN ('BASIC', 'GROSS')),
    leave_encashment_days DECIMAL(8,2) NOT NULL DEFAULT 0,
    leave_encashment_rate DECIMAL(14,2) NOT NULL DEFAULT 0,
    leave_encashment_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    gratuity_wage_base DECIMAL(14,2) NOT NULL DEFAULT 0,
    gratuity_service_years INTEGER NOT NULL DEFAULT 0,
    gratuity_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    gratuity_note VARCHAR(500),
    net_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    created_by VARCHAR(36) NOT NULL,
    approved_by VARCHAR(36),
    approved_at TIMESTAMP WITH TIME ZONE,
    paid_by VARCHAR(36),
    paid_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (company_id, employee_id, last_working_day),
    UNIQUE (company_id, id),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, created_by) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, approved_by) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, paid_by) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS full_final_settlements_by_company ON full_final_settlements(company_id, created_at DESC);

CREATE TABLE IF NOT EXISTS full_final_settlement_lines (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    settlement_id VARCHAR(36) NOT NULL,
    line_type VARCHAR(12) NOT NULL CHECK (line_type IN ('EARNING', 'DEDUCTION')),
    source_advance_id VARCHAR(36),
    name VARCHAR(120) NOT NULL,
    amount DECIMAL(14,2) NOT NULL CHECK (amount > 0),
    reason VARCHAR(500) NOT NULL,
    created_by VARCHAR(36) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (company_id, settlement_id) REFERENCES full_final_settlements(company_id, id) ON DELETE CASCADE,
    FOREIGN KEY (company_id, created_by) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS full_final_lines_by_settlement ON full_final_settlement_lines(company_id, settlement_id, created_at);
ALTER TABLE full_final_settlement_lines ADD COLUMN IF NOT EXISTS source_advance_id VARCHAR(36);

CREATE TABLE IF NOT EXISTS employee_payroll_details (
    employee_id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    account_holder_name VARCHAR(120),
    bank_name VARCHAR(120),
    account_number VARCHAR(100),
    ifsc VARCHAR(11),
    pan VARCHAR(10),
    uan VARCHAR(32),
    esi_ip_number VARCHAR(32),
    pf_on_actual_wages BOOLEAN NOT NULL DEFAULT FALSE,
    esi_excluded BOOLEAN NOT NULL DEFAULT FALSE,
    esi_exclusion_reason VARCHAR(500),
    esi_disabled_person BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (company_id, employee_id),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id)
);
ALTER TABLE employee_payroll_details ADD COLUMN IF NOT EXISTS pf_on_actual_wages BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE employee_payroll_details ADD COLUMN IF NOT EXISTS esi_excluded BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE employee_payroll_details ADD COLUMN IF NOT EXISTS esi_exclusion_reason VARCHAR(500);
ALTER TABLE employee_payroll_details ADD COLUMN IF NOT EXISTS esi_disabled_person BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX IF NOT EXISTS employee_payroll_details_by_company ON employee_payroll_details(company_id, employee_id);

CREATE TABLE IF NOT EXISTS employee_payroll_detail_change_requests (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    requested_by VARCHAR(36) NOT NULL,
    account_holder_name VARCHAR(120),
    bank_name VARCHAR(120),
    account_number VARCHAR(100),
    ifsc VARCHAR(11),
    pan VARCHAR(10),
    uan VARCHAR(32),
    esi_ip_number VARCHAR(32),
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    requested_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_by VARCHAR(36),
    reviewed_at TIMESTAMP WITH TIME ZONE,
    review_note VARCHAR(500),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, requested_by) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, reviewed_by) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS bank_detail_requests_pending_by_company
    ON employee_payroll_detail_change_requests(company_id, status, requested_at);

-- Preserve legacy values while allowing authenticated ciphertext to fit in the same columns.
ALTER TABLE employee_payroll_details ALTER COLUMN account_holder_name SET DATA TYPE VARCHAR(1024);
ALTER TABLE employee_payroll_details ALTER COLUMN bank_name SET DATA TYPE VARCHAR(1024);
ALTER TABLE employee_payroll_details ALTER COLUMN account_number SET DATA TYPE VARCHAR(1024);
ALTER TABLE employee_payroll_details ALTER COLUMN ifsc SET DATA TYPE VARCHAR(1024);
ALTER TABLE employee_payroll_details ALTER COLUMN pan SET DATA TYPE VARCHAR(1024);
ALTER TABLE employee_payroll_detail_change_requests ALTER COLUMN account_holder_name SET DATA TYPE VARCHAR(1024);
ALTER TABLE employee_payroll_detail_change_requests ALTER COLUMN bank_name SET DATA TYPE VARCHAR(1024);
ALTER TABLE employee_payroll_detail_change_requests ALTER COLUMN account_number SET DATA TYPE VARCHAR(1024);
ALTER TABLE employee_payroll_detail_change_requests ALTER COLUMN ifsc SET DATA TYPE VARCHAR(1024);
ALTER TABLE employee_payroll_detail_change_requests ALTER COLUMN pan SET DATA TYPE VARCHAR(1024);

CREATE TABLE IF NOT EXISTS payroll_encryption_state (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    key_check VARCHAR(1024)
);
INSERT INTO payroll_encryption_state (id) SELECT 1
WHERE NOT EXISTS (SELECT 1 FROM payroll_encryption_state WHERE id = 1);

CREATE TABLE IF NOT EXISTS payroll_runs (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    period_year INTEGER NOT NULL,
    period_month INTEGER NOT NULL CHECK (period_month BETWEEN 1 AND 12),
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'PAID', 'SUPERSEDED')),
    created_by VARCHAR(36) NOT NULL,
    approved_by VARCHAR(36),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    approved_at TIMESTAMP WITH TIME ZONE,
    paid_at TIMESTAMP WITH TIME ZONE,
    needs_recalculation BOOLEAN NOT NULL DEFAULT FALSE,
    revision INTEGER NOT NULL DEFAULT 1,
    revision_of_run_id VARCHAR(36),
    revision_reason VARCHAR(500),
    revision_date DATE,
    superseded_by_run_id VARCHAR(36),
    superseded_at TIMESTAMP WITH TIME ZONE,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    UNIQUE (company_id, id),
    FOREIGN KEY (company_id, created_by) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, approved_by) REFERENCES accounts(company_id, id)
);
ALTER TABLE payroll_runs ADD COLUMN IF NOT EXISTS needs_recalculation BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE payroll_runs ADD COLUMN IF NOT EXISTS revision INTEGER NOT NULL DEFAULT 1;
ALTER TABLE payroll_runs ADD COLUMN IF NOT EXISTS revision_of_run_id VARCHAR(36);
ALTER TABLE payroll_runs ADD COLUMN IF NOT EXISTS revision_reason VARCHAR(500);
ALTER TABLE payroll_runs ADD COLUMN IF NOT EXISTS revision_date DATE;
ALTER TABLE payroll_runs ADD COLUMN IF NOT EXISTS superseded_by_run_id VARCHAR(36);
ALTER TABLE payroll_runs ADD COLUMN IF NOT EXISTS superseded_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE payroll_runs ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE payroll_runs ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE payroll_runs DROP CONSTRAINT IF EXISTS payroll_runs_company_id_period_year_period_month_key;
ALTER TABLE payroll_runs DROP CONSTRAINT IF EXISTS payroll_runs_status_check;
ALTER TABLE payroll_runs ADD CONSTRAINT payroll_runs_status_check CHECK (status IN ('DRAFT', 'APPROVED', 'PAID', 'SUPERSEDED'));
CREATE UNIQUE INDEX IF NOT EXISTS payroll_runs_company_period_revision_unique ON payroll_runs(company_id, period_year, period_month, revision);
CREATE INDEX IF NOT EXISTS payroll_runs_by_company ON payroll_runs(company_id, period_year, period_month);
ALTER TABLE payroll_runs DROP CONSTRAINT IF EXISTS payroll_runs_revision_origin_fk;
ALTER TABLE payroll_runs ADD CONSTRAINT payroll_runs_revision_origin_fk
    FOREIGN KEY (company_id, revision_of_run_id) REFERENCES payroll_runs(company_id, id);
ALTER TABLE payroll_runs DROP CONSTRAINT IF EXISTS payroll_runs_superseded_by_fk;
ALTER TABLE payroll_runs ADD CONSTRAINT payroll_runs_superseded_by_fk
    FOREIGN KEY (company_id, superseded_by_run_id) REFERENCES payroll_runs(company_id, id);

CREATE TABLE IF NOT EXISTS payroll_run_items (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    run_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    employee_name VARCHAR(120) NOT NULL,
    work_email VARCHAR(254) NOT NULL,
    base_salary DECIMAL(14,2) NOT NULL DEFAULT 0,
    recurring_earnings DECIMAL(14,2) NOT NULL DEFAULT 0,
    variable_earnings DECIMAL(14,2) NOT NULL DEFAULT 0,
    lop_days DECIMAL(6,2) NOT NULL DEFAULT 0,
    lop_deduction DECIMAL(14,2) NOT NULL DEFAULT 0,
    professional_tax DECIMAL(10,2) NOT NULL DEFAULT 0,
    lwf_employee DECIMAL(10,2) NOT NULL DEFAULT 0,
    recurring_deductions DECIMAL(14,2) NOT NULL DEFAULT 0,
    tax_withheld DECIMAL(14,2) NOT NULL DEFAULT 0,
    other_deductions DECIMAL(14,2) NOT NULL DEFAULT 0,
    employer_contributions DECIMAL(14,2) NOT NULL DEFAULT 0,
    gross_pay DECIMAL(14,2) NOT NULL DEFAULT 0,
    net_pay DECIMAL(14,2) NOT NULL DEFAULT 0,
    notes VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    UNIQUE (run_id, employee_id),
    CONSTRAINT payroll_items_company_item_unique UNIQUE (company_id, id),
    FOREIGN KEY (company_id, run_id) REFERENCES payroll_runs(company_id, id),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS payroll_items_by_employee ON payroll_run_items(company_id, employee_id, run_id);
ALTER TABLE payroll_run_items ADD COLUMN IF NOT EXISTS statutory_wages DECIMAL(14,2);
ALTER TABLE payroll_run_items ADD COLUMN IF NOT EXISTS wage_components_before_lop DECIMAL(14,2) NOT NULL DEFAULT 0;
CREATE UNIQUE INDEX IF NOT EXISTS payroll_items_company_item_unique ON payroll_run_items(company_id, id);

CREATE TABLE IF NOT EXISTS payroll_notifications (
    document_id VARCHAR(36) NOT NULL,
    document_type VARCHAR(20) NOT NULL CHECK (document_type IN ('PAYSLIP', 'SETTLEMENT')),
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    label VARCHAR(120) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    read_at TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (document_type, document_id),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS payroll_notifications_by_employee
    ON payroll_notifications(company_id, employee_id, created_at DESC);

CREATE TABLE IF NOT EXISTS payroll_adjustments (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    run_id VARCHAR(36) NOT NULL,
    run_item_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    original_run_id VARCHAR(36),
    line_type VARCHAR(20) NOT NULL CHECK (line_type IN ('ARREARS', 'RECOVERY', 'CORRECTION', 'BONUS', 'REIMBURSEMENT')),
    name VARCHAR(120) NOT NULL,
    amount DECIMAL(14,2) NOT NULL CHECK (amount > 0),
    impact DECIMAL(14,2) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_by VARCHAR(36) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (company_id, run_id) REFERENCES payroll_runs(company_id, id),
    FOREIGN KEY (company_id, run_item_id) REFERENCES payroll_run_items(company_id, id),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, original_run_id) REFERENCES payroll_runs(company_id, id),
    FOREIGN KEY (company_id, created_by) REFERENCES accounts(company_id, id)
);
ALTER TABLE payroll_adjustments ALTER COLUMN original_run_id DROP NOT NULL;
ALTER TABLE payroll_adjustments DROP CONSTRAINT IF EXISTS payroll_adjustments_line_type_check;
ALTER TABLE payroll_adjustments ADD CONSTRAINT payroll_adjustments_line_type_check
    CHECK (line_type IN ('ARREARS', 'RECOVERY', 'CORRECTION', 'BONUS', 'REIMBURSEMENT'));
CREATE INDEX IF NOT EXISTS payroll_adjustments_by_item ON payroll_adjustments(company_id, run_item_id, created_at);

CREATE TABLE IF NOT EXISTS payroll_deduction_rules (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    name VARCHAR(120) NOT NULL,
    category VARCHAR(32) NOT NULL CHECK (category IN ('employee_deduction', 'employer_contribution')),
    kind VARCHAR(32) NOT NULL CHECK (kind IN ('statutory_preset', 'custom')),
    value_type VARCHAR(16) NOT NULL CHECK (value_type IN ('percentage', 'fixed')),
    value DECIMAL(12,4) NOT NULL CHECK (value > 0),
    based_on VARCHAR(24) CHECK (based_on IS NULL OR based_on IN ('basic', 'gross_earned', 'statutory_wages')),
    applies_to VARCHAR(24) NOT NULL CHECK (applies_to IN ('all_employees', 'selected_employees')),
    start_month DATE NOT NULL CHECK (EXTRACT(DAY FROM start_month) = 1),
    end_month DATE CHECK (end_month IS NULL OR EXTRACT(DAY FROM end_month) = 1),
    max_cap DECIMAL(14,2) CHECK (max_cap IS NULL OR max_cap > 0),
    prorate_fixed BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    statutory_code VARCHAR(32),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (company_id, id),
    CHECK (end_month IS NULL OR end_month >= start_month),
    CHECK ((value_type = 'percentage' AND based_on IS NOT NULL) OR (value_type = 'fixed' AND based_on IS NULL))
);
CREATE INDEX IF NOT EXISTS payroll_rules_by_company_active ON payroll_deduction_rules(company_id, active, start_month, end_month);

CREATE TABLE IF NOT EXISTS payroll_deduction_assignments (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    rule_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    included BOOLEAN NOT NULL,
    reason VARCHAR(500),
    updated_by VARCHAR(36) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (company_id, rule_id, employee_id),
    FOREIGN KEY (company_id, rule_id) REFERENCES payroll_deduction_rules(company_id, id),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, updated_by) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS payroll_rule_assignments_by_employee ON payroll_deduction_assignments(company_id, employee_id, rule_id);

CREATE TABLE IF NOT EXISTS payroll_rule_lines (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    run_id VARCHAR(36) NOT NULL,
    run_item_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    rule_id VARCHAR(36) NOT NULL,
    statutory_code VARCHAR(32),
    eligibility_ceiling DECIMAL(14,2),
    rounding_mode VARCHAR(32) NOT NULL DEFAULT 'HALF_UP_2_DECIMALS',
    rule_name VARCHAR(120) NOT NULL,
    category VARCHAR(32) NOT NULL CHECK (category IN ('employee_deduction', 'employer_contribution')),
    kind VARCHAR(32) NOT NULL,
    value_type VARCHAR(16) NOT NULL,
    rule_value DECIMAL(12,4) NOT NULL,
    based_on VARCHAR(24),
    max_cap DECIMAL(14,2),
    prorate_fixed BOOLEAN NOT NULL DEFAULT FALSE,
    proration_ratio DECIMAL(8,6) NOT NULL DEFAULT 1,
    base_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    calculated_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    adjustment_reason VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (company_id, run_item_id, rule_id),
    FOREIGN KEY (company_id, run_id) REFERENCES payroll_runs(company_id, id),
    FOREIGN KEY (company_id, run_item_id) REFERENCES payroll_run_items(company_id, id),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, rule_id) REFERENCES payroll_deduction_rules(company_id, id)
);
CREATE INDEX IF NOT EXISTS payroll_rule_lines_by_item ON payroll_rule_lines(company_id, run_item_id, created_at);

CREATE TABLE IF NOT EXISTS payroll_statutory_lines (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    run_id VARCHAR(36) NOT NULL,
    run_item_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    employee_name VARCHAR(120) NOT NULL,
    statutory_code VARCHAR(32) NOT NULL,
    rule_name VARCHAR(120) NOT NULL,
    category VARCHAR(32) NOT NULL CHECK (category IN ('employee_deduction', 'employer_contribution')),
    rate DECIMAL(8,4) NOT NULL,
    based_on VARCHAR(24) NOT NULL DEFAULT 'statutory_wages',
    base_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    eligibility_ceiling DECIMAL(14,2),
    contribution_on_actual BOOLEAN NOT NULL DEFAULT FALSE,
    days_worked DECIMAL(8,2) NOT NULL DEFAULT 0,
    esi_daily_wage_exemption DECIMAL(14,2),
    period_length_days INTEGER,
    rounding_mode VARCHAR(32) NOT NULL DEFAULT 'HALF_UP_2_DECIMALS',
    calculated_amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    amount DECIMAL(14,2) NOT NULL DEFAULT 0,
    adjustment_reason VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (company_id, run_item_id, statutory_code),
    FOREIGN KEY (company_id, run_id) REFERENCES payroll_runs(company_id, id),
    FOREIGN KEY (company_id, run_item_id) REFERENCES payroll_run_items(company_id, id),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS payroll_statutory_lines_by_run ON payroll_statutory_lines(company_id, run_id, statutory_code, employee_name);
CREATE INDEX IF NOT EXISTS payroll_statutory_lines_by_employee ON payroll_statutory_lines(company_id, employee_id, statutory_code, created_at);

CREATE TABLE IF NOT EXISTS employee_advances (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    name VARCHAR(120) NOT NULL,
    advance_type VARCHAR(12) NOT NULL CHECK (advance_type IN ('ADVANCE', 'LOAN')),
    principal_amount DECIMAL(14,2) NOT NULL CHECK (principal_amount > 0),
    outstanding_balance DECIMAL(14,2) NOT NULL CHECK (outstanding_balance >= 0),
    monthly_installment DECIMAL(14,2) NOT NULL CHECK (monthly_installment > 0),
    installment_count INTEGER NOT NULL CHECK (installment_count BETWEEN 1 AND 120),
    installments_recovered INTEGER NOT NULL DEFAULT 0 CHECK (installments_recovered >= 0),
    first_recovery_month DATE NOT NULL CHECK (EXTRACT(DAY FROM first_recovery_month) = 1),
    next_recovery_month DATE NOT NULL CHECK (EXTRACT(DAY FROM next_recovery_month) = 1),
    payroll_rule_id VARCHAR(36) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE', 'PAID', 'SETTLED', 'SETTLEMENT_PAID')),
    created_by VARCHAR(36) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (company_id, id),
    UNIQUE (company_id, payroll_rule_id),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, payroll_rule_id) REFERENCES payroll_deduction_rules(company_id, id),
    FOREIGN KEY (company_id, created_by) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS employee_advances_by_employee ON employee_advances(company_id, employee_id, status, created_at);

CREATE TABLE IF NOT EXISTS payroll_one_off_earnings (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    period_year INTEGER NOT NULL,
    period_month INTEGER NOT NULL CHECK (period_month BETWEEN 1 AND 12),
    name VARCHAR(120) NOT NULL,
    amount DECIMAL(14,2) NOT NULL CHECK (amount > 0),
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(10) NOT NULL CHECK (status IN ('PENDING', 'APPLIED')),
    run_id VARCHAR(36),
    run_item_id VARCHAR(36),
    created_by VARCHAR(36) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, run_id) REFERENCES payroll_runs(company_id, id),
    FOREIGN KEY (company_id, run_item_id) REFERENCES payroll_run_items(company_id, id),
    FOREIGN KEY (company_id, created_by) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS payroll_one_off_earnings_by_period ON payroll_one_off_earnings(company_id, period_year, period_month, status);

CREATE TABLE IF NOT EXISTS employee_minimum_wage_settings (
    employee_id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    minimum_monthly_wage DECIMAL(14,2) NOT NULL CHECK (minimum_monthly_wage > 0),
    updated_by VARCHAR(36) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, updated_by) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS employee_minimum_wage_by_company ON employee_minimum_wage_settings(company_id, employee_id);

-- Keep these as separate statements; Spring SQL initialization uses semicolons as separators.
ALTER TABLE full_final_settlement_lines DROP CONSTRAINT IF EXISTS full_final_lines_advance_fk;
ALTER TABLE full_final_settlement_lines ADD CONSTRAINT full_final_lines_advance_fk
    FOREIGN KEY (company_id, source_advance_id) REFERENCES employee_advances(company_id, id);

CREATE TABLE IF NOT EXISTS org_departments (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    name VARCHAR(120) NOT NULL,
    manager_id VARCHAR(36),
    UNIQUE (company_id, id),
    UNIQUE (company_id, name),
    FOREIGN KEY (company_id, manager_id) REFERENCES accounts(company_id, id)
);

CREATE TABLE IF NOT EXISTS org_locations (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    name VARCHAR(120) NOT NULL,
    address VARCHAR(300),
    timezone VARCHAR(80),
    UNIQUE (company_id, id),
    UNIQUE (company_id, name)
);

CREATE TABLE IF NOT EXISTS org_teams (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    department_id VARCHAR(36),
    name VARCHAR(120) NOT NULL,
    UNIQUE (company_id, id),
    UNIQUE (company_id, name),
    FOREIGN KEY (company_id, department_id) REFERENCES org_departments(company_id, id)
);

CREATE TABLE IF NOT EXISTS employee_profiles (
    employee_id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    personal_email VARCHAR(254),
    phone VARCHAR(40),
    address VARCHAR(500),
    emergency_contact_name VARCHAR(120),
    emergency_contact_phone VARCHAR(40),
    employment_type VARCHAR(20) NOT NULL DEFAULT 'FULL_TIME'
        CHECK (employment_type IN ('FULL_TIME', 'PART_TIME', 'CONTRACTOR', 'INTERN', 'TEMPORARY')),
    department_id VARCHAR(36),
    team_id VARCHAR(36),
    location_id VARCHAR(36),
    probation_end_date DATE,
    salary_amount DECIMAL(14,2),
    salary_currency VARCHAR(3),
    pay_frequency VARCHAR(20),
    UNIQUE (company_id, employee_id),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, department_id) REFERENCES org_departments(company_id, id),
    FOREIGN KEY (company_id, team_id) REFERENCES org_teams(company_id, id),
    FOREIGN KEY (company_id, location_id) REFERENCES org_locations(company_id, id)
);

CREATE TABLE IF NOT EXISTS employee_salary_revisions (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    effective_from DATE NOT NULL,
    monthly_amount DECIMAL(14,2) NOT NULL CHECK (monthly_amount > 0),
    currency VARCHAR(3) NOT NULL,
    pay_frequency VARCHAR(20) NOT NULL DEFAULT 'MONTHLY' CHECK (pay_frequency = 'MONTHLY'),
    reason VARCHAR(500) NOT NULL,
    created_by VARCHAR(36) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (company_id, id),
    UNIQUE (company_id, employee_id, effective_from),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, created_by) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS salary_revisions_by_employee ON employee_salary_revisions(company_id, employee_id, effective_from DESC);

CREATE TABLE IF NOT EXISTS employee_salary_revision_components (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    revision_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    name VARCHAR(100) NOT NULL,
    component_type VARCHAR(30) NOT NULL CHECK (component_type IN ('EARNING', 'EMPLOYEE_DEDUCTION', 'EMPLOYER_CONTRIBUTION')),
    monthly_amount DECIMAL(14,2) NOT NULL CHECK (monthly_amount >= 0),
    statutory_code VARCHAR(20),
    counts_as_wages BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (company_id, id),
    FOREIGN KEY (company_id, revision_id) REFERENCES employee_salary_revisions(company_id, id),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS salary_revision_components_by_revision ON employee_salary_revision_components(company_id, revision_id, component_type, name);

CREATE TABLE IF NOT EXISTS employee_salary_revision_arrears (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    revision_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    original_run_id VARCHAR(36) NOT NULL,
    old_monthly_total DECIMAL(14,2) NOT NULL,
    new_monthly_total DECIMAL(14,2) NOT NULL,
    impact DECIMAL(14,2) NOT NULL,
    affected_days INTEGER NOT NULL CHECK (affected_days > 0),
    reason VARCHAR(500) NOT NULL,
    created_by VARCHAR(36) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    applied_run_id VARCHAR(36),
    applied_at TIMESTAMP WITH TIME ZONE,
    FOREIGN KEY (company_id, revision_id) REFERENCES employee_salary_revisions(company_id, id),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, original_run_id) REFERENCES payroll_runs(company_id, id),
    FOREIGN KEY (company_id, applied_run_id) REFERENCES payroll_runs(company_id, id),
    FOREIGN KEY (company_id, created_by) REFERENCES accounts(company_id, id)
);
CREATE INDEX IF NOT EXISTS salary_revision_arrears_pending ON employee_salary_revision_arrears(company_id, employee_id, applied_run_id, created_at);

CREATE TABLE IF NOT EXISTS employee_history (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(32) NOT NULL,
    effective_on DATE NOT NULL,
    previous_value VARCHAR(500),
    new_value VARCHAR(500),
    notes VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id)
);

CREATE TABLE IF NOT EXISTS employee_absences (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    start_on DATE NOT NULL,
    planned_end_on DATE NOT NULL,
    actual_end_on DATE,
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    CHECK (start_on <= planned_end_on)
);

CREATE TABLE IF NOT EXISTS onboarding_tasks (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(500),
    task_type VARCHAR(20) NOT NULL DEFAULT 'TASK' CHECK (task_type IN ('TASK', 'DOCUMENT')),
    assigned_to VARCHAR(36),
    due_date DATE,
    completed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, assigned_to) REFERENCES accounts(company_id, id)
);

CREATE TABLE IF NOT EXISTS onboarding_templates (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    name VARCHAR(120) NOT NULL,
    target_role VARCHAR(20) NOT NULL CHECK (target_role IN ('MANAGER', 'EMPLOYEE')),
    department_id VARCHAR(36),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    UNIQUE (company_id, name),
    UNIQUE (company_id, id),
    FOREIGN KEY (company_id, department_id) REFERENCES org_departments(company_id, id)
);

CREATE TABLE IF NOT EXISTS onboarding_template_items (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    template_id VARCHAR(36) NOT NULL,
    item_type VARCHAR(20) NOT NULL CHECK (item_type IN ('TASK', 'DOCUMENT')),
    title VARCHAR(160) NOT NULL,
    description VARCHAR(500),
    due_after_days INTEGER NOT NULL DEFAULT 0 CHECK (due_after_days BETWEEN 0 AND 365),
    assignee_role VARCHAR(20) NOT NULL CHECK (assignee_role IN ('OWNER', 'MANAGER', 'EMPLOYEE')),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (company_id, template_id) REFERENCES onboarding_templates(company_id, id)
);

CREATE TABLE IF NOT EXISTS employee_documents (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    category VARCHAR(32) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    content_base64 TEXT NOT NULL,
    retention_until DATE,
    uploaded_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id)
);

CREATE TABLE IF NOT EXISTS leave_policies (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL REFERENCES companies(id),
    leave_type_id VARCHAR(36) NOT NULL,
    annual_allowance DECIMAL(7,2) NOT NULL,
    monthly_accrual DECIMAL(7,3) NOT NULL,
    carryover_limit DECIMAL(7,2) NOT NULL DEFAULT 0,
    effective_on DATE NOT NULL,
    UNIQUE (company_id, leave_type_id)
);

CREATE TABLE IF NOT EXISTS employee_leave_adjustments (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    leave_type_id VARCHAR(36) NOT NULL,
    adjustment_days DECIMAL(7,2) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id)
);

CREATE TABLE IF NOT EXISTS employee_goals (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(1000),
    due_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_PROGRESS', 'COMPLETE')),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id)
);

CREATE TABLE IF NOT EXISTS performance_reviews (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    reviewer_id VARCHAR(36) NOT NULL,
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    rating DECIMAL(3,1),
    summary VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id),
    FOREIGN KEY (company_id, reviewer_id) REFERENCES accounts(company_id, id)
);

CREATE TABLE IF NOT EXISTS employee_development (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,
    item_type VARCHAR(20) NOT NULL CHECK (item_type IN ('TRAINING', 'CERTIFICATION', 'SKILL')),
    title VARCHAR(160) NOT NULL,
    provider VARCHAR(160),
    completed_on DATE,
    expires_on DATE,
    notes VARCHAR(1000),
    FOREIGN KEY (company_id, employee_id) REFERENCES accounts(company_id, id)
);
