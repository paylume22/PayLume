package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
@JdbcTable("attendance_edit_history")
public class AttendanceEditHistoryEntity {
    @JdbcId
    @JdbcColumn("id")
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("attendance_record_id")
    private String attendanceRecordId;
    @JdbcColumn("employee_id")
    private String employeeId;
    @JdbcColumn("work_date")
    private LocalDate workDate;
    @JdbcColumn("old_status")
    private String oldStatus;
    @JdbcColumn("new_status")
    private String newStatus;
    @JdbcColumn("old_check_in")
    private LocalTime oldCheckIn;
    @JdbcColumn("new_check_in")
    private LocalTime newCheckIn;
    @JdbcColumn("old_check_out")
    private LocalTime oldCheckOut;
    @JdbcColumn("new_check_out")
    private LocalTime newCheckOut;
    @JdbcColumn("old_note")
    private String oldNote;
    @JdbcColumn("new_note")
    private String newNote;
    @JdbcColumn("old_source")
    private String oldSource;
    @JdbcColumn("new_source")
    private String newSource;
    @JdbcColumn("old_confirmed_by")
    private String oldConfirmedBy;
    @JdbcColumn("new_confirmed_by")
    private String newConfirmedBy;
    @JdbcColumn("old_confirmed_at")
    private OffsetDateTime oldConfirmedAt;
    @JdbcColumn("new_confirmed_at")
    private OffsetDateTime newConfirmedAt;
    @JdbcColumn("edited_by")
    private String editedBy;
    @JdbcColumn("edited_at")
    private OffsetDateTime editedAt;

    public AttendanceEditHistoryEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getAttendanceRecordId() { return attendanceRecordId; }
    public void setAttendanceRecordId(String attendanceRecordId) { this.attendanceRecordId = attendanceRecordId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public LocalDate getWorkDate() { return workDate; }
    public void setWorkDate(LocalDate workDate) { this.workDate = workDate; }
    public String getOldStatus() { return oldStatus; }
    public void setOldStatus(String oldStatus) { this.oldStatus = oldStatus; }
    public String getNewStatus() { return newStatus; }
    public void setNewStatus(String newStatus) { this.newStatus = newStatus; }
    public LocalTime getOldCheckIn() { return oldCheckIn; }
    public void setOldCheckIn(LocalTime oldCheckIn) { this.oldCheckIn = oldCheckIn; }
    public LocalTime getNewCheckIn() { return newCheckIn; }
    public void setNewCheckIn(LocalTime newCheckIn) { this.newCheckIn = newCheckIn; }
    public LocalTime getOldCheckOut() { return oldCheckOut; }
    public void setOldCheckOut(LocalTime oldCheckOut) { this.oldCheckOut = oldCheckOut; }
    public LocalTime getNewCheckOut() { return newCheckOut; }
    public void setNewCheckOut(LocalTime newCheckOut) { this.newCheckOut = newCheckOut; }
    public String getOldNote() { return oldNote; }
    public void setOldNote(String oldNote) { this.oldNote = oldNote; }
    public String getNewNote() { return newNote; }
    public void setNewNote(String newNote) { this.newNote = newNote; }
    public String getOldSource() { return oldSource; }
    public void setOldSource(String oldSource) { this.oldSource = oldSource; }
    public String getNewSource() { return newSource; }
    public void setNewSource(String newSource) { this.newSource = newSource; }
    public String getOldConfirmedBy() { return oldConfirmedBy; }
    public void setOldConfirmedBy(String oldConfirmedBy) { this.oldConfirmedBy = oldConfirmedBy; }
    public String getNewConfirmedBy() { return newConfirmedBy; }
    public void setNewConfirmedBy(String newConfirmedBy) { this.newConfirmedBy = newConfirmedBy; }
    public OffsetDateTime getOldConfirmedAt() { return oldConfirmedAt; }
    public void setOldConfirmedAt(OffsetDateTime oldConfirmedAt) { this.oldConfirmedAt = oldConfirmedAt; }
    public OffsetDateTime getNewConfirmedAt() { return newConfirmedAt; }
    public void setNewConfirmedAt(OffsetDateTime newConfirmedAt) { this.newConfirmedAt = newConfirmedAt; }
    public String getEditedBy() { return editedBy; }
    public void setEditedBy(String editedBy) { this.editedBy = editedBy; }
    public OffsetDateTime getEditedAt() { return editedAt; }
    public void setEditedAt(OffsetDateTime editedAt) { this.editedAt = editedAt; }
}
