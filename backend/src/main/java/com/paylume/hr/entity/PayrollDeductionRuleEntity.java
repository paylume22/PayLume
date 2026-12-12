package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "payroll_deduction_rules")
public class PayrollDeductionRuleEntity {
    @Id @Column(name = "id", nullable = false) private String id;
    @Column(name = "company_id", nullable = false) private String companyId;
    @Column(name = "name", nullable = false) private String name;
    @Column(name = "category", nullable = false) private String category;
    @Column(name = "kind", nullable = false) private String kind;
    @Column(name = "value_type", nullable = false) private String valueType;
    @Column(name = "value", nullable = false) private BigDecimal value;
    @Column(name = "based_on") private String basedOn;
    @Column(name = "applies_to", nullable = false) private String appliesTo;
    @Column(name = "start_month", nullable = false) private LocalDate startMonth;
    @Column(name = "end_month") private LocalDate endMonth;
    @Column(name = "max_cap") private BigDecimal maxCap;
    @Column(name = "prorate_fixed", nullable = false) private Boolean prorateFixed;
    @Column(name = "active", nullable = false) private Boolean active;
    @Column(name = "statutory_code") private String statutoryCode;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private OffsetDateTime updatedAt;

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
