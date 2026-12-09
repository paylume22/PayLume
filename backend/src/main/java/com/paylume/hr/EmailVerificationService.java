package com.paylume.hr;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
class EmailVerificationService {
    private static final Logger log = LoggerFactory.getLogger(EmailVerificationService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    record Account(String id, String email, String name, boolean verified) {}
    record Token(String id, String accountId, OffsetDateTime expiresAt, OffsetDateTime usedAt) {}

    private final JdbcClient jdbc;
    private final JavaMailSender mail;
    private final String sender;
    private final String publicUrl;

    EmailVerificationService(JdbcClient jdbc, JavaMailSender mail,
            @Value("${app.mail.from}") String sender, @Value("${app.public-url}") String publicUrl) {
        this.jdbc = jdbc;
        this.mail = mail;
        this.sender = sender;
        this.publicUrl = publicUrl.replaceAll("/+$", "");
    }

    @Transactional
    boolean send(String accountId) {
        Account account = jdbc.sql("SELECT id, email, name, email_verified AS verified FROM accounts WHERE id = :id AND company_id IS NOT NULL")
                .param("id", accountId).query(Account.class).optional().orElse(null);
        if (account == null || account.verified()) return false;
        OffsetDateTime now = OffsetDateTime.now();
        long recent = jdbc.sql("SELECT COUNT(*) FROM email_verification_tokens WHERE account_id = :id AND created_at >= :cutoff")
                .param("id", accountId).param("cutoff", now.minusHours(1)).query(Long.class).single();
        if (recent >= 5) return false;
        String token = randomToken();
        String hash = hash(token);
        jdbc.sql("UPDATE email_verification_tokens SET used_at = :now WHERE account_id = :account AND used_at IS NULL")
                .param("now", now).param("account", accountId).update();
        jdbc.sql("INSERT INTO email_verification_tokens (id, account_id, token_hash, created_at, expires_at) VALUES (:id,:account,:hash,:now,:expires)")
                .param("id", UUID.randomUUID().toString()).param("account", accountId).param("hash", hash)
                .param("now", now).param("expires", now.plusHours(24)).update();
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(sender);
            message.setTo(account.email());
            message.setSubject("Verify your PayLume email");
            message.setText("Hello " + account.name() + ",\n\nVerify your email to activate your PayLume Company Owner account:\n\n"
                    + publicUrl + "/?verify=" + token + "\n\nThis link expires in 24 hours and can only be used once.\n");
            mail.send(message);
            return true;
        } catch (RuntimeException failure) {
            jdbc.sql("UPDATE email_verification_tokens SET used_at = :now WHERE token_hash = :hash")
                    .param("now", now).param("hash", hash).update();
            log.warn("Could not deliver a verification email. Check SMTP configuration.");
            return false;
        }
    }

    @Transactional
    void verify(String token) {
        Token stored = jdbc.sql("SELECT id, account_id, expires_at, used_at FROM email_verification_tokens WHERE token_hash = :hash FOR UPDATE")
                .param("hash", hash(token)).query(Token.class).optional().orElseThrow(this::invalidToken);
        OffsetDateTime now = OffsetDateTime.now();
        if (stored.usedAt() != null || !stored.expiresAt().isAfter(now)) throw invalidToken();
        int changed = jdbc.sql("UPDATE accounts SET email_verified = TRUE WHERE id = :id AND company_id IS NOT NULL")
                .param("id", stored.accountId()).update();
        if (changed != 1) throw invalidToken();
        jdbc.sql("UPDATE email_verification_tokens SET used_at = :now WHERE id = :id").param("now", now).param("id", stored.id()).update();
    }

    @Transactional
    String resend(String email) {
        String normalized = email.strip().toLowerCase(Locale.ROOT);
        Account account = jdbc.sql("SELECT id, email, name, email_verified AS verified FROM accounts WHERE email = :email AND company_id IS NOT NULL AND role = 'COMPANY_ADMIN'")
                .param("email", normalized).query(Account.class).optional().orElse(null);
        if (account != null && !account.verified()) send(account.id());
        return "If the account needs verification, a new link will be sent when delivery is available.";
    }

    private String randomToken() {
        byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    private String hash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException failure) { throw new IllegalStateException(failure); }
    }
    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "This verification link is invalid or expired.");
    }
}
