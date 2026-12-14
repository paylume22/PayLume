package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
@JdbcTable("payroll_deduction_rules")
public class PayrollDeductionRuleEntity {
    @JdbcId @JdbcColumn("id") private String id;
    @JdbcColumn("company_id") private String companyId;
    @JdbcColumn("name") private String name;
    @JdbcColumn("category") private String category;
    @JdbcColumn("kind") private String kind;
    @JdbcColumn("value_type") private String valueType;
    @JdbcColumn("value") private BigDecimal value;
    @JdbcColumn("based_on") private String basedOn;
    @JdbcColumn("applies_to") private String appliesTo;
    @JdbcColumn("start_month") private LocalDate startMonth;
    @JdbcColumn("end_month") private LocalDate endMonth;
    @JdbcColumn("max_cap") private BigDecimal maxCap;
    @JdbcColumn("prorate_fixed") private Boolean prorateFixed;
    @JdbcColumn("active") private Boolean active;
    @JdbcColumn("statutory_code") private String statutoryCode;
    @JdbcColumn("created_at") private OffsetDateTime createdAt;
    @JdbcColumn("updated_at") private OffsetDateTime updatedAt;

    public PayrollDeductionRuleEntity() {}
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public String getValueType() { return valueType; }
    public void setValueType(String valueType) { this.valueType = valueType; }
    public BigDecimal getValue() { return value; }
    public void setValue(BigDecimal value) { this.value = value; }
    public String getBasedOn() { return basedOn; }
    public void setBasedOn(String basedOn) { this.basedOn = basedOn; }
    public String getAppliesTo() { return appliesTo; }
    public void setAppliesTo(String appliesTo) { this.appliesTo = appliesTo; }
    public LocalDate getStartMonth() { return startMonth; }
    public void setStartMonth(LocalDate startMonth) { this.startMonth = startMonth; }
    public LocalDate getEndMonth() { return endMonth; }
    public void setEndMonth(LocalDate endMonth) { this.endMonth = endMonth; }
    public BigDecimal getMaxCap() { return maxCap; }
    public void setMaxCap(BigDecimal maxCap) { this.maxCap = maxCap; }
    public Boolean getProrateFixed() { return prorateFixed; }
    public void setProrateFixed(Boolean prorateFixed) { this.prorateFixed = prorateFixed; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public String getStatutoryCode() { return statutoryCode; }
    public void setStatutoryCode(String statutoryCode) { this.statutoryCode = statutoryCode; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
