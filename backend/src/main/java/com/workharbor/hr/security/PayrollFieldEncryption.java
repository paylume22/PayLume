package com.workharbor.hr.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PayrollFieldEncryption {
    static final String PREFIX = "enc:v1:";
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private final SecureRandom random = new SecureRandom();
    private final SecretKey key;

    public PayrollFieldEncryption(@Value("${app.security.payroll-encryption.enabled:false}") boolean enabled,
                                  @Value("${app.security.payroll-encryption.key:}") String encodedKey) {
        if (!enabled) {
            key = null;
            return;
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(encodedKey);
        } catch (IllegalArgumentException invalid) {
            throw new IllegalStateException("WORKHARBOR_PAYROLL_ENCRYPTION_KEY must be Base64-encoded.");
        }
        if (bytes.length != 32) throw new IllegalStateException("WORKHARBOR_PAYROLL_ENCRYPTION_KEY must encode 32 bytes.");
        key = new SecretKeySpec(bytes, "AES");
        Arrays.fill(bytes, (byte) 0);
    }

    public boolean enabled() {
        return key != null;
    }

    public String protect(String value, String table, String column, Object id) {
        if (value == null || !enabled()) return value;
        byte[] nonce = new byte[NONCE_BYTES];
        random.nextBytes(nonce);
        byte[] encrypted = crypt(Cipher.ENCRYPT_MODE, nonce, context(table, column, id), value.getBytes(StandardCharsets.UTF_8));
        byte[] envelope = Arrays.copyOf(nonce, NONCE_BYTES + encrypted.length);
        System.arraycopy(encrypted, 0, envelope, NONCE_BYTES, encrypted.length);
        return PREFIX + Base64.getEncoder().encodeToString(envelope);
    }

    public String read(String stored, String table, String column, Object id) {
        if (stored == null) return null;
        if (!enabled() && !stored.startsWith(PREFIX)) return stored;
        if (!enabled() || !stored.startsWith(PREFIX)) throw new IllegalStateException("Payroll encryption state is invalid.");
        byte[] envelope;
        try {
            envelope = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
        } catch (IllegalArgumentException invalid) {
            throw new IllegalStateException("Payroll ciphertext is invalid.");
        }
        if (envelope.length < NONCE_BYTES + TAG_BITS / 8) throw new IllegalStateException("Payroll ciphertext is invalid.");
        byte[] decrypted = crypt(Cipher.DECRYPT_MODE, Arrays.copyOf(envelope, NONCE_BYTES), context(table, column, id),
                Arrays.copyOfRange(envelope, NONCE_BYTES, envelope.length));
        return new String(decrypted, StandardCharsets.UTF_8);
    }

    private byte[] crypt(int mode, byte[] nonce, byte[] context, byte[] input) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, nonce));
            cipher.updateAAD(context);
            return cipher.doFinal(input);
        } catch (GeneralSecurityException invalid) {
            throw new IllegalStateException("Payroll field encryption could not be verified.");
        }
    }

    private static byte[] context(String table, String column, Object id) {
        // Authenticate the storage location so ciphertext cannot be moved to another field or employee.
        return (PREFIX + table + ":" + column + ":" + id).getBytes(StandardCharsets.UTF_8);
    }
}
