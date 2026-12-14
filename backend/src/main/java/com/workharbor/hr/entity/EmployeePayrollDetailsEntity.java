package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcEncrypted;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.OffsetDateTime;
@JdbcTable("employee_payroll_details")
public class EmployeePayrollDetailsEntity {
    @JdbcId
    @JdbcColumn("employee_id")
    private String employeeId;
    @JdbcColumn("company_id")
    private String companyId;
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
    @JdbcColumn("pf_on_actual_wages") private Boolean pfOnActualWages;
    @JdbcColumn("esi_excluded") private Boolean esiExcluded;
    @JdbcColumn("esi_exclusion_reason") private String esiExclusionReason;
    @JdbcColumn("esi_disabled_person") private Boolean esiDisabledPerson;
    @JdbcColumn("updated_at")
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
    public Boolean getPfOnActualWages() { return pfOnActualWages; }
    public void setPfOnActualWages(Boolean pfOnActualWages) { this.pfOnActualWages = pfOnActualWages; }
    public Boolean getEsiExcluded() { return esiExcluded; }
    public void setEsiExcluded(Boolean esiExcluded) { this.esiExcluded = esiExcluded; }
    public String getEsiExclusionReason() { return esiExclusionReason; }
    public void setEsiExclusionReason(String esiExclusionReason) { this.esiExclusionReason = esiExclusionReason; }
    public Boolean getEsiDisabledPerson() { return esiDisabledPerson; }
    public void setEsiDisabledPerson(Boolean esiDisabledPerson) { this.esiDisabledPerson = esiDisabledPerson; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
