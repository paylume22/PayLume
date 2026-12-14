package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
@JdbcTable("payroll_rule_lines")
public class PayrollRuleLineEntity {
    @JdbcId @JdbcColumn("id") private String id;
    @JdbcColumn("company_id") private String companyId;
    @JdbcColumn("run_id") private String runId;
    @JdbcColumn("run_item_id") private String runItemId;
    @JdbcColumn("employee_id") private String employeeId;
    @JdbcColumn("rule_id") private String ruleId;
    @JdbcColumn("statutory_code") private String statutoryCode;
    @JdbcColumn("eligibility_ceiling") private BigDecimal eligibilityCeiling;
    @JdbcColumn("rounding_mode") private String roundingMode;
    @JdbcColumn("rule_name") private String ruleName;
    @JdbcColumn("category") private String category;
    @JdbcColumn("kind") private String kind;
    @JdbcColumn("value_type") private String valueType;
    @JdbcColumn("rule_value") private BigDecimal ruleValue;
    @JdbcColumn("based_on") private String basedOn;
    @JdbcColumn("max_cap") private BigDecimal maxCap;
    @JdbcColumn("prorate_fixed") private Boolean prorateFixed;
    @JdbcColumn("proration_ratio") private BigDecimal prorationRatio;
    @JdbcColumn("base_amount") private BigDecimal baseAmount;
    @JdbcColumn("calculated_amount") private BigDecimal calculatedAmount;
    @JdbcColumn("amount") private BigDecimal amount;
    @JdbcColumn("adjustment_reason") private String adjustmentReason;
    @JdbcColumn("created_at") private OffsetDateTime createdAt;

    public PayrollRuleLineEntity() {}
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
    public String getRuleId() { return ruleId; }
    public void setRuleId(String ruleId) { this.ruleId = ruleId; }
    public String getStatutoryCode() { return statutoryCode; }
    public void setStatutoryCode(String statutoryCode) { this.statutoryCode = statutoryCode; }
    public BigDecimal getEligibilityCeiling() { return eligibilityCeiling; }
    public void setEligibilityCeiling(BigDecimal eligibilityCeiling) { this.eligibilityCeiling = eligibilityCeiling; }
    public String getRoundingMode() { return roundingMode; }
    public void setRoundingMode(String roundingMode) { this.roundingMode = roundingMode; }
    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public String getValueType() { return valueType; }
    public void setValueType(String valueType) { this.valueType = valueType; }
    public BigDecimal getRuleValue() { return ruleValue; }
    public void setRuleValue(BigDecimal ruleValue) { this.ruleValue = ruleValue; }
    public String getBasedOn() { return basedOn; }
    public void setBasedOn(String basedOn) { this.basedOn = basedOn; }
    public BigDecimal getMaxCap() { return maxCap; }
    public void setMaxCap(BigDecimal maxCap) { this.maxCap = maxCap; }
    public Boolean getProrateFixed() { return prorateFixed; }
    public void setProrateFixed(Boolean prorateFixed) { this.prorateFixed = prorateFixed; }
    public BigDecimal getProrationRatio() { return prorationRatio; }
    public void setProrationRatio(BigDecimal prorationRatio) { this.prorationRatio = prorationRatio; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public void setBaseAmount(BigDecimal baseAmount) { this.baseAmount = baseAmount; }
    public BigDecimal getCalculatedAmount() { return calculatedAmount; }
    public void setCalculatedAmount(BigDecimal calculatedAmount) { this.calculatedAmount = calculatedAmount; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getAdjustmentReason() { return adjustmentReason; }
    public void setAdjustmentReason(String adjustmentReason) { this.adjustmentReason = adjustmentReason; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
