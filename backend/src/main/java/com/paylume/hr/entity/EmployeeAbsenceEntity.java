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
@Table(name = "employee_absences")
public class EmployeeAbsenceEntity {
    @Column(name = "id", nullable = true)
    @Id
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "employee_id", nullable = false)
    private String employeeId;
    @Column(name = "start_on", nullable = false)
    private LocalDate startOn;
    @Column(name = "planned_end_on", nullable = false)
    private LocalDate plannedEndOn;
    @Column(name = "actual_end_on", nullable = true)
    private LocalDate actualEndOn;
    @Column(name = "reason", nullable = false)
    private String reason;
    @Column(name = "created_at", nullable = false)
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
