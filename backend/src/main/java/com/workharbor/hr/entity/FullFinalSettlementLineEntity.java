package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
@JdbcTable("full_final_settlement_lines")
public class FullFinalSettlementLineEntity {
    @JdbcId @JdbcColumn("id")
    private String id;
    @JdbcColumn("company_id")
    private String companyId;
    @JdbcColumn("settlement_id")
    private String settlementId;
    @JdbcColumn("source_advance_id")
    private String sourceAdvanceId;
    @JdbcColumn("line_type")
    private String lineType;
    @JdbcColumn("name")
    private String name;
    @JdbcColumn("amount")
    private BigDecimal amount;
    @JdbcColumn("reason")
    private String reason;
    @JdbcColumn("created_by")
    private String createdBy;
    @JdbcColumn("created_at")
    private OffsetDateTime createdAt;

    public FullFinalSettlementLineEntity() {}
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }
    public String getSettlementId() { return settlementId; }
    public void setSettlementId(String settlementId) { this.settlementId = settlementId; }
    public String getSourceAdvanceId() { return sourceAdvanceId; }
    public void setSourceAdvanceId(String sourceAdvanceId) { this.sourceAdvanceId = sourceAdvanceId; }
    public String getLineType() { return lineType; }
    public void setLineType(String lineType) { this.lineType = lineType; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
