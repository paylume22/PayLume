package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "payroll_rule_lines")
public class PayrollRuleLineEntity {
    @Id @Column(name = "id", nullable = false) private String id;
    @Column(name = "company_id", nullable = false) private String companyId;
    @Column(name = "run_id", nullable = false) private String runId;
    @Column(name = "run_item_id", nullable = false) private String runItemId;
    @Column(name = "employee_id", nullable = false) private String employeeId;
    @Column(name = "rule_id", nullable = false) private String ruleId;
    @Column(name = "statutory_code") private String statutoryCode;
    @Column(name = "eligibility_ceiling") private BigDecimal eligibilityCeiling;
    @Column(name = "rounding_mode", nullable = false) private String roundingMode;
    @Column(name = "rule_name", nullable = false) private String ruleName;
    @Column(name = "category", nullable = false) private String category;
    @Column(name = "kind", nullable = false) private String kind;
    @Column(name = "value_type", nullable = false) private String valueType;
    @Column(name = "rule_value", nullable = false) private BigDecimal ruleValue;
    @Column(name = "based_on") private String basedOn;
    @Column(name = "max_cap") private BigDecimal maxCap;
    @Column(name = "prorate_fixed", nullable = false) private Boolean prorateFixed;
    @Column(name = "proration_ratio", nullable = false) private BigDecimal prorationRatio;
    @Column(name = "base_amount", nullable = false) private BigDecimal baseAmount;
    @Column(name = "calculated_amount", nullable = false) private BigDecimal calculatedAmount;
    @Column(name = "amount", nullable = false) private BigDecimal amount;
    @Column(name = "adjustment_reason") private String adjustmentReason;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;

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
