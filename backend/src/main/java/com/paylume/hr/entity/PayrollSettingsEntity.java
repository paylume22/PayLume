package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "payroll_settings")
public class PayrollSettingsEntity {
    @Column(name = "company_id", nullable = true)
    @Id
    private String companyId;
    @Column(name = "legal_name", nullable = true)
    private String legalName;
    @Column(name = "company_pan")
    // TODO hardening: encrypt company PAN at rest before launch.
    private String companyPan;
    @Column(name = "company_tan")
    private String companyTan;
    @Column(name = "registered_address")
    private String registeredAddress;
    @Column(name = "pf_establishment_code")
    private String pfEstablishmentCode;
    @Column(name = "esi_code")
    private String esiCode;
    @Column(name = "owner_salary_enabled", nullable = false)
    private Boolean ownerSalaryEnabled;
    @Column(name = "owner_salary_start_date")
    private LocalDate ownerSalaryStartDate;
    @Column(name = "leave_encashment_basis", nullable = false)
    private String leaveEncashmentBasis;
    @Column(name = "former_employee_read_only_days", nullable = false)
    private Integer formerEmployeeReadOnlyDays;
    @Column(name = "state_code", nullable = false)
    private String stateCode;
    @Column(name = "currency", nullable = false)
    private String currency;
    @Column(name = "lop_day_divisor", nullable = false)
    private BigDecimal lopDayDivisor;
    @Column(name = "pt_enabled", nullable = false)
    private Boolean ptEnabled;
    @Column(name = "pt_salary_threshold", nullable = false)
    private BigDecimal ptSalaryThreshold;
    @Column(name = "pt_monthly_amount", nullable = false)
    private BigDecimal ptMonthlyAmount;
    @Column(name = "pt_february_amount", nullable = false)
    private BigDecimal ptFebruaryAmount;
    @Column(name = "lwf_enabled", nullable = false)
    private Boolean lwfEnabled;
    @Column(name = "lwf_employee_amount", nullable = false)
    private BigDecimal lwfEmployeeAmount;
    @Column(name = "lwf_employer_amount", nullable = false)
    private BigDecimal lwfEmployerAmount;
    @Column(name = "lwf_deduction_month", nullable = false)
    private Integer lwfDeductionMonth;
    @Column(name = "employee_deduction_warning_percent", nullable = false)
    private BigDecimal employeeDeductionWarningPercent;
    @Column(name = "statutory_rounding_mode", nullable = false)
    private String statutoryRoundingMode;
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public PayrollSettingsEntity() {}

    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getLegalName() { return legalName; }
    public void setLegalName(String legalName) { this.legalName = legalName; }
    public String getCompanyPan() { return companyPan; }
    public void setCompanyPan(String companyPan) { this.companyPan = companyPan; }
    public String getCompanyTan() { return companyTan; }
    public void setCompanyTan(String companyTan) { this.companyTan = companyTan; }
    public String getRegisteredAddress() { return registeredAddress; }
    public void setRegisteredAddress(String registeredAddress) { this.registeredAddress = registeredAddress; }
    public String getPfEstablishmentCode() { return pfEstablishmentCode; }
    public void setPfEstablishmentCode(String pfEstablishmentCode) { this.pfEstablishmentCode = pfEstablishmentCode; }
    public String getEsiCode() { return esiCode; }
    public void setEsiCode(String esiCode) { this.esiCode = esiCode; }
    public Boolean getOwnerSalaryEnabled() { return ownerSalaryEnabled; }
    public void setOwnerSalaryEnabled(Boolean ownerSalaryEnabled) { this.ownerSalaryEnabled = ownerSalaryEnabled; }
    public LocalDate getOwnerSalaryStartDate() { return ownerSalaryStartDate; }
    public void setOwnerSalaryStartDate(LocalDate ownerSalaryStartDate) { this.ownerSalaryStartDate = ownerSalaryStartDate; }
    public String getLeaveEncashmentBasis() { return leaveEncashmentBasis; }
    public void setLeaveEncashmentBasis(String leaveEncashmentBasis) { this.leaveEncashmentBasis = leaveEncashmentBasis; }
    public Integer getFormerEmployeeReadOnlyDays() { return formerEmployeeReadOnlyDays; }
    public void setFormerEmployeeReadOnlyDays(Integer formerEmployeeReadOnlyDays) { this.formerEmployeeReadOnlyDays = formerEmployeeReadOnlyDays; }
    public String getStateCode() { return stateCode; }
    public void setStateCode(String stateCode) { this.stateCode = stateCode; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public BigDecimal getLopDayDivisor() { return lopDayDivisor; }
    public void setLopDayDivisor(BigDecimal lopDayDivisor) { this.lopDayDivisor = lopDayDivisor; }
    public Boolean getPtEnabled() { return ptEnabled; }
    public void setPtEnabled(Boolean ptEnabled) { this.ptEnabled = ptEnabled; }
    public BigDecimal getPtSalaryThreshold() { return ptSalaryThreshold; }
    public void setPtSalaryThreshold(BigDecimal ptSalaryThreshold) { this.ptSalaryThreshold = ptSalaryThreshold; }
    public BigDecimal getPtMonthlyAmount() { return ptMonthlyAmount; }
    public void setPtMonthlyAmount(BigDecimal ptMonthlyAmount) { this.ptMonthlyAmount = ptMonthlyAmount; }
    public BigDecimal getPtFebruaryAmount() { return ptFebruaryAmount; }
    public void setPtFebruaryAmount(BigDecimal ptFebruaryAmount) { this.ptFebruaryAmount = ptFebruaryAmount; }
    public Boolean getLwfEnabled() { return lwfEnabled; }
    public void setLwfEnabled(Boolean lwfEnabled) { this.lwfEnabled = lwfEnabled; }
    public BigDecimal getLwfEmployeeAmount() { return lwfEmployeeAmount; }
    public void setLwfEmployeeAmount(BigDecimal lwfEmployeeAmount) { this.lwfEmployeeAmount = lwfEmployeeAmount; }
    public BigDecimal getLwfEmployerAmount() { return lwfEmployerAmount; }
    public void setLwfEmployerAmount(BigDecimal lwfEmployerAmount) { this.lwfEmployerAmount = lwfEmployerAmount; }
    public Integer getLwfDeductionMonth() { return lwfDeductionMonth; }
    public void setLwfDeductionMonth(Integer lwfDeductionMonth) { this.lwfDeductionMonth = lwfDeductionMonth; }
    public BigDecimal getEmployeeDeductionWarningPercent() { return employeeDeductionWarningPercent; }
    public void setEmployeeDeductionWarningPercent(BigDecimal employeeDeductionWarningPercent) { this.employeeDeductionWarningPercent = employeeDeductionWarningPercent; }
    public String getStatutoryRoundingMode() { return statutoryRoundingMode; }
    public void setStatutoryRoundingMode(String statutoryRoundingMode) { this.statutoryRoundingMode = statutoryRoundingMode; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
