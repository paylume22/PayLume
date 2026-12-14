package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
@JdbcTable("attendance_records")
public class AttendanceRecordEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("employee_id")
    private String employeeId;
    @JdbcColumn("leave_request_id")
    private String leaveRequestId;
    @JdbcColumn("work_date")
    private LocalDate workDate;
    @JdbcColumn("check_in")
    private LocalTime checkIn;
    @JdbcColumn("check_out")
    private LocalTime checkOut;
    @JdbcColumn("status")
    private String status;
    @JdbcColumn("note")
    private String note;
    @JdbcColumn("updated_by")
    private String updatedBy;
    @JdbcColumn("updated_at")
    private OffsetDateTime updatedAt;
    @JdbcColumn("source")
    private String source;
    @JdbcColumn("confirmed_by")
    private String confirmedBy;
    @JdbcColumn("confirmed_at")
    private OffsetDateTime confirmedAt;

    public AttendanceRecordEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getLeaveRequestId() { return leaveRequestId; }
    public void setLeaveRequestId(String leaveRequestId) { this.leaveRequestId = leaveRequestId; }
    public LocalDate getWorkDate() { return workDate; }
    public void setWorkDate(LocalDate workDate) { this.workDate = workDate; }
    public LocalTime getCheckIn() { return checkIn; }
    public void setCheckIn(LocalTime checkIn) { this.checkIn = checkIn; }
    public LocalTime getCheckOut() { return checkOut; }
    public void setCheckOut(LocalTime checkOut) { this.checkOut = checkOut; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getConfirmedBy() { return confirmedBy; }
    public void setConfirmedBy(String confirmedBy) { this.confirmedBy = confirmedBy; }
    public OffsetDateTime getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(OffsetDateTime confirmedAt) { this.confirmedAt = confirmedAt; }
}
