package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
@JdbcTable("full_final_settlements")
public class FullFinalSettlementEntity {
    @JdbcId @JdbcColumn("id")
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("employee_id")
    private String employeeId;
    @JdbcColumn("last_working_day")
    private LocalDate lastWorkingDay;
    @JdbcColumn("employment_start_date")
    private LocalDate employmentStartDate;
    @JdbcColumn("exit_reason")
    private String exitReason;
    @JdbcColumn("notice_period_days")
    private Integer noticePeriodDays;
    @JdbcColumn("notice_days_served")
    private Integer noticeDaysServed;
    @JdbcColumn("notice_decision")
    private String noticeDecision;
    @JdbcColumn("notice_pay_days")
    private Integer noticePayDays;
    @JdbcColumn("fixed_term")
    private Boolean fixedTerm;
    @JdbcColumn("status")
    private String status;
    @JdbcColumn("currency")
    private String currency;
    @JdbcColumn("worked_calendar_days")
    private Integer workedCalendarDays;
    @JdbcColumn("salary_worked_amount")
    private BigDecimal salaryWorkedAmount;
    @JdbcColumn("salary_lop_days")
    private BigDecimal salaryLopDays;
    @JdbcColumn("salary_lop_deduction")
    private BigDecimal salaryLopDeduction;
    @JdbcColumn("salary_payable")
    private BigDecimal salaryPayable;
    @JdbcColumn("leave_encashment_basis")
    private String leaveEncashmentBasis;
    @JdbcColumn("leave_encashment_days")
    private BigDecimal leaveEncashmentDays;
    @JdbcColumn("leave_encashment_rate")
    private BigDecimal leaveEncashmentRate;
    @JdbcColumn("leave_encashment_amount")
    private BigDecimal leaveEncashmentAmount;
    @JdbcColumn("gratuity_wage_base")
    private BigDecimal gratuityWageBase;
    @JdbcColumn("gratuity_service_years")
    private Integer gratuityServiceYears;
    @JdbcColumn("gratuity_amount")
    private BigDecimal gratuityAmount;
    @JdbcColumn("gratuity_note")
    private String gratuityNote;
    @JdbcColumn("net_amount")
    private BigDecimal netAmount;
    @JdbcColumn("created_by")
    private String createdBy;
    @JdbcColumn("approved_by")
    private String approvedBy;
    @JdbcColumn("approved_at")
    private OffsetDateTime approvedAt;
    @JdbcColumn("paid_by")
    private String paidBy;
    @JdbcColumn("paid_at")
    private OffsetDateTime paidAt;
    @JdbcColumn("created_at")
    private OffsetDateTime createdAt;
    @JdbcColumn("updated_at")
    private OffsetDateTime updatedAt;

    public FullFinalSettlementEntity() {}
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public LocalDate getLastWorkingDay() { return lastWorkingDay; }
    public void setLastWorkingDay(LocalDate lastWorkingDay) { this.lastWorkingDay = lastWorkingDay; }
    public LocalDate getEmploymentStartDate() { return employmentStartDate; }
    public void setEmploymentStartDate(LocalDate employmentStartDate) { this.employmentStartDate = employmentStartDate; }
    public String getExitReason() { return exitReason; }
    public void setExitReason(String exitReason) { this.exitReason = exitReason; }
    public Integer getNoticePeriodDays() { return noticePeriodDays; }
    public void setNoticePeriodDays(Integer noticePeriodDays) { this.noticePeriodDays = noticePeriodDays; }
    public Integer getNoticeDaysServed() { return noticeDaysServed; }
    public void setNoticeDaysServed(Integer noticeDaysServed) { this.noticeDaysServed = noticeDaysServed; }
    public String getNoticeDecision() { return noticeDecision; }
    public void setNoticeDecision(String noticeDecision) { this.noticeDecision = noticeDecision; }
    public Integer getNoticePayDays() { return noticePayDays; }
    public void setNoticePayDays(Integer noticePayDays) { this.noticePayDays = noticePayDays; }
    public Boolean getFixedTerm() { return fixedTerm; }
    public void setFixedTerm(Boolean fixedTerm) { this.fixedTerm = fixedTerm; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Integer getWorkedCalendarDays() { return workedCalendarDays; }
    public void setWorkedCalendarDays(Integer workedCalendarDays) { this.workedCalendarDays = workedCalendarDays; }
    public BigDecimal getSalaryWorkedAmount() { return salaryWorkedAmount; }
    public void setSalaryWorkedAmount(BigDecimal salaryWorkedAmount) { this.salaryWorkedAmount = salaryWorkedAmount; }
    public BigDecimal getSalaryLopDays() { return salaryLopDays; }
    public void setSalaryLopDays(BigDecimal salaryLopDays) { this.salaryLopDays = salaryLopDays; }
    public BigDecimal getSalaryLopDeduction() { return salaryLopDeduction; }
    public void setSalaryLopDeduction(BigDecimal salaryLopDeduction) { this.salaryLopDeduction = salaryLopDeduction; }
    public BigDecimal getSalaryPayable() { return salaryPayable; }
    public void setSalaryPayable(BigDecimal salaryPayable) { this.salaryPayable = salaryPayable; }
    public String getLeaveEncashmentBasis() { return leaveEncashmentBasis; }
    public void setLeaveEncashmentBasis(String leaveEncashmentBasis) { this.leaveEncashmentBasis = leaveEncashmentBasis; }
    public BigDecimal getLeaveEncashmentDays() { return leaveEncashmentDays; }
    public void setLeaveEncashmentDays(BigDecimal leaveEncashmentDays) { this.leaveEncashmentDays = leaveEncashmentDays; }
    public BigDecimal getLeaveEncashmentRate() { return leaveEncashmentRate; }
    public void setLeaveEncashmentRate(BigDecimal leaveEncashmentRate) { this.leaveEncashmentRate = leaveEncashmentRate; }
    public BigDecimal getLeaveEncashmentAmount() { return leaveEncashmentAmount; }
    public void setLeaveEncashmentAmount(BigDecimal leaveEncashmentAmount) { this.leaveEncashmentAmount = leaveEncashmentAmount; }
    public BigDecimal getGratuityWageBase() { return gratuityWageBase; }
    public void setGratuityWageBase(BigDecimal gratuityWageBase) { this.gratuityWageBase = gratuityWageBase; }
    public Integer getGratuityServiceYears() { return gratuityServiceYears; }
    public void setGratuityServiceYears(Integer gratuityServiceYears) { this.gratuityServiceYears = gratuityServiceYears; }
    public BigDecimal getGratuityAmount() { return gratuityAmount; }
    public void setGratuityAmount(BigDecimal gratuityAmount) { this.gratuityAmount = gratuityAmount; }
    public String getGratuityNote() { return gratuityNote; }
    public void setGratuityNote(String gratuityNote) { this.gratuityNote = gratuityNote; }
    public BigDecimal getNetAmount() { return netAmount; }
    public void setNetAmount(BigDecimal netAmount) { this.netAmount = netAmount; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    public OffsetDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(OffsetDateTime approvedAt) { this.approvedAt = approvedAt; }
    public String getPaidBy() { return paidBy; }
    public void setPaidBy(String paidBy) { this.paidBy = paidBy; }
    public OffsetDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(OffsetDateTime paidAt) { this.paidAt = paidAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
