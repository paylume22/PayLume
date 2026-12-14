package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcEncrypted;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.OffsetDateTime;
@JdbcTable("employee_payroll_detail_change_requests")
public class EmployeePayrollDetailsChangeRequestEntity {
    @JdbcId
    @JdbcColumn("id")
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("employee_id")
    private String employeeId;
    @JdbcColumn("requested_by")
    private String requestedBy;
    @JdbcColumn("account_holder_name")
    @JdbcEncrypted
    private String accountHolderName;
    @JdbcColumn("bank_name")
    @JdbcEncrypted
    private String bankName;
    @JdbcColumn("account_number")
    @JdbcEncrypted
    private String accountNumber;
    @JdbcColumn("ifsc")
    @JdbcEncrypted
    private String ifsc;
    @JdbcColumn("pan")
    @JdbcEncrypted
    private String pan;
    @JdbcColumn("uan")
    private String uan;
    @JdbcColumn("esi_ip_number")
    private String esiIpNumber;
    @JdbcColumn("status")
    private String status;
    @JdbcColumn("requested_at")
    private OffsetDateTime requestedAt;
    @JdbcColumn("reviewed_by")
    private String reviewedBy;
    @JdbcColumn("reviewed_at")
    private OffsetDateTime reviewedAt;
    @JdbcColumn("review_note")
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
