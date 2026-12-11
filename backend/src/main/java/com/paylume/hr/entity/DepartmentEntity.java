package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "org_departments")
public class DepartmentEntity {
    @Column(name = "id", nullable = true)
    @Id
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "name", nullable = false)
    private String name;
    @Column(name = "manager_id", nullable = true)
    private String managerId;

    public DepartmentEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getManagerId() { return managerId; }
    public void setManagerId(String managerId) { this.managerId = managerId; }
}
