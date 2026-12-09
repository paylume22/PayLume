package com.paylume.hr;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class PasswordResetService {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String GENERIC_RESPONSE = "If an active company account matches that email, a password reset link will be sent.";

    record ResetAccount(String id, String email, String name, String role, String companyId) {}
    record ResetToken(String id, String accountId, OffsetDateTime expiresAt, OffsetDateTime usedAt) {}

    private final JdbcClient jdbc;
    private final JavaMailSender mail;
    private final PasswordEncoder passwords;
    private final String sender;
    private final String publicUrl;

    PasswordResetService(JdbcClient jdbc, JavaMailSender mail, PasswordEncoder passwords,
                         @Value("${app.mail.from}") String sender,
                         @Value("${app.public-url}") String publicUrl) {
        this.jdbc = jdbc;
        this.mail = mail;
        this.passwords = passwords;
        this.sender = sender;
        this.publicUrl = publicUrl.replaceAll("/+$", "");
    }

    @Transactional
    boolean sendAccountSetupLink(String accountId, String invitedById) {
        ResetAccount account = jdbc.sql("SELECT id, email, name, role, company_id FROM accounts WHERE id = :id AND company_id IS NOT NULL AND employment_status <> 'OFFBOARDED'")
                .param("id", accountId).query(ResetAccount.class).optional().orElse(null);
        if (account == null) return false;
        OffsetDateTime now = OffsetDateTime.now();
        byte[] tokenBytes = new byte[32];
        RANDOM.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        String tokenHash = hashToken(token);
        jdbc.sql("UPDATE password_reset_tokens SET used_at = :now WHERE account_id = :account AND used_at IS NULL")
                .param("now", now).param("account", account.id()).update();
        jdbc.sql("INSERT INTO password_reset_tokens (id, account_id, token_hash, created_at, expires_at) VALUES (:id, :account, :hash, :created, :expires)")
                .param("id", UUID.randomUUID().toString()).param("account", account.id()).param("hash", tokenHash)
                .param("created", now).param("expires", now.plusMinutes(30)).update();
        int invitationUpdated = jdbc.sql("""
                UPDATE account_invitations SET invited_by = :invitedBy, invited_email = :email, role = :role,
                    status = 'DELIVERY_FAILED', sent_at = NULL, accepted_at = NULL
                WHERE company_id = :company AND account_id = :account
                """).param("invitedBy", invitedById).param("email", account.email()).param("role", account.role())
                .param("company", account.companyId()).param("account", account.id()).update();
        if (invitationUpdated == 0) {
            jdbc.sql("""
                    INSERT INTO account_invitations (id, company_id, account_id, invited_by, invited_email, role, status)
                    VALUES (:id, :company, :account, :invitedBy, :email, :role, 'DELIVERY_FAILED')
                    """).param("id", UUID.randomUUID().toString()).param("company", account.companyId()).param("account", account.id())
                    .param("invitedBy", invitedById).param("email", account.email()).param("role", account.role()).update();
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(sender);
            message.setTo(account.email());
            message.setSubject("Set up your PayLume account");
            message.setText("Hello " + account.name() + ",\n\nYour company added you to PayLume. Use this secure link to set your password:\n\n"
                    + publicUrl + "/?reset=" + token + "\n\nThe link expires in 30 minutes and can only be used once.\n");
            mail.send(message);
            jdbc.sql("UPDATE account_invitations SET status = 'PENDING', sent_at = :now WHERE company_id = :company AND account_id = :account")
                    .param("now", now).param("company", account.companyId()).param("account", account.id()).update();
            return true;
        } catch (RuntimeException error) {
            jdbc.sql("UPDATE password_reset_tokens SET used_at = :now WHERE token_hash = :hash")
                    .param("now", now).param("hash", tokenHash).update();
            jdbc.sql("UPDATE account_invitations SET status = 'DELIVERY_FAILED', sent_at = NULL WHERE company_id = :company AND account_id = :account")
                    .param("company", account.companyId()).param("account", account.id()).update();
            log.warn("Could not deliver an account setup email. Check SMTP configuration.");
            return false;
        }
    }

    @Transactional
    String requestReset(String email) {
        String normalizedEmail = email.strip().toLowerCase(java.util.Locale.ROOT);
        ResetAccount account = jdbc.sql("""
                SELECT id, email, name, role, company_id FROM accounts
                WHERE email = :email AND company_id IS NOT NULL AND role IN ('COMPANY_ADMIN', 'MANAGER', 'EMPLOYEE')
                    AND employment_status <> 'OFFBOARDED'
                """).param("email", normalizedEmail).query(ResetAccount.class).optional().orElse(null);
        if (account == null) return GENERIC_RESPONSE;

        OffsetDateTime now = OffsetDateTime.now();
        jdbc.sql("DELETE FROM password_reset_tokens WHERE account_id = :account AND created_at < :cutoff")
                .param("account", account.id()).param("cutoff", now.minusDays(30)).update();
        long recentRequests = jdbc.sql("""
                SELECT COUNT(*) FROM password_reset_tokens
                WHERE account_id = :account AND created_at >= :cutoff
                """).param("account", account.id()).param("cutoff", now.minusMinutes(15))
                .query(Long.class).single();
        if (recentRequests >= 3) return GENERIC_RESPONSE;

        byte[] tokenBytes = new byte[32];
        RANDOM.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        String tokenHash = hashToken(token);
        jdbc.sql("UPDATE password_reset_tokens SET used_at = :now WHERE account_id = :account AND used_at IS NULL")
                .param("now", now).param("account", account.id()).update();
        jdbc.sql("""
                INSERT INTO password_reset_tokens (id, account_id, token_hash, created_at, expires_at)
                VALUES (:id, :account, :hash, :created, :expires)
                """).param("id", UUID.randomUUID().toString()).param("account", account.id()).param("hash", tokenHash)
                .param("created", now).param("expires", now.plusMinutes(30)).update();

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(sender);
            message.setTo(account.email());
            message.setSubject("Reset your PayLume password");
            message.setText("Hello " + account.name() + ",\n\nUse this secure link to choose a new PayLume password:\n\n"
                    + publicUrl + "/?reset=" + token + "\n\nThis link expires in 30 minutes and can only be used once. "
                    + "If you did not request a reset, you can ignore this email.\n");
            mail.send(message);
        } catch (RuntimeException error) {
            jdbc.sql("UPDATE password_reset_tokens SET used_at = :now WHERE token_hash = :hash")
                    .param("now", now).param("hash", tokenHash).update();
            log.warn("Could not deliver a password reset email. Check SMTP configuration.");
        }
        return GENERIC_RESPONSE;
    }

    @Transactional
    void resetPassword(String token, String replacement) {
        String tokenHash = hashToken(token);
        ResetToken stored = jdbc.sql("""
                SELECT id, account_id, expires_at, used_at FROM password_reset_tokens
                WHERE token_hash = :hash FOR UPDATE
                """).param("hash", tokenHash).query(ResetToken.class).optional()
                .orElseThrow(this::invalidToken);
        OffsetDateTime now = OffsetDateTime.now();
        if (stored.usedAt() != null || !stored.expiresAt().isAfter(now)) throw invalidToken();

        String passwordHash = passwords.encode(validatePassword(replacement));
        int changed = jdbc.sql("UPDATE accounts SET password_hash = :hash, email_verified = TRUE WHERE id = :id AND company_id IS NOT NULL AND employment_status <> 'OFFBOARDED'")
                .param("hash", passwordHash).param("id", stored.accountId()).update();
        if (changed != 1) throw invalidToken();
        jdbc.sql("UPDATE password_reset_tokens SET used_at = :now WHERE id = :id")
                .param("now", now).param("id", stored.id()).update();
        jdbc.sql("UPDATE password_reset_tokens SET used_at = :now WHERE account_id = :account AND id <> :id AND used_at IS NULL")
                .param("now", now).param("account", stored.accountId()).param("id", stored.id()).update();
        jdbc.sql("UPDATE account_invitations SET status = 'ACCEPTED', accepted_at = :now WHERE account_id = :account")
                .param("now", now).param("account", stored.accountId()).update();
    }

    private String validatePassword(String password) {
        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;
        if (password.isBlank() || password.length() < 12 || byteLength > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Use at least 12 characters and no more than 72 UTF-8 bytes.");
        }
        return password;
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 is unavailable.", error);
        }
    }

    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "This password reset link is invalid or expired.");
    }
}
