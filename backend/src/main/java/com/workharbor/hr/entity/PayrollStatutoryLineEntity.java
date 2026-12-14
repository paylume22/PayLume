package com.workharbor.hr.entity;

import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@JdbcTable("payroll_statutory_lines")
public class PayrollStatutoryLineEntity {
    @JdbcId @JdbcColumn("id") private String id;
    @JdbcColumn("company_id") private String companyId;
    @JdbcColumn("run_id") private String runId;
    @JdbcColumn("run_item_id") private String runItemId;
    @JdbcColumn("employee_id") private String employeeId;
    @JdbcColumn("employee_name") private String employeeName;
    @JdbcColumn("statutory_code") private String statutoryCode;
    @JdbcColumn("rule_name") private String ruleName;
    @JdbcColumn("category") private String category;
    @JdbcColumn("rate") private BigDecimal rate;
    @JdbcColumn("based_on") private String basedOn;
    @JdbcColumn("base_amount") private BigDecimal baseAmount;
    @JdbcColumn("eligibility_ceiling") private BigDecimal eligibilityCeiling;
    @JdbcColumn("contribution_on_actual") private Boolean contributionOnActual;
    @JdbcColumn("days_worked") private BigDecimal daysWorked;
    @JdbcColumn("esi_daily_wage_exemption") private BigDecimal esiDailyWageExemption;
    @JdbcColumn("period_length_days") private Integer periodLengthDays;
    @JdbcColumn("rounding_mode") private String roundingMode;
    @JdbcColumn("calculated_amount") private BigDecimal calculatedAmount;
    @JdbcColumn("amount") private BigDecimal amount;
    @JdbcColumn("adjustment_reason") private String adjustmentReason;
    @JdbcColumn("created_at") private OffsetDateTime createdAt;

    public PayrollStatutoryLineEntity() {}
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
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public String getStatutoryCode() { return statutoryCode; }
    public void setStatutoryCode(String statutoryCode) { this.statutoryCode = statutoryCode; }
    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public BigDecimal getRate() { return rate; }
    public void setRate(BigDecimal rate) { this.rate = rate; }
    public String getBasedOn() { return basedOn; }
    public void setBasedOn(String basedOn) { this.basedOn = basedOn; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public void setBaseAmount(BigDecimal baseAmount) { this.baseAmount = baseAmount; }
    public BigDecimal getEligibilityCeiling() { return eligibilityCeiling; }
    public void setEligibilityCeiling(BigDecimal eligibilityCeiling) { this.eligibilityCeiling = eligibilityCeiling; }
    public Boolean getContributionOnActual() { return contributionOnActual; }
    public void setContributionOnActual(Boolean contributionOnActual) { this.contributionOnActual = contributionOnActual; }
    public BigDecimal getDaysWorked() { return daysWorked; }
    public void setDaysWorked(BigDecimal daysWorked) { this.daysWorked = daysWorked; }
    public BigDecimal getEsiDailyWageExemption() { return esiDailyWageExemption; }
    public void setEsiDailyWageExemption(BigDecimal esiDailyWageExemption) { this.esiDailyWageExemption = esiDailyWageExemption; }
    public Integer getPeriodLengthDays() { return periodLengthDays; }
    public void setPeriodLengthDays(Integer periodLengthDays) { this.periodLengthDays = periodLengthDays; }
    public String getRoundingMode() { return roundingMode; }
    public void setRoundingMode(String roundingMode) { this.roundingMode = roundingMode; }
    public BigDecimal getCalculatedAmount() { return calculatedAmount; }
    public void setCalculatedAmount(BigDecimal calculatedAmount) { this.calculatedAmount = calculatedAmount; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getAdjustmentReason() { return adjustmentReason; }
    public void setAdjustmentReason(String adjustmentReason) { this.adjustmentReason = adjustmentReason; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
