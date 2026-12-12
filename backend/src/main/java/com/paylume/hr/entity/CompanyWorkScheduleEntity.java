package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "company_work_schedules")
public class CompanyWorkScheduleEntity {
    @Id
    @Column(name = "company_id", nullable = false)
    private String companyId;

    @Column(name = "weekly_off_days", nullable = false)
    private String weeklyOffDays;

    public CompanyWorkScheduleEntity() {}

    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getWeeklyOffDays() { return weeklyOffDays; }
    public void setWeeklyOffDays(String weeklyOffDays) { this.weeklyOffDays = weeklyOffDays; }
}
