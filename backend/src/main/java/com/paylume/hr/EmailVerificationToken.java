package com.paylume.hr;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "email_verification_tokens")
class EmailVerificationToken {
    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "account_id", nullable = false, length = 36)
    private String accountId;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "used_at")
    private OffsetDateTime usedAt;

    protected EmailVerificationToken() {}

    EmailVerificationToken(String id, String accountId, String tokenHash, OffsetDateTime createdAt, OffsetDateTime expiresAt) {
        this.id = id;
        this.accountId = accountId;
        this.tokenHash = tokenHash;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    String getId() { return id; }
    String getAccountId() { return accountId; }
    OffsetDateTime getExpiresAt() { return expiresAt; }
    OffsetDateTime getUsedAt() { return usedAt; }
    void setUsedAt(OffsetDateTime usedAt) { this.usedAt = usedAt; }
}
