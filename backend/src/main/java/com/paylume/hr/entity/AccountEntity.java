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
@Table(name = "accounts")
public class AccountEntity {
    @Column(name = "id", nullable = true)
    @Id
    private String id;
    @Column(name = "company_id", nullable = true)
    private String companyId;
    @Column(name = "manager_id", nullable = true)
    private String managerId;
    @Column(name = "email", nullable = false)
    private String email;
    @Column(name = "name", nullable = false)
    private String name;
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;
    @Column(name = "role", nullable = false)
    private String role;
    @Column(name = "employment_status", nullable = false)
    private String employmentStatus;
    @Column(name = "start_date", nullable = true)
    private LocalDate startDate;
    @Column(name = "job_title", nullable = true)
    private String jobTitle;
    @Column(name = "department", nullable = true)
    private String department;
    @Column(name = "end_date", nullable = true)
    private LocalDate endDate;
    @Column(name = "offboarding_reason", nullable = true)
    private String offboardingReason;
    @Column(name = "leave_until", nullable = true)
    private LocalDate leaveUntil;
    @Column(name = "email_verified", nullable = false)
    private Boolean emailVerified;
    @Column(name = "mfa_enabled", nullable = false)
    private Boolean mfaEnabled;
    @Column(name = "mfa_secret_encrypted", nullable = true)
    private String mfaSecretEncrypted;
    @Column(name = "mfa_pending_secret_encrypted", nullable = true)
    private String mfaPendingSecretEncrypted;
    @Column(name = "mfa_failed_attempts", nullable = false)
    private Integer mfaFailedAttempts;
    @Column(name = "mfa_locked_until", nullable = true)
    private OffsetDateTime mfaLockedUntil;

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
    public Boolean getEmailVerified() { return emailVerified; }
    public void setEmailVerified(Boolean emailVerified) { this.emailVerified = emailVerified; }
    public Boolean getMfaEnabled() { return mfaEnabled; }
    public void setMfaEnabled(Boolean mfaEnabled) { this.mfaEnabled = mfaEnabled; }
    public String getMfaSecretEncrypted() { return mfaSecretEncrypted; }
    public void setMfaSecretEncrypted(String mfaSecretEncrypted) { this.mfaSecretEncrypted = mfaSecretEncrypted; }
    public String getMfaPendingSecretEncrypted() { return mfaPendingSecretEncrypted; }
    public void setMfaPendingSecretEncrypted(String mfaPendingSecretEncrypted) { this.mfaPendingSecretEncrypted = mfaPendingSecretEncrypted; }
    public Integer getMfaFailedAttempts() { return mfaFailedAttempts; }
    public void setMfaFailedAttempts(Integer mfaFailedAttempts) { this.mfaFailedAttempts = mfaFailedAttempts; }
    public OffsetDateTime getMfaLockedUntil() { return mfaLockedUntil; }
    public void setMfaLockedUntil(OffsetDateTime mfaLockedUntil) { this.mfaLockedUntil = mfaLockedUntil; }
}
