package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "org_teams")
public class TeamEntity {
    @Column(name = "id", nullable = true)
    @Id
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "department_id", nullable = true)
    private String departmentId;
    @Column(name = "name", nullable = false)
    private String name;

    public TeamEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getDepartmentId() { return departmentId; }
    public void setDepartmentId(String departmentId) { this.departmentId = departmentId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
