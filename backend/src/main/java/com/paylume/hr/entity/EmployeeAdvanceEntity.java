package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "employee_advances")
public class EmployeeAdvanceEntity {
    @Id @Column(name = "id", nullable = false) private String id;
    @Column(name = "company_id", nullable = false) private String companyId;
    @Column(name = "employee_id", nullable = false) private String employeeId;
    @Column(name = "name", nullable = false) private String name;
    @Column(name = "advance_type", nullable = false) private String advanceType;
    @Column(name = "principal_amount", nullable = false) private BigDecimal principalAmount;
    @Column(name = "outstanding_balance", nullable = false) private BigDecimal outstandingBalance;
    @Column(name = "monthly_installment", nullable = false) private BigDecimal monthlyInstallment;
    @Column(name = "installment_count", nullable = false) private Integer installmentCount;
    @Column(name = "installments_recovered", nullable = false) private Integer installmentsRecovered;
    @Column(name = "first_recovery_month", nullable = false) private LocalDate firstRecoveryMonth;
    @Column(name = "next_recovery_month", nullable = false) private LocalDate nextRecoveryMonth;
    @Column(name = "payroll_rule_id", nullable = false) private String payrollRuleId;
    @Column(name = "status", nullable = false) private String status;
    @Column(name = "created_by", nullable = false) private String createdBy;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private OffsetDateTime updatedAt;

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
