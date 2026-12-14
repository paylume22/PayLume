package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.OffsetDateTime;
@JdbcTable("leave_encashment_settings")
public class LeaveEncashmentSettingEntity {
    @JdbcId @JdbcColumn("id")
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("leave_type_id")
    private String leaveTypeId;
    @JdbcColumn("encashable")
    private Boolean encashable;
    @JdbcColumn("updated_at")
    private OffsetDateTime updatedAt;

    public LeaveEncashmentSettingEntity() {}
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getLeaveTypeId() { return leaveTypeId; }
    public void setLeaveTypeId(String leaveTypeId) { this.leaveTypeId = leaveTypeId; }
    public Boolean getEncashable() { return encashable; }
    public void setEncashable(Boolean encashable) { this.encashable = encashable; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
