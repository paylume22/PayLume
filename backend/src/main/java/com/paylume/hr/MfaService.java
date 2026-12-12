package com.paylume.hr;

import jakarta.servlet.http.HttpSession;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Locale;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.paylume.hr.entity.AccountEntity;
import com.paylume.hr.entity.MfaRecoveryCode;
import com.paylume.hr.repository.AccountRepository;
import com.paylume.hr.repository.MfaRecoveryCodeRepository;

@Service
class MfaService {
    private static final Logger log = LoggerFactory.getLogger(MfaService.class);
    record Account(String id, String role, boolean enabled, String secret, String pending, int failedAttempts, OffsetDateTime lockedUntil) {}
    record Status(boolean mfaRequired, boolean enabled, boolean verified) {}
    record Enrollment(String secret, String otpauthUrl) {}

    private static final String SESSION_USER = "paylume.mfa.user";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".toCharArray();
    private final AccountRepository accounts;
    private final MfaRecoveryCodeRepository recoveryCodes;
    private final byte[] encryptionKey;
    private final boolean lockoutEnabled;
    private final int lockoutMaxFailures;
    private final long lockoutMinutes;

    MfaService(AccountRepository accounts, MfaRecoveryCodeRepository recoveryCodes,
            @Value("${app.mfa.encryption-key:}") String configuredKey,
            @Value("${app.security.mfa.lockout.enabled:true}") boolean lockoutEnabled,
            @Value("${app.security.mfa.lockout.max-failures:5}") int lockoutMaxFailures,
            @Value("${app.security.mfa.lockout.window-minutes:15}") long lockoutMinutes) {
        if (configuredKey != null && !configuredKey.isBlank() && configuredKey.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("PAYLUME_MFA_ENCRYPTION_KEY must be at least 32 bytes.");
        }
        this.accounts = accounts;
        this.recoveryCodes = recoveryCodes;
        this.lockoutEnabled = lockoutEnabled;
        this.lockoutMaxFailures = Math.max(1, lockoutMaxFailures);
        this.lockoutMinutes = Math.max(1, lockoutMinutes);
        try { this.encryptionKey = configuredKey == null || configuredKey.isBlank() ? null
                : MessageDigest.getInstance("SHA-256").digest(configuredKey.getBytes(StandardCharsets.UTF_8)); }
        catch (java.security.NoSuchAlgorithmException failure) { throw new IllegalStateException(failure); }
    }

    Status status(String email, HttpSession session) {
        Account account = account(email);
        boolean required = requiresMfa(account.role());
        return new Status(required, account.enabled(), !required || email.equals(session.getAttribute(SESSION_USER)));
    }

    @Transactional
    Enrollment begin(String email) {
        Account account = account(email);
        requireEligible(account);
        if (account.enabled()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Multi-factor authentication is already enabled.");
        String secret = newSecret();
        AccountEntity stored = accountEntity(email);
        stored.setMfaPendingSecretEncrypted(encrypt(secret));
        accounts.save(stored);
        String label = java.net.URLEncoder.encode("PayLume:" + email, StandardCharsets.UTF_8).replace("+", "%20");
        String url = "otpauth://totp/" + label + "?secret=" + secret + "&issuer=PayLume&algorithm=SHA1&digits=6&period=30";
        return new Enrollment(secret, url);
    }

    @Transactional
    java.util.List<String> confirm(String email, String code, HttpSession session) {
        Account account = account(email);
        requireEligible(account);
        ensureNotLocked(account);
        if (account.pending() == null || !validCode(decrypt(account.pending()), code)) {
            registerFailure(email);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter the current six-digit code from your authenticator app.");
        }
        AccountEntity stored = accountEntity(email);
        stored.setMfaSecretEncrypted(stored.getMfaPendingSecretEncrypted());
        stored.setMfaPendingSecretEncrypted(null);
        stored.setMfaEnabled(true);
        accounts.save(stored);
        resetFailures(email);
        recoveryCodes.deleteByAccountId(account.id());
        java.util.List<String> recovery = new java.util.ArrayList<>();
        java.util.List<MfaRecoveryCode> storedRecoveryCodes = new java.util.ArrayList<>();
        OffsetDateTime createdAt = OffsetDateTime.now();
        for (int index = 0; index < 10; index++) {
            String value = recoveryCode(); recovery.add(value);
            storedRecoveryCodes.add(new MfaRecoveryCode(java.util.UUID.randomUUID().toString(), account.id(), hash(value), createdAt));
        }
        recoveryCodes.saveAll(storedRecoveryCodes);
        session.setAttribute(SESSION_USER, email);
        return java.util.List.copyOf(recovery);
    }

    @Transactional
    void verify(String email, String code, HttpSession session) {
        Account account = account(email);
        requireEligible(account);
        ensureNotLocked(account);
        boolean valid = account.enabled() && account.secret() != null && validCode(decrypt(account.secret()), code);
        if (!valid && code != null && code.toUpperCase(Locale.ROOT).matches("[A-Z0-9]{12}")) {
            String codeHash = hash(code.toUpperCase(Locale.ROOT));
            int used = recoveryCodes.consumeUnusedCode(account.id(), codeHash, OffsetDateTime.now());
            valid = used == 1;
        }
        if (!valid) {
            registerFailure(email);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "That authentication code is not valid.");
        }
        resetFailures(email);
        session.setAttribute(SESSION_USER, email);
    }

    private Account account(String email) {
        AccountEntity account = accountEntity(email);
        return new Account(account.getId(), account.getRole(), Boolean.TRUE.equals(account.getMfaEnabled()),
                account.getMfaSecretEncrypted(), account.getMfaPendingSecretEncrypted(),
                account.getMfaFailedAttempts() == null ? 0 : account.getMfaFailedAttempts(), account.getMfaLockedUntil());
    }

    private AccountEntity accountEntity(String email) {
        return accounts.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private void requireEligible(Account account) {
        if (!requiresMfa(account.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account does not require multi-factor authentication.");
    }
    private boolean requiresMfa(String role) { return "COMPANY_ADMIN".equals(role) || "MANAGER".equals(role) || "OWNER".equals(role); }

    private void ensureNotLocked(Account account) {
        if (lockoutEnabled && account.lockedUntil() != null && account.lockedUntil().isAfter(OffsetDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many incorrect codes. Wait " + lockoutMinutes + " minutes and try again.");
        }
    }
    private void registerFailure(String email) {
        if (!lockoutEnabled) return;
        OffsetDateTime now = OffsetDateTime.now();
        AccountEntity account = accountEntity(email);
        int failures = (account.getMfaFailedAttempts() == null ? 0 : account.getMfaFailedAttempts()) + 1;
        account.setMfaFailedAttempts(failures);
        if (failures >= lockoutMaxFailures) account.setMfaLockedUntil(now.plusMinutes(lockoutMinutes));
        accounts.save(account);
    }
    private void resetFailures(String email) {
        AccountEntity account = accountEntity(email);
        account.setMfaFailedAttempts(0);
        account.setMfaLockedUntil(null);
        accounts.save(account);
    }
    private String recoveryCode() {
        byte[] bytes = new byte[9]; RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).toUpperCase(Locale.ROOT).replace('-', 'A').replace('_', 'B');
    }
    private String hash(String value) {
        try { return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException failure) { throw new IllegalStateException(failure); }
    }

    private String newSecret() {
        byte[] bytes = new byte[20]; RANDOM.nextBytes(bytes);
        StringBuilder output = new StringBuilder(); int buffer = 0, bits = 0;
        for (byte value : bytes) {
            buffer = (buffer << 8) | (value & 0xff); bits += 8;
            while (bits >= 5) { output.append(BASE32[(buffer >> (bits - 5)) & 31]); bits -= 5; }
        }
        if (bits > 0) output.append(BASE32[(buffer << (5 - bits)) & 31]);
        return output.toString();
    }

    private boolean validCode(String secret, String code) {
        if (code == null || !code.matches("[0-9]{6}")) return false;
        long step = Instant.now().getEpochSecond() / 30;
        for (long offset = -1; offset <= 1; offset++) {
            if (MessageDigest.isEqual(totp(secret, step + offset).getBytes(StandardCharsets.US_ASCII), code.getBytes(StandardCharsets.US_ASCII))) return true;
        }
        return false;
    }

    private String totp(String secret, long step) {
        try {
            byte[] key = decodeBase32(secret);
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());
            int offset = hash[hash.length - 1] & 0x0f;
            int binary = ((hash[offset] & 0x7f) << 24) | ((hash[offset + 1] & 0xff) << 16)
                    | ((hash[offset + 2] & 0xff) << 8) | (hash[offset + 3] & 0xff);
            return String.format(Locale.ROOT, "%06d", binary % 1_000_000);
        } catch (java.security.GeneralSecurityException failure) { throw new IllegalStateException(failure); }
    }

    private byte[] decodeBase32(String text) {
        ByteBuffer output = ByteBuffer.allocate(text.length() * 5 / 8);
        int buffer = 0, bits = 0;
        for (char symbol : text.toUpperCase(Locale.ROOT).toCharArray()) {
            int value = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".indexOf(symbol);
            if (value < 0) throw new IllegalArgumentException("Invalid TOTP secret.");
            buffer = (buffer << 5) | value; bits += 5;
            if (bits >= 8) { output.put((byte) (buffer >> (bits - 8))); bits -= 8; }
        }
        return java.util.Arrays.copyOf(output.array(), output.position());
    }

    private String encrypt(String value) {
        if (encryptionKeyMissing()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "MFA setup is unavailable until PAYLUME_MFA_ENCRYPTION_KEY is configured.");
        try {
            byte[] iv = new byte[12]; RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(encryptionKey, "AES"), new GCMParameterSpec(128, iv));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + 1 + cipher.getOutputSize(value.length()))
                    .put((byte) iv.length).put(iv).put(cipher.doFinal(value.getBytes(StandardCharsets.UTF_8))).array());
        } catch (java.security.GeneralSecurityException failure) { throw new IllegalStateException("Could not encrypt the MFA secret.", failure); }
    }

    private String decrypt(String value) {
        if (encryptionKeyMissing()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "MFA verification is unavailable until PAYLUME_MFA_ENCRYPTION_KEY is configured.");
        try {
            ByteBuffer stored = ByteBuffer.wrap(Base64.getDecoder().decode(value)); int ivLength = stored.get() & 0xff;
            byte[] iv = new byte[ivLength]; stored.get(iv); byte[] ciphertext = new byte[stored.remaining()]; stored.get(ciphertext);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(encryptionKey, "AES"), new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (java.security.GeneralSecurityException | IllegalArgumentException failure) {
            log.error("Could not decrypt the stored MFA secret. Check the configured MFA encryption key and stored ciphertext format.", failure);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The MFA secret could not be decrypted. Check the encryption key.");
        }
    }
    private boolean encryptionKeyMissing() { return encryptionKey == null; }
}
