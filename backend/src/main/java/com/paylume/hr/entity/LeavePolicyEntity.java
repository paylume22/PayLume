package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "leave_policies")
public class LeavePolicyEntity {
    @Column(name = "id", nullable = true)
    @Id
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "leave_type_id", nullable = false)
    private String leaveTypeId;
    @Column(name = "annual_allowance", nullable = false)
    private BigDecimal annualAllowance;
    @Column(name = "monthly_accrual", nullable = false)
    private BigDecimal monthlyAccrual;
    @Column(name = "carryover_limit", nullable = false)
    private BigDecimal carryoverLimit;
    @Column(name = "effective_on", nullable = false)
    private LocalDate effectiveOn;

    public LeavePolicyEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getLeaveTypeId() { return leaveTypeId; }
    public void setLeaveTypeId(String leaveTypeId) { this.leaveTypeId = leaveTypeId; }
    public BigDecimal getAnnualAllowance() { return annualAllowance; }
    public void setAnnualAllowance(BigDecimal annualAllowance) { this.annualAllowance = annualAllowance; }
    public BigDecimal getMonthlyAccrual() { return monthlyAccrual; }
    public void setMonthlyAccrual(BigDecimal monthlyAccrual) { this.monthlyAccrual = monthlyAccrual; }
    public BigDecimal getCarryoverLimit() { return carryoverLimit; }
    public void setCarryoverLimit(BigDecimal carryoverLimit) { this.carryoverLimit = carryoverLimit; }
    public LocalDate getEffectiveOn() { return effectiveOn; }
    public void setEffectiveOn(LocalDate effectiveOn) { this.effectiveOn = effectiveOn; }
}
