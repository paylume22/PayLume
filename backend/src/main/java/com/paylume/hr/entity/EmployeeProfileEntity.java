package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "employee_profiles")
public class EmployeeProfileEntity {
    @Column(name = "employee_id", nullable = true)
    @Id
    private String employeeId;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "personal_email", nullable = true)
    private String personalEmail;
    @Column(name = "phone", nullable = true)
    private String phone;
    @Column(name = "address", nullable = true)
    private String address;
    @Column(name = "emergency_contact_name", nullable = true)
    private String emergencyContactName;
    @Column(name = "emergency_contact_phone", nullable = true)
    private String emergencyContactPhone;
    @Column(name = "employment_type", nullable = false)
    private String employmentType;
    @Column(name = "department_id", nullable = true)
    private String departmentId;
    @Column(name = "team_id", nullable = true)
    private String teamId;
    @Column(name = "location_id", nullable = true)
    private String locationId;
    @Column(name = "probation_end_date", nullable = true)
    private LocalDate probationEndDate;
    @Column(name = "salary_amount", nullable = true)
    private BigDecimal salaryAmount;
    @Column(name = "salary_currency", nullable = true)
    private String salaryCurrency;
    @Column(name = "pay_frequency", nullable = true)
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
