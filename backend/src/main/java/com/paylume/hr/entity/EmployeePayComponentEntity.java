package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "employee_pay_components")
public class EmployeePayComponentEntity {
    @Column(name = "id", nullable = true)
    @Id
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "employee_id", nullable = false)
    private String employeeId;
    @Column(name = "name", nullable = false)
    private String name;
    @Column(name = "component_type", nullable = false)
    private String componentType;
    @Column(name = "monthly_amount", nullable = false)
    private BigDecimal monthlyAmount;
    @Column(name = "statutory_code", nullable = true)
    private String statutoryCode;
    @Column(name = "active", nullable = false)
    private Boolean active;
    @Column(name = "counts_as_wages", nullable = false)
    private Boolean countsAsWages;
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public EmployeePayComponentEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getComponentType() { return componentType; }
    public void setComponentType(String componentType) { this.componentType = componentType; }
    public BigDecimal getMonthlyAmount() { return monthlyAmount; }
    public void setMonthlyAmount(BigDecimal monthlyAmount) { this.monthlyAmount = monthlyAmount; }
    public String getStatutoryCode() { return statutoryCode; }
    public void setStatutoryCode(String statutoryCode) { this.statutoryCode = statutoryCode; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public Boolean getCountsAsWages() { return countsAsWages; }
    public void setCountsAsWages(Boolean countsAsWages) { this.countsAsWages = countsAsWages; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
