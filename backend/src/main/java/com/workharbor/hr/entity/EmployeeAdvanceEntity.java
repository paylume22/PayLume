package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
@JdbcTable("employee_advances")
public class EmployeeAdvanceEntity {
    @JdbcId @JdbcColumn("id") private String id;
    @JdbcColumn("company_id") private String companyId;
    @JdbcColumn("employee_id") private String employeeId;
    @JdbcColumn("name") private String name;
    @JdbcColumn("advance_type") private String advanceType;
    @JdbcColumn("principal_amount") private BigDecimal principalAmount;
    @JdbcColumn("outstanding_balance") private BigDecimal outstandingBalance;
    @JdbcColumn("monthly_installment") private BigDecimal monthlyInstallment;
    @JdbcColumn("installment_count") private Integer installmentCount;
    @JdbcColumn("installments_recovered") private Integer installmentsRecovered;
    @JdbcColumn("first_recovery_month") private LocalDate firstRecoveryMonth;
    @JdbcColumn("next_recovery_month") private LocalDate nextRecoveryMonth;
    @JdbcColumn("payroll_rule_id") private String payrollRuleId;
    @JdbcColumn("status") private String status;
    @JdbcColumn("created_by") private String createdBy;
    @JdbcColumn("created_at") private OffsetDateTime createdAt;
    @JdbcColumn("updated_at") private OffsetDateTime updatedAt;

    public EmployeeAdvanceEntity() {}
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAdvanceType() { return advanceType; }
    public void setAdvanceType(String advanceType) { this.advanceType = advanceType; }
    public BigDecimal getPrincipalAmount() { return principalAmount; }
    public void setPrincipalAmount(BigDecimal principalAmount) { this.principalAmount = principalAmount; }
    public BigDecimal getOutstandingBalance() { return outstandingBalance; }
    public void setOutstandingBalance(BigDecimal outstandingBalance) { this.outstandingBalance = outstandingBalance; }
    public BigDecimal getMonthlyInstallment() { return monthlyInstallment; }
    public void setMonthlyInstallment(BigDecimal monthlyInstallment) { this.monthlyInstallment = monthlyInstallment; }
    public Integer getInstallmentCount() { return installmentCount; }
    public void setInstallmentCount(Integer installmentCount) { this.installmentCount = installmentCount; }
    public Integer getInstallmentsRecovered() { return installmentsRecovered; }
    public void setInstallmentsRecovered(Integer installmentsRecovered) { this.installmentsRecovered = installmentsRecovered; }
    public LocalDate getFirstRecoveryMonth() { return firstRecoveryMonth; }
    public void setFirstRecoveryMonth(LocalDate firstRecoveryMonth) { this.firstRecoveryMonth = firstRecoveryMonth; }
    public LocalDate getNextRecoveryMonth() { return nextRecoveryMonth; }
    public void setNextRecoveryMonth(LocalDate nextRecoveryMonth) { this.nextRecoveryMonth = nextRecoveryMonth; }
    public String getPayrollRuleId() { return payrollRuleId; }
    public void setPayrollRuleId(String payrollRuleId) { this.payrollRuleId = payrollRuleId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
