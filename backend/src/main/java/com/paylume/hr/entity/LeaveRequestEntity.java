package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "leave_requests")
public class LeaveRequestEntity {
    @Column(name = "id", nullable = true)
    @Id
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "employee_id", nullable = false)
    private String employeeId;
    @Column(name = "reviewer_id", nullable = false)
    private String reviewerId;
    @Column(name = "leave_type", nullable = false)
    private String leaveType;
    @Column(name = "leave_type_code")
    private String leaveTypeCode;
    @Column(name = "leave_type_name")
    private String leaveTypeName;
    @Column(name = "leave_type_paid")
    private Boolean leaveTypePaid;
    @Column(name = "start_on", nullable = false)
    private LocalDate startOn;
    @Column(name = "end_on", nullable = false)
    private LocalDate endOn;
    @Column(name = "status", nullable = false)
    private String status;
    @Column(name = "review_note", nullable = true)
    private String reviewNote;
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
    @Column(name = "decided_at", nullable = true)
    private OffsetDateTime decidedAt;
    @Column(name = "cancelled_at", nullable = true)
    private OffsetDateTime cancelledAt;
    @Column(name = "insufficient_balance", nullable = false)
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
