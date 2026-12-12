package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "leave_encashment_settings")
public class LeaveEncashmentSettingEntity {
    @Id @Column(name = "id", nullable = false)
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "leave_type_id", nullable = false)
    private String leaveTypeId;
    @Column(name = "encashable", nullable = false)
    private Boolean encashable;
    @Column(name = "updated_at", nullable = false)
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
