package com.paylume.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import jakarta.persistence.Version;
import org.hibernate.annotations.DynamicInsert;

@Entity
@DynamicInsert
@Table(name = "payroll_runs")
public class PayrollRunEntity {
    @Column(name = "id", nullable = true)
    @Id
    private String id;
    @Column(name = "company_id", nullable = false)
    private String companyId;
    @Column(name = "period_year", nullable = false)
    private Integer periodYear;
    @Column(name = "period_month", nullable = false)
    private Integer periodMonth;
    @Column(name = "currency", nullable = false)
    private String currency;
    @Column(name = "status", nullable = false)
    private String status;
    @Column(name = "created_by", nullable = false)
    private String createdBy;
    @Column(name = "approved_by", nullable = true)
    private String approvedBy;
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
    @Column(name = "approved_at", nullable = true)
    private OffsetDateTime approvedAt;
    @Column(name = "paid_at", nullable = true)
    private OffsetDateTime paidAt;
    @Column(name = "needs_recalculation", nullable = false)
    private Boolean needsRecalculation;
    @Column(name = "revision", nullable = false)
    private Integer revision;
    @Column(name = "revision_of_run_id")
    private String revisionOfRunId;
    @Column(name = "revision_reason")
    private String revisionReason;
    @Column(name = "revision_date")
    private LocalDate revisionDate;
    @Column(name = "superseded_by_run_id")
    private String supersededByRunId;
    @Column(name = "superseded_at")
    private OffsetDateTime supersededAt;
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
    @Version
    @Column(name = "version", nullable = false)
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
