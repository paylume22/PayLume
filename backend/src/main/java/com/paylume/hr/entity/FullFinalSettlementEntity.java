package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "full_final_settlements")
public class FullFinalSettlementEntity {
    @Id @Column(name = "id", nullable = false)
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "employee_id", nullable = false)
    private String employeeId;
    @Column(name = "last_working_day", nullable = false)
    private LocalDate lastWorkingDay;
    @Column(name = "employment_start_date", nullable = false)
    private LocalDate employmentStartDate;
    @Column(name = "exit_reason", nullable = false)
    private String exitReason;
    @Column(name = "notice_period_days", nullable = false)
    private Integer noticePeriodDays;
    @Column(name = "notice_days_served", nullable = false)
    private Integer noticeDaysServed;
    @Column(name = "notice_decision", nullable = false)
    private String noticeDecision;
    @Column(name = "notice_pay_days", nullable = false)
    private Integer noticePayDays;
    @Column(name = "fixed_term", nullable = false)
    private Boolean fixedTerm;
    @Column(name = "status", nullable = false)
    private String status;
    @Column(name = "currency", nullable = false)
    private String currency;
    @Column(name = "worked_calendar_days", nullable = false)
    private Integer workedCalendarDays;
    @Column(name = "salary_worked_amount", nullable = false)
    private BigDecimal salaryWorkedAmount;
    @Column(name = "salary_lop_days", nullable = false)
    private BigDecimal salaryLopDays;
    @Column(name = "salary_lop_deduction", nullable = false)
    private BigDecimal salaryLopDeduction;
    @Column(name = "salary_payable", nullable = false)
    private BigDecimal salaryPayable;
    @Column(name = "leave_encashment_basis", nullable = false)
    private String leaveEncashmentBasis;
    @Column(name = "leave_encashment_days", nullable = false)
    private BigDecimal leaveEncashmentDays;
    @Column(name = "leave_encashment_rate", nullable = false)
    private BigDecimal leaveEncashmentRate;
    @Column(name = "leave_encashment_amount", nullable = false)
    private BigDecimal leaveEncashmentAmount;
    @Column(name = "gratuity_wage_base", nullable = false)
    private BigDecimal gratuityWageBase;
    @Column(name = "gratuity_service_years", nullable = false)
    private Integer gratuityServiceYears;
    @Column(name = "gratuity_amount", nullable = false)
    private BigDecimal gratuityAmount;
    @Column(name = "gratuity_note")
    private String gratuityNote;
    @Column(name = "net_amount", nullable = false)
    private BigDecimal netAmount;
    @Column(name = "created_by", nullable = false)
    private String createdBy;
    @Column(name = "approved_by")
    private String approvedBy;
    @Column(name = "approved_at")
    private OffsetDateTime approvedAt;
    @Column(name = "paid_by")
    private String paidBy;
    @Column(name = "paid_at")
    private OffsetDateTime paidAt;
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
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
