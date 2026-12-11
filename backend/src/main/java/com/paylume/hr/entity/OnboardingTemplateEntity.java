package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "onboarding_templates")
public class OnboardingTemplateEntity {
    @Column(name = "id", nullable = true)
    @Id
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "name", nullable = false)
    private String name;
    @Column(name = "target_role", nullable = false)
    private String targetRole;
    @Column(name = "department_id", nullable = true)
    private String departmentId;
    @Column(name = "created_at", nullable = false)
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
