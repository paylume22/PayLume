package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.LocalDate;
import java.time.OffsetDateTime;
@JdbcTable("employee_absences")
public class EmployeeAbsenceEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("employee_id")
    private String employeeId;
    @JdbcColumn("start_on")
    private LocalDate startOn;
    @JdbcColumn("planned_end_on")
    private LocalDate plannedEndOn;
    @JdbcColumn("actual_end_on")
    private LocalDate actualEndOn;
    @JdbcColumn("reason")
    private String reason;
    @JdbcColumn("created_at")
    private OffsetDateTime createdAt;

    public EmployeeAbsenceEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public LocalDate getStartOn() { return startOn; }
    public void setStartOn(LocalDate startOn) { this.startOn = startOn; }
    public LocalDate getPlannedEndOn() { return plannedEndOn; }
    public void setPlannedEndOn(LocalDate plannedEndOn) { this.plannedEndOn = plannedEndOn; }
    public LocalDate getActualEndOn() { return actualEndOn; }
    public void setActualEndOn(LocalDate actualEndOn) { this.actualEndOn = actualEndOn; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
