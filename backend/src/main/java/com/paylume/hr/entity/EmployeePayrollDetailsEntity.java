package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "employee_payroll_details")
public class EmployeePayrollDetailsEntity {
    @Id
    @Column(name = "employee_id", nullable = false)
    private String employeeId;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "account_holder_name")
    private String accountHolderName;
    @Column(name = "bank_name")
    private String bankName;
    @Column(name = "account_number")
    // TODO hardening: encrypt account numbers at rest before launch.
    private String accountNumber;
    @Column(name = "ifsc")
    private String ifsc;
    @Column(name = "pan")
    // TODO hardening: encrypt PAN at rest before launch.
    private String pan;
    @Column(name = "uan")
    private String uan;
    @Column(name = "esi_ip_number")
    private String esiIpNumber;
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public EmployeePayrollDetailsEntity() {}

    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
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
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
