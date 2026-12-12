package com.paylume.hr.entity;
import com.paylume.hr.persistence.JdbcColumn;
import com.paylume.hr.persistence.JdbcId;
import com.paylume.hr.persistence.JdbcTable;
import com.paylume.hr.persistence.JdbcVersion;
@JdbcTable("company_work_schedules")
public class CompanyWorkScheduleEntity {
    @JdbcId
    @JdbcColumn("company_id")
    private String companyId;

    @JdbcColumn("weekly_off_days")
    private String weeklyOffDays;

    public CompanyWorkScheduleEntity() {}

    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getWeeklyOffDays() { return weeklyOffDays; }
    public void setWeeklyOffDays(String weeklyOffDays) { this.weeklyOffDays = weeklyOffDays; }
}
