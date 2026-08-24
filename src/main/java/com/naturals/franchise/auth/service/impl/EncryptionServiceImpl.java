package com.naturals.franchise.auth.service.impl;

import com.naturals.franchise.auth.service.EncryptionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-256-GCM encryption for MFA secrets stored in the database.
 *
 * Storage format: Base64(IV || ciphertext+tag) — the IV and authentication
 * tag are stored together with the ciphertext in a single Base64 blob.
 * The GCM tag (16 bytes) is appended to the ciphertext by Java's Cipher
 * implementation automatically.
 *
 * Key material: the MFA_ENCRYPTION_KEY env var must contain the 32-byte
 * (256-bit) AES key as a Base64-encoded string (44 chars with standard
 * encoding). Startup fails fast if the decoded key is not exactly 32 bytes.
 */
@Service
public class EncryptionServiceImpl implements EncryptionService {

    private static final int GCM_IV_LENGTH_BYTES = 12;
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final String ALGORITHM = "AES/GCM/NoPadding";

    private final byte[] keyBytes;
    private final SecureRandom secureRandom = new SecureRandom();

    public EncryptionServiceImpl(@Value("${app.security.mfa.encryption-key}") String base64Key) {
        byte[] decoded = Base64.getDecoder().decode(base64Key);
        if (decoded.length != 32) {
            throw new IllegalStateException(
                "MFA_ENCRYPTION_KEY must decode to exactly 32 bytes (256 bits); got " + decoded.length);
        }
        this.keyBytes = decoded;
    }

    @Override
    public String encrypt(String plaintext) {
        try {
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE,
                new SecretKeySpec(keyBytes, "AES"),
                new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));

            byte[] ciphertextWithTag = cipher.doFinal(plaintext.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            // Prepend IV to ciphertext+tag, then Base64-encode the whole thing
            byte[] combined = new byte[GCM_IV_LENGTH_BYTES + ciphertextWithTag.length];
            System.arraycopy(iv, 0, combined, 0, GCM_IV_LENGTH_BYTES);
            System.arraycopy(ciphertextWithTag, 0, combined, GCM_IV_LENGTH_BYTES, ciphertextWithTag.length);

            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new IllegalStateException("AES-256-GCM encryption failed", e);
        }
    }

    @Override
    public String decrypt(String ciphertext) {
        try {
            byte[] combined = Base64.getDecoder().decode(ciphertext);
            if (combined.length < GCM_IV_LENGTH_BYTES + GCM_TAG_LENGTH_BITS / 8) {
                throw new IllegalArgumentException("Ciphertext too short to contain IV and GCM tag");
            }

            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH_BYTES);

            int ctLen = combined.length - GCM_IV_LENGTH_BYTES;
            byte[] ct = new byte[ctLen];
            System.arraycopy(combined, GCM_IV_LENGTH_BYTES, ct, 0, ctLen);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE,
                new SecretKeySpec(keyBytes, "AES"),
                new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));

            return new String(cipher.doFinal(ct), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("AES-256-GCM decryption failed", e);
        }
    }
}
