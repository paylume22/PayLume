package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.OffsetDateTime;
@JdbcTable("payroll_deduction_assignments")
public class PayrollDeductionAssignmentEntity {
    @JdbcId @JdbcColumn("id") private String id;
    @JdbcColumn("company_id") private String companyId;
    @JdbcColumn("rule_id") private String ruleId;
    @JdbcColumn("employee_id") private String employeeId;
    @JdbcColumn("included") private Boolean included;
    @JdbcColumn("reason") private String reason;
    @JdbcColumn("updated_by") private String updatedBy;
    @JdbcColumn("updated_at") private OffsetDateTime updatedAt;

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
