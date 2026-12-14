package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.OffsetDateTime;
@JdbcTable("attendance_months")
public class AttendanceMonthEntity {
    @JdbcId
    @JdbcColumn("id")
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("period_year")
    private Integer periodYear;
    @JdbcColumn("period_month")
    private Integer periodMonth;
    @JdbcColumn("status")
    private String status;
    @JdbcColumn("confirmed_by")
    private String confirmedBy;
    @JdbcColumn("confirmed_at")
    private OffsetDateTime confirmedAt;
    @JdbcColumn("locked_at")
    private OffsetDateTime lockedAt;
    @JdbcColumn("updated_at")
    private OffsetDateTime updatedAt;

    public AttendanceMonthEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public Integer getPeriodYear() { return periodYear; }
    public void setPeriodYear(Integer periodYear) { this.periodYear = periodYear; }
    public Integer getPeriodMonth() { return periodMonth; }
    public void setPeriodMonth(Integer periodMonth) { this.periodMonth = periodMonth; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getConfirmedBy() { return confirmedBy; }
    public void setConfirmedBy(String confirmedBy) { this.confirmedBy = confirmedBy; }
    public OffsetDateTime getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(OffsetDateTime confirmedAt) { this.confirmedAt = confirmedAt; }
    public OffsetDateTime getLockedAt() { return lockedAt; }
    public void setLockedAt(OffsetDateTime lockedAt) { this.lockedAt = lockedAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
