package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.LocalDate;
import java.time.OffsetDateTime;
@JdbcTable("leave_requests")
public class LeaveRequestEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("employee_id")
    private String employeeId;
    @JdbcColumn("reviewer_id")
    private String reviewerId;
    @JdbcColumn("leave_type")
    private String leaveType;
    @JdbcColumn("leave_type_code")
    private String leaveTypeCode;
    @JdbcColumn("leave_type_name")
    private String leaveTypeName;
    @JdbcColumn("leave_type_paid")
    private Boolean leaveTypePaid;
    @JdbcColumn("start_on")
    private LocalDate startOn;
    @JdbcColumn("end_on")
    private LocalDate endOn;
    @JdbcColumn("status")
    private String status;
    @JdbcColumn("review_note")
    private String reviewNote;
    @JdbcColumn("created_at")
    private OffsetDateTime createdAt;
    @JdbcColumn("decided_at")
    private OffsetDateTime decidedAt;
    @JdbcColumn("cancelled_at")
    private OffsetDateTime cancelledAt;
    @JdbcColumn("insufficient_balance")
    private Boolean insufficientBalance;

    public LeaveRequestEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getReviewerId() { return reviewerId; }
    public void setReviewerId(String reviewerId) { this.reviewerId = reviewerId; }
    public String getLeaveType() { return leaveType; }
    public void setLeaveType(String leaveType) { this.leaveType = leaveType; }
    public String getLeaveTypeCode() { return leaveTypeCode; }
    public void setLeaveTypeCode(String leaveTypeCode) { this.leaveTypeCode = leaveTypeCode; }
    public String getLeaveTypeName() { return leaveTypeName; }
    public void setLeaveTypeName(String leaveTypeName) { this.leaveTypeName = leaveTypeName; }
    public Boolean getLeaveTypePaid() { return leaveTypePaid; }
    public void setLeaveTypePaid(Boolean leaveTypePaid) { this.leaveTypePaid = leaveTypePaid; }
    public LocalDate getStartOn() { return startOn; }
    public void setStartOn(LocalDate startOn) { this.startOn = startOn; }
    public LocalDate getEndOn() { return endOn; }
    public void setEndOn(LocalDate endOn) { this.endOn = endOn; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getDecidedAt() { return decidedAt; }
    public void setDecidedAt(OffsetDateTime decidedAt) { this.decidedAt = decidedAt; }
    public OffsetDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(OffsetDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
    public Boolean getInsufficientBalance() { return insufficientBalance; }
    public void setInsufficientBalance(Boolean insufficientBalance) { this.insufficientBalance = insufficientBalance; }
}
