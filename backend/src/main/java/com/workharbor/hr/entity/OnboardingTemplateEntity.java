package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.OffsetDateTime;
@JdbcTable("onboarding_templates")
public class OnboardingTemplateEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("name")
    private String name;
    @JdbcColumn("target_role")
    private String targetRole;
    @JdbcColumn("department_id")
    private String departmentId;
    @JdbcColumn("created_at")
    private OffsetDateTime createdAt;

    public OnboardingTemplateEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTargetRole() { return targetRole; }
    public void setTargetRole(String targetRole) { this.targetRole = targetRole; }
    public String getDepartmentId() { return departmentId; }
    public void setDepartmentId(String departmentId) { this.departmentId = departmentId; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
