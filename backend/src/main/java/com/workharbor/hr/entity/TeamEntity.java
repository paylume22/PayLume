package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;
@JdbcTable("org_teams")
public class TeamEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("department_id")
    private String departmentId;
    @JdbcColumn("name")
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
