package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
@JdbcTable("employee_salary_revision_arrears")
public class EmployeeSalaryRevisionArrearEntity {
    @JdbcId @JdbcColumn("id") private String id;
    @JdbcColumn("company_id") private String companyId;
    @JdbcColumn("revision_id") private String revisionId;
    @JdbcColumn("employee_id") private String employeeId;
    @JdbcColumn("original_run_id") private String originalRunId;
    @JdbcColumn("old_monthly_total") private BigDecimal oldMonthlyTotal;
    @JdbcColumn("new_monthly_total") private BigDecimal newMonthlyTotal;
    @JdbcColumn("impact") private BigDecimal impact;
    @JdbcColumn("affected_days") private Integer affectedDays;
    @JdbcColumn("reason") private String reason;
    @JdbcColumn("created_by") private String createdBy;
    @JdbcColumn("created_at") private OffsetDateTime createdAt;
    @JdbcColumn("applied_run_id") private String appliedRunId;
    @JdbcColumn("applied_at") private OffsetDateTime appliedAt;

    public EmployeeSalaryRevisionArrearEntity() {}
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getRevisionId() { return revisionId; }
    public void setRevisionId(String revisionId) { this.revisionId = revisionId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getOriginalRunId() { return originalRunId; }
    public void setOriginalRunId(String originalRunId) { this.originalRunId = originalRunId; }
    public BigDecimal getOldMonthlyTotal() { return oldMonthlyTotal; }
    public void setOldMonthlyTotal(BigDecimal oldMonthlyTotal) { this.oldMonthlyTotal = oldMonthlyTotal; }
    public BigDecimal getNewMonthlyTotal() { return newMonthlyTotal; }
    public void setNewMonthlyTotal(BigDecimal newMonthlyTotal) { this.newMonthlyTotal = newMonthlyTotal; }
    public BigDecimal getImpact() { return impact; }
    public void setImpact(BigDecimal impact) { this.impact = impact; }
    public Integer getAffectedDays() { return affectedDays; }
    public void setAffectedDays(Integer affectedDays) { this.affectedDays = affectedDays; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public String getAppliedRunId() { return appliedRunId; }
    public void setAppliedRunId(String appliedRunId) { this.appliedRunId = appliedRunId; }
    public OffsetDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(OffsetDateTime appliedAt) { this.appliedAt = appliedAt; }
}
