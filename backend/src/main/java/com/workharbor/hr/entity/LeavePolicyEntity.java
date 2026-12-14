package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.LocalDate;
@JdbcTable("leave_policies")
public class LeavePolicyEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("leave_type_id")
    private String leaveTypeId;
    @JdbcColumn("annual_allowance")
    private BigDecimal annualAllowance;
    @JdbcColumn("monthly_accrual")
    private BigDecimal monthlyAccrual;
    @JdbcColumn("carryover_limit")
    private BigDecimal carryoverLimit;
    @JdbcColumn("effective_on")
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
