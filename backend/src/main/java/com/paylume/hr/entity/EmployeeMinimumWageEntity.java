package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "employee_minimum_wage_settings")
public class EmployeeMinimumWageEntity {
    @Id @Column(name = "employee_id", nullable = false) private String employeeId;
    @Column(name = "company_id", nullable = false) private String companyId;
    @Column(name = "minimum_monthly_wage", nullable = false) private BigDecimal minimumMonthlyWage;
    @Column(name = "updated_by", nullable = false) private String updatedBy;
    @Column(name = "updated_at", nullable = false) private OffsetDateTime updatedAt;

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
