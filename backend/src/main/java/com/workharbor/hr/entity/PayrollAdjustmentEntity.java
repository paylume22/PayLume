package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
@JdbcTable("payroll_adjustments")
public class PayrollAdjustmentEntity {
    @JdbcId @JdbcColumn("id") private String id;
    @JdbcColumn("company_id") private String companyId;
    @JdbcColumn("run_id") private String runId;
    @JdbcColumn("run_item_id") private String runItemId;
    @JdbcColumn("employee_id") private String employeeId;
    @JdbcColumn("original_run_id") private String originalRunId;
    @JdbcColumn("line_type") private String lineType;
    @JdbcColumn("name") private String name;
    @JdbcColumn("amount") private BigDecimal amount;
    @JdbcColumn("impact") private BigDecimal impact;
    @JdbcColumn("reason") private String reason;
    @JdbcColumn("created_by") private String createdBy;
    @JdbcColumn("created_at") private OffsetDateTime createdAt;

    public PayrollAdjustmentEntity() {}
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getRunId() { return runId; }
    public void setRunId(String runId) { this.runId = runId; }
    public String getRunItemId() { return runItemId; }
    public void setRunItemId(String runItemId) { this.runItemId = runItemId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getOriginalRunId() { return originalRunId; }
    public void setOriginalRunId(String originalRunId) { this.originalRunId = originalRunId; }
    public String getLineType() { return lineType; }
    public void setLineType(String lineType) { this.lineType = lineType; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public BigDecimal getImpact() { return impact; }
    public void setImpact(BigDecimal impact) { this.impact = impact; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
