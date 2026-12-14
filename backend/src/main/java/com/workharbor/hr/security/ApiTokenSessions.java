package com.workharbor.hr.security;

import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ApiTokenSessions {
    record Session(String id, String accountId, String refreshHash, String credentialHash,
                   String accountRole, OffsetDateTime expiresAt) {}

    private final JdbcClient jdbc;

    ApiTokenSessions(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Session> active(String id) {
        return jdbc.sql("""
                SELECT id, account_id, refresh_hash, credential_hash, account_role, expires_at
                FROM api_token_sessions WHERE id = :id AND expires_at > CURRENT_TIMESTAMP
                """).param("id", id).query(Session.class).optional();
    }

    void create(Session session) {
        jdbc.sql("""
                INSERT INTO api_token_sessions (id, account_id, refresh_hash, credential_hash, account_role, expires_at)
                VALUES (:id, :account, :refresh, :credential, :role, :expiry)
                """).param("id", session.id()).param("account", session.accountId()).param("refresh", session.refreshHash())
                .param("credential", session.credentialHash()).param("role", session.accountRole())
                .param("expiry", session.expiresAt()).update();
    }

    boolean rotate(String id, String presentedHash, String replacementHash) {
        // Compare and update in one statement so only one concurrent refresh can succeed.
        return jdbc.sql("""
                UPDATE api_token_sessions SET refresh_hash = :replacement
                WHERE id = :id AND refresh_hash = :presented AND expires_at > CURRENT_TIMESTAMP
                """).param("id", id).param("presented", presentedHash).param("replacement", replacementHash).update() == 1;
    }

    void revoke(String id, String hash) {
        jdbc.sql("DELETE FROM api_token_sessions WHERE id = :id AND refresh_hash = :hash")
                .param("id", id).param("hash", hash).update();
    }

    void removeExpired(String accountId) {
        jdbc.sql("DELETE FROM api_token_sessions WHERE account_id = :id AND expires_at <= CURRENT_TIMESTAMP")
                .param("id", accountId).update();
    }

    public void revokeAccount(String accountId) {
        jdbc.sql("DELETE FROM api_token_sessions WHERE account_id = :id").param("id", accountId).update();
    }
}
