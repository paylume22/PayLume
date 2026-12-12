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
@Table(name = "payroll_run_items")
public class PayrollRunItemEntity {
    @Column(name = "id", nullable = true)
    @Id
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "run_id", nullable = false)
    private String runId;
    @Column(name = "employee_id", nullable = false)
    private String employeeId;
    @Column(name = "employee_name", nullable = false)
    private String employeeName;
    @Column(name = "work_email", nullable = false)
    private String workEmail;
    @Column(name = "base_salary", nullable = false)
    private BigDecimal baseSalary;
    @Column(name = "recurring_earnings", nullable = false)
    private BigDecimal recurringEarnings;
    @Column(name = "variable_earnings", nullable = false)
    private BigDecimal variableEarnings;
    @Column(name = "lop_days", nullable = false)
    private BigDecimal lopDays;
    @Column(name = "lop_deduction", nullable = false)
    private BigDecimal lopDeduction;
    @Column(name = "professional_tax", nullable = false)
    private BigDecimal professionalTax;
    @Column(name = "lwf_employee", nullable = false)
    private BigDecimal lwfEmployee;
    @Column(name = "recurring_deductions", nullable = false)
    private BigDecimal recurringDeductions;
    @Column(name = "tax_withheld", nullable = false)
    private BigDecimal taxWithheld;
    @Column(name = "other_deductions", nullable = false)
    private BigDecimal otherDeductions;
    @Column(name = "employer_contributions", nullable = false)
    private BigDecimal employerContributions;
    @Column(name = "gross_pay", nullable = false)
    private BigDecimal grossPay;
    @Column(name = "statutory_wages")
    private BigDecimal statutoryWages;
    @Column(name = "wage_components_before_lop", nullable = false)
    private BigDecimal wageComponentsBeforeLop;
    @Column(name = "net_pay", nullable = false)
    private BigDecimal netPay;
    @Column(name = "notes", nullable = true)
    private String notes;
    @Column(name = "created_at", nullable = false)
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
