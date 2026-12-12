package com.paylume.hr;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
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
class AccountSetupService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountRepository accounts;
    private final AccountInvitationRepository invitations;
    private final PasswordResetTokenRepository resetTokens;
    private final PasswordEncoder passwords;
    private final SessionRegistry sessions;
    private final boolean accountRateLimitEnabled;
    private final int accountRateLimitMaxRequests;
    private final long accountRateLimitWindowMinutes;

    AccountSetupService(AccountRepository accounts, AccountInvitationRepository invitations,
                         PasswordResetTokenRepository resetTokens, PasswordEncoder passwords, SessionRegistry sessions,
                         @Value("${app.security.password-reset.account-rate-limit.enabled:true}") boolean accountRateLimitEnabled,
                         @Value("${app.security.password-reset.account-rate-limit.max-requests:3}") int accountRateLimitMaxRequests,
                         @Value("${app.security.password-reset.account-rate-limit.window-minutes:15}") long accountRateLimitWindowMinutes) {
        this.accounts = accounts;
        this.invitations = invitations;
        this.resetTokens = resetTokens;
        this.passwords = passwords;
        this.sessions = sessions;
        this.accountRateLimitEnabled = accountRateLimitEnabled;
        this.accountRateLimitMaxRequests = Math.max(1, accountRateLimitMaxRequests);
        this.accountRateLimitWindowMinutes = Math.max(1, accountRateLimitWindowMinutes);
    }

    @Transactional
    String createAccountSetupLink(String accountId, String invitedById) {
        AccountEntity account = accounts.findById(accountId).filter(this::isActiveCompanyAccount).orElse(null);
        if (account == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active team account not found.");
        OffsetDateTime now = OffsetDateTime.now();
        resetTokens.deleteAllByAccountIdAndCreatedAtBefore(account.getId(), now.minusDays(30));
        if (accountRateLimitEnabled && resetTokens.countByAccountIdAndCreatedAtGreaterThanEqual(
                account.getId(), now.minusMinutes(accountRateLimitWindowMinutes)) >= accountRateLimitMaxRequests) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many setup links were generated for this account. Try again later.");
        }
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
        invitation.setStatus("PENDING");
        invitation.setSentAt(now);
        invitation.setAcceptedAt(null);
        invitations.save(invitation);
        return "/?reset=" + token;
    }

    @Transactional
    void setPasswordFromSetupLink(String token, String replacement, String currentSessionId) {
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

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 is unavailable.", error);
        }
    }

    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "This account setup link is invalid or expired.");
    }
}
