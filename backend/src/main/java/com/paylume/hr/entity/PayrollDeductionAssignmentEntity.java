package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "payroll_deduction_assignments")
public class PayrollDeductionAssignmentEntity {
    @Id @Column(name = "id", nullable = false) private String id;
    @Column(name = "company_id", nullable = false) private String companyId;
    @Column(name = "rule_id", nullable = false) private String ruleId;
    @Column(name = "employee_id", nullable = false) private String employeeId;
    @Column(name = "included", nullable = false) private Boolean included;
    @Column(name = "reason") private String reason;
    @Column(name = "updated_by", nullable = false) private String updatedBy;
    @Column(name = "updated_at", nullable = false) private OffsetDateTime updatedAt;

    public PayrollDeductionAssignmentEntity() {}
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getRuleId() { return ruleId; }
    public void setRuleId(String ruleId) { this.ruleId = ruleId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public Boolean getIncluded() { return included; }
    public void setIncluded(Boolean included) { this.included = included; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
