package com.workharbor.hr.entity;
import com.workharbor.hr.persistence.JdbcColumn;
import com.workharbor.hr.persistence.JdbcId;
import com.workharbor.hr.persistence.JdbcTable;
import com.workharbor.hr.persistence.JdbcVersion;

import java.time.OffsetDateTime;
@JdbcTable("password_reset_tokens")
public class PasswordResetTokenEntity {
    @JdbcColumn("id")
    @JdbcId
    private String id;
    @JdbcColumn("account_id")
    private String accountId;
    @JdbcColumn("token_hash")
    private String tokenHash;
    @JdbcColumn("created_at")
    private OffsetDateTime createdAt;
    @JdbcColumn("expires_at")
    private OffsetDateTime expiresAt;
    @JdbcColumn("used_at")
    private OffsetDateTime usedAt;

    public PasswordResetTokenEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(OffsetDateTime expiresAt) { this.expiresAt = expiresAt; }
    public OffsetDateTime getUsedAt() { return usedAt; }
    public void setUsedAt(OffsetDateTime usedAt) { this.usedAt = usedAt; }
}
