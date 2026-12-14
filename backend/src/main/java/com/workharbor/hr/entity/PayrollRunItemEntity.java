package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
@JdbcTable("payroll_run_items")
public class PayrollRunItemEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("run_id")
    private String runId;
    @JdbcColumn("employee_id")
    private String employeeId;
    @JdbcColumn("employee_name")
    private String employeeName;
    @JdbcColumn("work_email")
    private String workEmail;
    @JdbcColumn("base_salary")
    private BigDecimal baseSalary;
    @JdbcColumn("recurring_earnings")
    private BigDecimal recurringEarnings;
    @JdbcColumn("variable_earnings")
    private BigDecimal variableEarnings;
    @JdbcColumn("lop_days")
    private BigDecimal lopDays;
    @JdbcColumn("lop_deduction")
    private BigDecimal lopDeduction;
    @JdbcColumn("professional_tax")
    private BigDecimal professionalTax;
    @JdbcColumn("lwf_employee")
    private BigDecimal lwfEmployee;
    @JdbcColumn("recurring_deductions")
    private BigDecimal recurringDeductions;
    @JdbcColumn("tax_withheld")
    private BigDecimal taxWithheld;
    @JdbcColumn("other_deductions")
    private BigDecimal otherDeductions;
    @JdbcColumn("employer_contributions")
    private BigDecimal employerContributions;
    @JdbcColumn("gross_pay")
    private BigDecimal grossPay;
    @JdbcColumn("statutory_wages")
    private BigDecimal statutoryWages;
    @JdbcColumn("wage_components_before_lop")
    private BigDecimal wageComponentsBeforeLop;
    @JdbcColumn("net_pay")
    private BigDecimal netPay;
    @JdbcColumn("notes")
    private String notes;
    @JdbcColumn("created_at")
    private OffsetDateTime createdAt;

    public PayrollRunItemEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getRunId() { return runId; }
    public void setRunId(String runId) { this.runId = runId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public String getWorkEmail() { return workEmail; }
    public void setWorkEmail(String workEmail) { this.workEmail = workEmail; }
    public BigDecimal getBaseSalary() { return baseSalary; }
    public void setBaseSalary(BigDecimal baseSalary) { this.baseSalary = baseSalary; }
    public BigDecimal getRecurringEarnings() { return recurringEarnings; }
    public void setRecurringEarnings(BigDecimal recurringEarnings) { this.recurringEarnings = recurringEarnings; }
    public BigDecimal getVariableEarnings() { return variableEarnings; }
    public void setVariableEarnings(BigDecimal variableEarnings) { this.variableEarnings = variableEarnings; }
    public BigDecimal getLopDays() { return lopDays; }
    public void setLopDays(BigDecimal lopDays) { this.lopDays = lopDays; }
    public BigDecimal getLopDeduction() { return lopDeduction; }
    public void setLopDeduction(BigDecimal lopDeduction) { this.lopDeduction = lopDeduction; }
    public BigDecimal getProfessionalTax() { return professionalTax; }
    public void setProfessionalTax(BigDecimal professionalTax) { this.professionalTax = professionalTax; }
    public BigDecimal getLwfEmployee() { return lwfEmployee; }
    public void setLwfEmployee(BigDecimal lwfEmployee) { this.lwfEmployee = lwfEmployee; }
    public BigDecimal getRecurringDeductions() { return recurringDeductions; }
    public void setRecurringDeductions(BigDecimal recurringDeductions) { this.recurringDeductions = recurringDeductions; }
    public BigDecimal getTaxWithheld() { return taxWithheld; }
    public void setTaxWithheld(BigDecimal taxWithheld) { this.taxWithheld = taxWithheld; }
    public BigDecimal getOtherDeductions() { return otherDeductions; }
    public void setOtherDeductions(BigDecimal otherDeductions) { this.otherDeductions = otherDeductions; }
    public BigDecimal getEmployerContributions() { return employerContributions; }
    public void setEmployerContributions(BigDecimal employerContributions) { this.employerContributions = employerContributions; }
    public BigDecimal getGrossPay() { return grossPay; }
    public void setGrossPay(BigDecimal grossPay) { this.grossPay = grossPay; }
    public BigDecimal getStatutoryWages() { return statutoryWages; }
    public void setStatutoryWages(BigDecimal statutoryWages) { this.statutoryWages = statutoryWages; }
    public BigDecimal getWageComponentsBeforeLop() { return wageComponentsBeforeLop; }
    public void setWageComponentsBeforeLop(BigDecimal wageComponentsBeforeLop) { this.wageComponentsBeforeLop = wageComponentsBeforeLop; }
    public BigDecimal getNetPay() { return netPay; }
    public void setNetPay(BigDecimal netPay) { this.netPay = netPay; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
