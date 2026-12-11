package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "attendance_edit_history")
public class AttendanceEditHistoryEntity {
    @Id
    @Column(name = "id", nullable = false)
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "attendance_record_id", nullable = false)
    private String attendanceRecordId;
    @Column(name = "employee_id", nullable = false)
    private String employeeId;
    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;
    @Column(name = "old_status")
    private String oldStatus;
    @Column(name = "new_status", nullable = false)
    private String newStatus;
    @Column(name = "old_check_in")
    private LocalTime oldCheckIn;
    @Column(name = "new_check_in")
    private LocalTime newCheckIn;
    @Column(name = "old_check_out")
    private LocalTime oldCheckOut;
    @Column(name = "new_check_out")
    private LocalTime newCheckOut;
    @Column(name = "old_note", length = 500)
    private String oldNote;
    @Column(name = "new_note", length = 500)
    private String newNote;
    @Column(name = "old_source")
    private String oldSource;
    @Column(name = "new_source", nullable = false)
    private String newSource;
    @Column(name = "old_confirmed_by")
    private String oldConfirmedBy;
    @Column(name = "new_confirmed_by")
    private String newConfirmedBy;
    @Column(name = "old_confirmed_at")
    private OffsetDateTime oldConfirmedAt;
    @Column(name = "new_confirmed_at")
    private OffsetDateTime newConfirmedAt;
    @Column(name = "edited_by", nullable = false)
    private String editedBy;
    @Column(name = "edited_at", nullable = false)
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
