package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "employee_salary_revision_arrears")
public class EmployeeSalaryRevisionArrearEntity {
    @Id @Column(name = "id", nullable = false) private String id;
    @Column(name = "company_id", nullable = false) private String companyId;
    @Column(name = "revision_id", nullable = false) private String revisionId;
    @Column(name = "employee_id", nullable = false) private String employeeId;
    @Column(name = "original_run_id", nullable = false) private String originalRunId;
    @Column(name = "old_monthly_total", nullable = false) private BigDecimal oldMonthlyTotal;
    @Column(name = "new_monthly_total", nullable = false) private BigDecimal newMonthlyTotal;
    @Column(name = "impact", nullable = false) private BigDecimal impact;
    @Column(name = "affected_days", nullable = false) private Integer affectedDays;
    @Column(name = "reason", nullable = false) private String reason;
    @Column(name = "created_by", nullable = false) private String createdBy;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @Column(name = "applied_run_id") private String appliedRunId;
    @Column(name = "applied_at") private OffsetDateTime appliedAt;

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
