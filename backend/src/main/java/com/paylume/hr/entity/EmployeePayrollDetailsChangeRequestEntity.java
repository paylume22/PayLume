package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "employee_payroll_detail_change_requests")
public class EmployeePayrollDetailsChangeRequestEntity {
    @Id
    @Column(name = "id", nullable = false)
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "employee_id", nullable = false)
    private String employeeId;
    @Column(name = "requested_by", nullable = false)
    private String requestedBy;
    @Column(name = "account_holder_name")
    private String accountHolderName;
    @Column(name = "bank_name")
    private String bankName;
    @Column(name = "account_number")
    // TODO hardening: encrypt pending account-number changes at rest before launch.
    private String accountNumber;
    @Column(name = "ifsc")
    private String ifsc;
    @Column(name = "pan")
    // TODO hardening: encrypt pending PAN changes at rest before launch.
    private String pan;
    @Column(name = "uan")
    private String uan;
    @Column(name = "esi_ip_number")
    private String esiIpNumber;
    @Column(name = "status", nullable = false)
    private String status;
    @Column(name = "requested_at", nullable = false)
    private OffsetDateTime requestedAt;
    @Column(name = "reviewed_by")
    private String reviewedBy;
    @Column(name = "reviewed_at")
    private OffsetDateTime reviewedAt;
    @Column(name = "review_note")
    private String reviewNote;

    public EmployeePayrollDetailsChangeRequestEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getRequestedBy() { return requestedBy; }
    public void setRequestedBy(String requestedBy) { this.requestedBy = requestedBy; }
    public String getAccountHolderName() { return accountHolderName; }
    public void setAccountHolderName(String accountHolderName) { this.accountHolderName = accountHolderName; }
    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }
    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }
    public String getIfsc() { return ifsc; }
    public void setIfsc(String ifsc) { this.ifsc = ifsc; }
    public String getPan() { return pan; }
    public void setPan(String pan) { this.pan = pan; }
    public String getUan() { return uan; }
    public void setUan(String uan) { this.uan = uan; }
    public String getEsiIpNumber() { return esiIpNumber; }
    public void setEsiIpNumber(String esiIpNumber) { this.esiIpNumber = esiIpNumber; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public OffsetDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(OffsetDateTime requestedAt) { this.requestedAt = requestedAt; }
    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }
    public OffsetDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(OffsetDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }
}
