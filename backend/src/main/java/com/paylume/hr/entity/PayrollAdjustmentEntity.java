package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "payroll_adjustments")
public class PayrollAdjustmentEntity {
    @Id @Column(name = "id", nullable = false) private String id;
    @Column(name = "company_id", nullable = false) private String companyId;
    @Column(name = "run_id", nullable = false) private String runId;
    @Column(name = "run_item_id", nullable = false) private String runItemId;
    @Column(name = "employee_id", nullable = false) private String employeeId;
    @Column(name = "original_run_id", nullable = false) private String originalRunId;
    @Column(name = "line_type", nullable = false) private String lineType;
    @Column(name = "name", nullable = false) private String name;
    @Column(name = "amount", nullable = false) private BigDecimal amount;
    @Column(name = "impact", nullable = false) private BigDecimal impact;
    @Column(name = "reason", nullable = false) private String reason;
    @Column(name = "created_by", nullable = false) private String createdBy;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;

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
