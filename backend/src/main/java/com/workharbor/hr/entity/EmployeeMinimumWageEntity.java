package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
@JdbcTable("employee_minimum_wage_settings")
public class EmployeeMinimumWageEntity {
    @JdbcId @JdbcColumn("employee_id") private String employeeId;
    @JdbcColumn("company_id") private String companyId;
    @JdbcColumn("minimum_monthly_wage") private BigDecimal minimumMonthlyWage;
    @JdbcColumn("updated_by") private String updatedBy;
    @JdbcColumn("updated_at") private OffsetDateTime updatedAt;

    public EmployeeMinimumWageEntity() {}
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public BigDecimal getMinimumMonthlyWage() { return minimumMonthlyWage; }
    public void setMinimumMonthlyWage(BigDecimal minimumMonthlyWage) { this.minimumMonthlyWage = minimumMonthlyWage; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
