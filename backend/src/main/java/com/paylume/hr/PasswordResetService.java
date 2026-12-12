package com.paylume.hr;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;
import com.paylume.hr.entity.AccountEntity;
import com.paylume.hr.entity.AccountInvitationEntity;
import com.paylume.hr.entity.PasswordResetTokenEntity;
import com.paylume.hr.repository.AccountInvitationRepository;
import com.paylume.hr.repository.AccountRepository;
import com.paylume.hr.repository.PasswordResetTokenRepository;

@Service
class PasswordResetService {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String GENERIC_RESPONSE = "If an active company account matches that email, a password reset link will be sent.";

    record ResetAccount(String id, String email, String name, String role, String companyId) {}
    record ResetToken(String id, String accountId, OffsetDateTime expiresAt, OffsetDateTime usedAt) {}

    private final AccountRepository accounts;
    private final AccountInvitationRepository invitations;
    private final PasswordResetTokenRepository resetTokens;
    private final JavaMailSender mail;
    private final PasswordEncoder passwords;
    private final SessionRegistry sessions;
    private final String sender;
    private final String publicUrl;
    private final boolean accountRateLimitEnabled;
    private final int accountRateLimitMaxRequests;
    private final long accountRateLimitWindowMinutes;

    PasswordResetService(AccountRepository accounts, AccountInvitationRepository invitations,
                         PasswordResetTokenRepository resetTokens, JavaMailSender mail, PasswordEncoder passwords,
                         SessionRegistry sessions,
                         @Value("${app.mail.from}") String sender,
                         @Value("${app.public-url}") String publicUrl,
                         @Value("${app.security.password-reset.account-rate-limit.enabled:true}") boolean accountRateLimitEnabled,
                         @Value("${app.security.password-reset.account-rate-limit.max-requests:3}") int accountRateLimitMaxRequests,
                         @Value("${app.security.password-reset.account-rate-limit.window-minutes:15}") long accountRateLimitWindowMinutes) {
        this.accounts = accounts;
        this.invitations = invitations;
        this.resetTokens = resetTokens;
        this.mail = mail;
        this.passwords = passwords;
        this.sessions = sessions;
        this.sender = sender;
        this.publicUrl = publicUrl.replaceAll("/+$", "");
        this.accountRateLimitEnabled = accountRateLimitEnabled;
        this.accountRateLimitMaxRequests = Math.max(1, accountRateLimitMaxRequests);
        this.accountRateLimitWindowMinutes = Math.max(1, accountRateLimitWindowMinutes);
    }

    @Transactional
    boolean sendAccountSetupLink(String accountId, String invitedById) {
        AccountEntity account = accounts.findById(accountId).filter(this::isActiveCompanyAccount).orElse(null);
        if (account == null) return false;
        OffsetDateTime now = OffsetDateTime.now();
        byte[] tokenBytes = new byte[32];
        RANDOM.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        String tokenHash = hashToken(token);
        invalidateActiveTokens(account.getId(), now);
        resetTokens.save(newResetToken(account.getId(), tokenHash, now));
        AccountInvitationEntity invitation = invitations.findByCompanyIdAndAccountId(account.getCompanyId(), account.getId())
                .orElseGet(AccountInvitationEntity::new);
        if (invitation.getId() == null) {
            invitation.setId(UUID.randomUUID().toString());
            invitation.setCompanyId(account.getCompanyId());
            invitation.setAccountId(account.getId());
        }
        invitation.setInvitedBy(invitedById);
        invitation.setInvitedEmail(account.getEmail());
        invitation.setRole(account.getRole());
        invitation.setStatus("DELIVERY_FAILED");
        invitation.setSentAt(null);
        invitation.setAcceptedAt(null);
        invitations.save(invitation);
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(sender);
            message.setTo(account.getEmail());
            message.setSubject("Set up your PayLume account");
            message.setText("Hello " + account.getName() + ",\n\nYour company added you to PayLume. Use this secure link to set your password:\n\n"
                    + publicUrl + "/?reset=" + token + "\n\nThe link expires in 30 minutes and can only be used once.\n");
            mail.send(message);
            invitation.setStatus("PENDING");
            invitation.setSentAt(now);
            invitations.save(invitation);
            return true;
        } catch (RuntimeException error) {
            markTokenUsed(tokenHash, now);
            invitation.setStatus("DELIVERY_FAILED");
            invitation.setSentAt(null);
            invitations.save(invitation);
            log.warn("Could not deliver an account setup email. Check SMTP configuration.");
            return false;
        }
    }

    @Transactional
    String requestReset(String email) {
        String normalizedEmail = email.strip().toLowerCase(java.util.Locale.ROOT);
        AccountEntity account = accounts.findByEmailIgnoreCase(normalizedEmail)
                .filter(value -> isActiveCompanyAccount(value) && java.util.Set.of("COMPANY_ADMIN", "MANAGER", "EMPLOYEE").contains(value.getRole()))
                .orElse(null);
        if (account == null) return GENERIC_RESPONSE;

        OffsetDateTime now = OffsetDateTime.now();
        resetTokens.deleteAllByAccountIdAndCreatedAtBefore(account.getId(), now.minusDays(30));
        if (accountRateLimitEnabled) {
            long recentRequests = resetTokens.countByAccountIdAndCreatedAtGreaterThanEqual(
                    account.getId(), now.minusMinutes(accountRateLimitWindowMinutes));
            if (recentRequests >= accountRateLimitMaxRequests) return GENERIC_RESPONSE;
        }

        byte[] tokenBytes = new byte[32];
        RANDOM.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        String tokenHash = hashToken(token);
        invalidateActiveTokens(account.getId(), now);
        resetTokens.save(newResetToken(account.getId(), tokenHash, now));

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(sender);
            message.setTo(account.getEmail());
            message.setSubject("Reset your PayLume password");
            message.setText("Hello " + account.getName() + ",\n\nUse this secure link to choose a new PayLume password:\n\n"
                    + publicUrl + "/?reset=" + token + "\n\nThis link expires in 30 minutes and can only be used once. "
                    + "If you did not request a reset, you can ignore this email.\n");
            mail.send(message);
        } catch (RuntimeException error) {
            markTokenUsed(tokenHash, now);
            log.warn("Could not deliver a password reset email. Check SMTP configuration.");
        }
        return GENERIC_RESPONSE;
    }

    @Transactional
    void resetPassword(String token, String replacement, String currentSessionId) {
        String tokenHash = hashToken(token);
        PasswordResetTokenEntity stored = resetTokens.findForUpdateByTokenHash(tokenHash)
                .orElseThrow(this::invalidToken);
        OffsetDateTime now = OffsetDateTime.now();
        if (stored.getUsedAt() != null || !stored.getExpiresAt().isAfter(now)) throw invalidToken();

        String passwordHash = passwords.encode(validatePassword(replacement));
        AccountEntity account = accounts.findById(stored.getAccountId()).filter(this::isActiveCompanyAccount).orElseThrow(this::invalidToken);
        account.setPasswordHash(passwordHash);
        accounts.save(account);
        stored.setUsedAt(now);
        resetTokens.save(stored);
        List<PasswordResetTokenEntity> otherTokens = resetTokens.findAllByAccountIdAndIdNotAndUsedAtIsNull(stored.getAccountId(), stored.getId());
        for (PasswordResetTokenEntity other : otherTokens) {
            other.setUsedAt(now);
        }
        resetTokens.saveAll(otherTokens);
        List<AccountInvitationEntity> accountInvitations = invitations.findAllByAccountId(stored.getAccountId());
        for (AccountInvitationEntity invitation : accountInvitations) {
            invitation.setStatus("ACCEPTED");
            invitation.setAcceptedAt(now);
        }
        invitations.saveAll(accountInvitations);
        expireOtherSessionsAfterCommit(account.getEmail(), currentSessionId);
    }

    private void expireOtherSessionsAfterCommit(String email, String currentSessionId) {
        Runnable expire = () -> sessions.getAllPrincipals().stream()
                .filter(principal -> principal instanceof UserDetails details
                        && details.getUsername().equalsIgnoreCase(email))
                .flatMap(principal -> sessions.getAllSessions(principal, false).stream())
                .filter(session -> !session.isExpired())
                .filter(session -> currentSessionId == null || !currentSessionId.equals(session.getSessionId()))
                .forEach(SessionInformation::expireNow);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { expire.run(); }
            });
        } else {
            expire.run();
        }
    }

    private String validatePassword(String password) {
        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;
        if (password.isBlank() || password.length() < 12 || byteLength > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Use at least 12 characters and no more than 72 UTF-8 bytes.");
        }
        return password;
    }

    private boolean isActiveCompanyAccount(AccountEntity account) {
        return account.getCompanyId() != null && !"OFFBOARDED".equals(account.getEmploymentStatus());
    }

    private PasswordResetTokenEntity newResetToken(String accountId, String tokenHash, OffsetDateTime now) {
        PasswordResetTokenEntity token = new PasswordResetTokenEntity();
        token.setId(UUID.randomUUID().toString());
        token.setAccountId(accountId);
        token.setTokenHash(tokenHash);
        token.setCreatedAt(now);
        token.setExpiresAt(now.plusMinutes(30));
        return token;
    }

    private void invalidateActiveTokens(String accountId, OffsetDateTime now) {
        List<PasswordResetTokenEntity> active = resetTokens.findAllByAccountIdAndUsedAtIsNull(accountId);
        active.forEach(token -> token.setUsedAt(now));
        resetTokens.saveAll(active);
    }

    private void markTokenUsed(String hash, OffsetDateTime now) {
        resetTokens.findByTokenHash(hash).ifPresent(token -> { token.setUsedAt(now); resetTokens.save(token); });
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
