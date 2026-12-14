package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
@JdbcTable("employee_salary_revision_components")
public class EmployeeSalaryRevisionComponentEntity {
    @JdbcId @JdbcColumn("id") private String id;
    @JdbcColumn("company_id") private String companyId;
    @JdbcColumn("revision_id") private String revisionId;
    @JdbcColumn("employee_id") private String employeeId;
    @JdbcColumn("name") private String name;
    @JdbcColumn("component_type") private String componentType;
    @JdbcColumn("monthly_amount") private BigDecimal monthlyAmount;
    @JdbcColumn("statutory_code") private String statutoryCode;
    @JdbcColumn("counts_as_wages") private Boolean countsAsWages;

    public EmployeeSalaryRevisionComponentEntity() {}
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getRevisionId() { return revisionId; }
    public void setRevisionId(String revisionId) { this.revisionId = revisionId; }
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
    public Boolean getCountsAsWages() { return countsAsWages; }
    public void setCountsAsWages(Boolean countsAsWages) { this.countsAsWages = countsAsWages; }
}
