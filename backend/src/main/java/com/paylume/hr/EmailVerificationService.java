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

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.paylume.hr.entity.AccountEntity;
import com.paylume.hr.entity.EmailVerificationToken;
import com.paylume.hr.repository.EmailVerificationTokenRepository;
import com.paylume.hr.repository.AccountRepository;

@Service
class EmailVerificationService {
    private static final Logger log = LoggerFactory.getLogger(EmailVerificationService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    record Account(String id, String email, String name, boolean verified) {}
    private final AccountRepository accounts;
    private final EmailVerificationTokenRepository tokens;
    private final JavaMailSender mail;
    private final String sender;
    private final String publicUrl;

    EmailVerificationService(AccountRepository accounts, EmailVerificationTokenRepository tokens, JavaMailSender mail,
            @Value("${app.mail.from}") String sender, @Value("${app.public-url}") String publicUrl) {
        this.accounts = accounts;
        this.tokens = tokens;
        this.mail = mail;
        this.sender = sender;
        this.publicUrl = publicUrl.replaceAll("/+$", "");
    }

    @Transactional
    boolean send(String accountId) {
        Account account = accounts.findById(accountId).filter(value -> value.getCompanyId() != null)
                .map(this::accountDto).orElse(null);
        if (account == null || account.verified()) return false;
        OffsetDateTime now = OffsetDateTime.now();
        long recent = tokens.countByAccountIdAndCreatedAtGreaterThanEqual(accountId, now.minusHours(1));
        if (recent >= 5) return false;
        String token = randomToken();
        String hash = hash(token);
        tokens.invalidateActiveTokens(accountId, now);
        tokens.save(new EmailVerificationToken(UUID.randomUUID().toString(), accountId, hash, now, now.plusHours(24)));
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
            tokens.markUsedByTokenHash(hash, now);
            log.warn("Could not deliver a verification email. Check SMTP configuration.");
            return false;
        }
    }

    @Transactional
    void verify(String token) {
        EmailVerificationToken stored = tokens.findForUpdateByTokenHash(hash(token)).orElseThrow(this::invalidToken);
        OffsetDateTime now = OffsetDateTime.now();
        if (stored.getUsedAt() != null || !stored.getExpiresAt().isAfter(now)) throw invalidToken();
        AccountEntity account = accounts.findById(stored.getAccountId()).filter(value -> value.getCompanyId() != null)
                .orElseThrow(this::invalidToken);
        account.setEmailVerified(true);
        accounts.save(account);
        stored.setUsedAt(now);
        tokens.save(stored);
    }

    @Transactional
    String resend(String email) {
        String normalized = email.strip().toLowerCase(Locale.ROOT);
        Account account = accounts.findByEmailIgnoreCase(normalized)
                .filter(value -> value.getCompanyId() != null && "COMPANY_ADMIN".equals(value.getRole()))
                .map(this::accountDto).orElse(null);
        if (account != null && !account.verified()) send(account.id());
        return "If the account needs verification, a new link will be sent when delivery is available.";
    }

    private String randomToken() {
        byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private Account accountDto(AccountEntity account) {
        return new Account(account.getId(), account.getEmail(), account.getName(), Boolean.TRUE.equals(account.getEmailVerified()));
    }
    private String hash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException failure) { throw new IllegalStateException(failure); }
    }
    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "This verification link is invalid or expired.");
    }
}
