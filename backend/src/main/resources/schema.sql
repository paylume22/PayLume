CREATE TABLE IF NOT EXISTS companies (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    created_on DATE NOT NULL
);

CREATE TABLE IF NOT EXISTS accounts (
    id VARCHAR(36) PRIMARY KEY,
    company_id VARCHAR(36) REFERENCES companies(id),
    manager_id VARCHAR(36),
    email VARCHAR(254) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('OWNER', 'COMPANY_ADMIN', 'MANAGER', 'EMPLOYEE')),
    UNIQUE (company_id, id),
    FOREIGN KEY (company_id, manager_id) REFERENCES accounts(company_id, id),
    CHECK (
        (role = 'OWNER' AND company_id IS NULL AND manager_id IS NULL)
        OR (role = 'COMPANY_ADMIN' AND company_id IS NOT NULL AND manager_id IS NULL)
        OR (role IN ('MANAGER', 'EMPLOYEE') AND company_id IS NOT NULL AND manager_id IS NOT NULL)
    )
);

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
