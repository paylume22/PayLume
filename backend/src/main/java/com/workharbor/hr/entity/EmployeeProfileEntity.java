package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.LocalDate;
@JdbcTable("employee_profiles")
public class EmployeeProfileEntity {
    @JdbcColumn("employee_id")
    @JdbcId
    private String employeeId;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("personal_email")
    private String personalEmail;
    @JdbcColumn("phone")
    private String phone;
    @JdbcColumn("address")
    private String address;
    @JdbcColumn("emergency_contact_name")
    private String emergencyContactName;
    @JdbcColumn("emergency_contact_phone")
    private String emergencyContactPhone;
    @JdbcColumn("employment_type")
    private String employmentType;
    @JdbcColumn("department_id")
    private String departmentId;
    @JdbcColumn("team_id")
    private String teamId;
    @JdbcColumn("location_id")
    private String locationId;
    @JdbcColumn("probation_end_date")
    private LocalDate probationEndDate;
    @JdbcColumn("salary_amount")
    private BigDecimal salaryAmount;
    @JdbcColumn("salary_currency")
    private String salaryCurrency;
    @JdbcColumn("pay_frequency")
    private String payFrequency;

    public EmployeeProfileEntity() {}

    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getPersonalEmail() { return personalEmail; }
    public void setPersonalEmail(String personalEmail) { this.personalEmail = personalEmail; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getEmergencyContactName() { return emergencyContactName; }
    public void setEmergencyContactName(String emergencyContactName) { this.emergencyContactName = emergencyContactName; }
    public String getEmergencyContactPhone() { return emergencyContactPhone; }
    public void setEmergencyContactPhone(String emergencyContactPhone) { this.emergencyContactPhone = emergencyContactPhone; }
    public String getEmploymentType() { return employmentType; }
    public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }
    public String getDepartmentId() { return departmentId; }
    public void setDepartmentId(String departmentId) { this.departmentId = departmentId; }
    public String getTeamId() { return teamId; }
    public void setTeamId(String teamId) { this.teamId = teamId; }
    public String getLocationId() { return locationId; }
    public void setLocationId(String locationId) { this.locationId = locationId; }
    public LocalDate getProbationEndDate() { return probationEndDate; }
    public void setProbationEndDate(LocalDate probationEndDate) { this.probationEndDate = probationEndDate; }
    public BigDecimal getSalaryAmount() { return salaryAmount; }
    public void setSalaryAmount(BigDecimal salaryAmount) { this.salaryAmount = salaryAmount; }
    public String getSalaryCurrency() { return salaryCurrency; }
    public void setSalaryCurrency(String salaryCurrency) { this.salaryCurrency = salaryCurrency; }
    public String getPayFrequency() { return payFrequency; }
    public void setPayFrequency(String payFrequency) { this.payFrequency = payFrequency; }
}
