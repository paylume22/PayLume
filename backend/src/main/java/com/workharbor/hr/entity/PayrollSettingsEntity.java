package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcEncrypted;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.LocalDate;
@JdbcTable("payroll_settings")
public class PayrollSettingsEntity {
    @JdbcColumn("company_id")
    @JdbcId
    private String companyId;
    @JdbcColumn("legal_name")
    private String legalName;
    @JdbcColumn("company_pan")
    @JdbcEncrypted
    private String companyPan;
    @JdbcColumn("company_tan")
    private String companyTan;
    @JdbcColumn("registered_address")
    private String registeredAddress;
    @JdbcColumn("pf_establishment_code")
    private String pfEstablishmentCode;
    @JdbcColumn("esi_code")
    private String esiCode;
    @JdbcColumn("owner_salary_enabled")
    private Boolean ownerSalaryEnabled;
    @JdbcColumn("owner_salary_start_date")
    private LocalDate ownerSalaryStartDate;
    @JdbcColumn("leave_encashment_basis")
    private String leaveEncashmentBasis;
    @JdbcColumn("former_employee_read_only_days")
    private Integer formerEmployeeReadOnlyDays;
    @JdbcColumn("state_code")
    private String stateCode;
    @JdbcColumn("currency")
    private String currency;
    @JdbcColumn("lop_day_divisor")
    private BigDecimal lopDayDivisor;
    @JdbcColumn("pt_enabled")
    private Boolean ptEnabled;
    @JdbcColumn("pt_salary_threshold")
    private BigDecimal ptSalaryThreshold;
    @JdbcColumn("pt_monthly_amount")
    private BigDecimal ptMonthlyAmount;
    @JdbcColumn("pt_february_amount")
    private BigDecimal ptFebruaryAmount;
    @JdbcColumn("lwf_enabled")
    private Boolean lwfEnabled;
    @JdbcColumn("lwf_employee_amount")
    private BigDecimal lwfEmployeeAmount;
    @JdbcColumn("lwf_employer_amount")
    private BigDecimal lwfEmployerAmount;
    @JdbcColumn("lwf_deduction_month")
    private Integer lwfDeductionMonth;
    @JdbcColumn("employee_deduction_warning_percent")
    private BigDecimal employeeDeductionWarningPercent;
    @JdbcColumn("statutory_rounding_mode")
    private String statutoryRoundingMode;
    @JdbcColumn("esi_enabled") private Boolean esiEnabled;
    @JdbcColumn("esi_employee_rate") private BigDecimal esiEmployeeRate;
    @JdbcColumn("esi_employer_rate") private BigDecimal esiEmployerRate;
    @JdbcColumn("esi_wage_ceiling") private BigDecimal esiWageCeiling;
    @JdbcColumn("esi_disabled_person_ceiling") private BigDecimal esiDisabledPersonCeiling;
    @JdbcColumn("esi_daily_wage_exemption") private BigDecimal esiDailyWageExemption;
    @JdbcColumn("pf_enabled") private Boolean pfEnabled;
    @JdbcColumn("pf_employee_rate") private BigDecimal pfEmployeeRate;
    @JdbcColumn("pf_employer_rate") private BigDecimal pfEmployerRate;
    @JdbcColumn("pf_eps_rate") private BigDecimal pfEpsRate;
    @JdbcColumn("pf_wage_ceiling") private BigDecimal pfWageCeiling;
    @JdbcColumn("pf_edli_rate") private BigDecimal pfEdliRate;
    @JdbcColumn("pf_admin_rate") private BigDecimal pfAdminRate;
    @JdbcColumn("updated_at")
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
    public Boolean getEsiEnabled() { return esiEnabled; }
    public void setEsiEnabled(Boolean esiEnabled) { this.esiEnabled = esiEnabled; }
    public BigDecimal getEsiEmployeeRate() { return esiEmployeeRate; }
    public void setEsiEmployeeRate(BigDecimal esiEmployeeRate) { this.esiEmployeeRate = esiEmployeeRate; }
    public BigDecimal getEsiEmployerRate() { return esiEmployerRate; }
    public void setEsiEmployerRate(BigDecimal esiEmployerRate) { this.esiEmployerRate = esiEmployerRate; }
    public BigDecimal getEsiWageCeiling() { return esiWageCeiling; }
    public void setEsiWageCeiling(BigDecimal esiWageCeiling) { this.esiWageCeiling = esiWageCeiling; }
    public BigDecimal getEsiDisabledPersonCeiling() { return esiDisabledPersonCeiling; }
    public void setEsiDisabledPersonCeiling(BigDecimal esiDisabledPersonCeiling) { this.esiDisabledPersonCeiling = esiDisabledPersonCeiling; }
    public BigDecimal getEsiDailyWageExemption() { return esiDailyWageExemption; }
    public void setEsiDailyWageExemption(BigDecimal esiDailyWageExemption) { this.esiDailyWageExemption = esiDailyWageExemption; }
    public Boolean getPfEnabled() { return pfEnabled; }
    public void setPfEnabled(Boolean pfEnabled) { this.pfEnabled = pfEnabled; }
    public BigDecimal getPfEmployeeRate() { return pfEmployeeRate; }
    public void setPfEmployeeRate(BigDecimal pfEmployeeRate) { this.pfEmployeeRate = pfEmployeeRate; }
    public BigDecimal getPfEmployerRate() { return pfEmployerRate; }
    public void setPfEmployerRate(BigDecimal pfEmployerRate) { this.pfEmployerRate = pfEmployerRate; }
    public BigDecimal getPfEpsRate() { return pfEpsRate; }
    public void setPfEpsRate(BigDecimal pfEpsRate) { this.pfEpsRate = pfEpsRate; }
    public BigDecimal getPfWageCeiling() { return pfWageCeiling; }
    public void setPfWageCeiling(BigDecimal pfWageCeiling) { this.pfWageCeiling = pfWageCeiling; }
    public BigDecimal getPfEdliRate() { return pfEdliRate; }
    public void setPfEdliRate(BigDecimal pfEdliRate) { this.pfEdliRate = pfEdliRate; }
    public BigDecimal getPfAdminRate() { return pfAdminRate; }
    public void setPfAdminRate(BigDecimal pfAdminRate) { this.pfAdminRate = pfAdminRate; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
