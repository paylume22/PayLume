package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.LocalDate;
@JdbcTable("accounts")
public class AccountEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("manager_id")
    private String managerId;
    @JdbcColumn("email")
    private String email;
    @JdbcColumn("name")
    private String name;
    @JdbcColumn("password_hash")
    private String passwordHash;
    @JdbcColumn("role")
    private String role;
    @JdbcColumn("employment_status")
    private String employmentStatus;
    @JdbcColumn("start_date")
    private LocalDate startDate;
    @JdbcColumn("job_title")
    private String jobTitle;
    @JdbcColumn("department")
    private String department;
    @JdbcColumn("end_date")
    private LocalDate endDate;
    @JdbcColumn("offboarding_reason")
    private String offboardingReason;
    @JdbcColumn("leave_until")
    private LocalDate leaveUntil;

    public AccountEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getManagerId() { return managerId; }
    public void setManagerId(String managerId) { this.managerId = managerId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getEmploymentStatus() { return employmentStatus; }
    public void setEmploymentStatus(String employmentStatus) { this.employmentStatus = employmentStatus; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getOffboardingReason() { return offboardingReason; }
    public void setOffboardingReason(String offboardingReason) { this.offboardingReason = offboardingReason; }
    public LocalDate getLeaveUntil() { return leaveUntil; }
    public void setLeaveUntil(LocalDate leaveUntil) { this.leaveUntil = leaveUntil; }
}
