package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.OffsetDateTime;
import java.time.LocalDate;
@JdbcTable("payroll_runs")
public class PayrollRunEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("period_year")
    private Integer periodYear;
    @JdbcColumn("period_month")
    private Integer periodMonth;
    @JdbcColumn("currency")
    private String currency;
    @JdbcColumn("status")
    private String status;
    @JdbcColumn("created_by")
    private String createdBy;
    @JdbcColumn("approved_by")
    private String approvedBy;
    @JdbcColumn("created_at")
    private OffsetDateTime createdAt;
    @JdbcColumn("approved_at")
    private OffsetDateTime approvedAt;
    @JdbcColumn("paid_at")
    private OffsetDateTime paidAt;
    @JdbcColumn("needs_recalculation")
    private Boolean needsRecalculation;
    @JdbcColumn("revision")
    private Integer revision;
    @JdbcColumn("revision_of_run_id")
    private String revisionOfRunId;
    @JdbcColumn("revision_reason")
    private String revisionReason;
    @JdbcColumn("revision_date")
    private LocalDate revisionDate;
    @JdbcColumn("superseded_by_run_id")
    private String supersededByRunId;
    @JdbcColumn("superseded_at")
    private OffsetDateTime supersededAt;
    @JdbcColumn("updated_at")
    private OffsetDateTime updatedAt;
    @JdbcVersion
    @JdbcColumn("version")
    private Long version;

    public PayrollRunEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public Integer getPeriodYear() { return periodYear; }
    public void setPeriodYear(Integer periodYear) { this.periodYear = periodYear; }
    public Integer getPeriodMonth() { return periodMonth; }
    public void setPeriodMonth(Integer periodMonth) { this.periodMonth = periodMonth; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(OffsetDateTime approvedAt) { this.approvedAt = approvedAt; }
    public OffsetDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(OffsetDateTime paidAt) { this.paidAt = paidAt; }
    public Boolean getNeedsRecalculation() { return needsRecalculation; }
    public void setNeedsRecalculation(Boolean needsRecalculation) { this.needsRecalculation = needsRecalculation; }
    public Integer getRevision() { return revision; }
    public void setRevision(Integer revision) { this.revision = revision; }
    public String getRevisionOfRunId() { return revisionOfRunId; }
    public void setRevisionOfRunId(String revisionOfRunId) { this.revisionOfRunId = revisionOfRunId; }
    public String getRevisionReason() { return revisionReason; }
    public void setRevisionReason(String revisionReason) { this.revisionReason = revisionReason; }
    public LocalDate getRevisionDate() { return revisionDate; }
    public void setRevisionDate(LocalDate revisionDate) { this.revisionDate = revisionDate; }
    public String getSupersededByRunId() { return supersededByRunId; }
    public void setSupersededByRunId(String supersededByRunId) { this.supersededByRunId = supersededByRunId; }
    public OffsetDateTime getSupersededAt() { return supersededAt; }
    public void setSupersededAt(OffsetDateTime supersededAt) { this.supersededAt = supersededAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
