package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
@JdbcTable("payroll_one_off_earnings")
public class PayrollBonusEntity {
    @JdbcId @JdbcColumn("id") private String id;
    @JdbcColumn("company_id") private String companyId;
    @JdbcColumn("employee_id") private String employeeId;
    @JdbcColumn("period_year") private Integer periodYear;
    @JdbcColumn("period_month") private Integer periodMonth;
    @JdbcColumn("name") private String name;
    @JdbcColumn("amount") private BigDecimal amount;
    @JdbcColumn("reason") private String reason;
    @JdbcColumn("status") private String status;
    @JdbcColumn("run_id") private String runId;
    @JdbcColumn("run_item_id") private String runItemId;
    @JdbcColumn("created_by") private String createdBy;
    @JdbcColumn("created_at") private OffsetDateTime createdAt;

    public PayrollBonusEntity() {}
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public Integer getPeriodYear() { return periodYear; }
    public void setPeriodYear(Integer periodYear) { this.periodYear = periodYear; }
    public Integer getPeriodMonth() { return periodMonth; }
    public void setPeriodMonth(Integer periodMonth) { this.periodMonth = periodMonth; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRunId() { return runId; }
    public void setRunId(String runId) { this.runId = runId; }
    public String getRunItemId() { return runItemId; }
    public void setRunItemId(String runItemId) { this.runItemId = runItemId; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
