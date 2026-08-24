package com.naturals.franchise.auth.service.impl;

import com.naturals.franchise.auth.service.TotpService;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;

/**
 * RFC 6238 TOTP implementation using HmacSHA1.
 *
 * Algorithm:
 *   1. Decode the Base32 secret to raw key bytes.
 *   2. Compute the time-step counter T = floor(epochSeconds / 30).
 *   3. HMAC-SHA1(key, 8-byte big-endian T) → 20 bytes.
 *   4. Dynamic truncation: offset = hmac[19] & 0x0F;
 *      P = (hmac[offset..offset+3] & 0x7FFFFFFF).
 *   5. OTP = P % 10^6, zero-padded to 6 digits.
 *
 * Verification window: T-1, T, T+1 (±30 s clock skew tolerance).
 */
@Service
public class TotpServiceImpl implements TotpService {

    private static final int TOTP_DIGITS = 6;
    private static final int TIME_STEP_SECONDS = 30;
    private static final int VERIFY_WINDOW = 1;
    private static final int SECRET_BYTES = 20;

    // RFC 4648 Base32 alphabet
    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    private final Clock clock;

    public TotpServiceImpl(Clock clock) {
        this.clock = clock;
    }

    @Override
    public String generateSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        new SecureRandom().nextBytes(bytes);
        return base32Encode(bytes);
    }

    @Override
    public String generateQrCodeUri(String base32Secret, String email, String issuer) {
        String encodedIssuer = URLEncoder.encode(issuer, StandardCharsets.UTF_8);
        String encodedAccount = URLEncoder.encode(issuer + ":" + email, StandardCharsets.UTF_8);
        String encodedSecret = URLEncoder.encode(base32Secret, StandardCharsets.UTF_8);
        return "otpauth://totp/" + encodedAccount
            + "?secret=" + encodedSecret
            + "&issuer=" + encodedIssuer
            + "&algorithm=SHA1&digits=6&period=30";
    }

    @Override
    public boolean verifyTotp(String base32Secret, String totp) {
        long currentStep = clock.instant().getEpochSecond() / TIME_STEP_SECONDS;
        byte[] keyBytes = base32Decode(base32Secret);
        for (int delta = -VERIFY_WINDOW; delta <= VERIFY_WINDOW; delta++) {
            String expected = computeTotp(keyBytes, currentStep + delta, TOTP_DIGITS);
            if (expected.equals(totp)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Computes a TOTP string for a given key and time-step counter.
     * Public to support RFC 6238 test vector verification in tests outside this package.
     *
     * @param keyBytes raw HMAC key bytes (not Base32-encoded)
     * @param counter  the time-step counter (floor(epochSeconds / 30))
     * @param digits   number of OTP digits (use 6 for production, 8 for RFC test vectors)
     * @return zero-padded OTP string
     */
    public String computeTotp(byte[] keyBytes, long counter, int digits) {
        byte[] counterBytes = ByteBuffer.allocate(8).putLong(counter).array();
        byte[] hmac = hmacSha1(keyBytes, counterBytes);

        int offset = hmac[hmac.length - 1] & 0x0F;
        int truncated = ((hmac[offset] & 0x7F) << 24)
            | ((hmac[offset + 1] & 0xFF) << 16)
            | ((hmac[offset + 2] & 0xFF) << 8)
            | (hmac[offset + 3] & 0xFF);

        long divisor = 1;
        for (int i = 0; i < digits; i++) divisor *= 10;

        int otp = (int) (truncated % divisor);
        return String.format("%0" + digits + "d", otp);
    }

    private byte[] hmacSha1(byte[] key, byte[] data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            return mac.doFinal(data);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HmacSHA1 unavailable — JRE is broken", e);
        }
    }

    // ── RFC 4648 Base32 ───────────────────────────────────────────────────────

    public static String base32Encode(byte[] data) {
        if (data.length == 0) return "";
        StringBuilder sb = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                bitsLeft -= 5;
                sb.append(BASE32_ALPHABET.charAt((buffer >> bitsLeft) & 0x1F));
            }
        }
        if (bitsLeft > 0) {
            buffer <<= (5 - bitsLeft);
            sb.append(BASE32_ALPHABET.charAt(buffer & 0x1F));
        }
        // Standard padding to multiple of 8
        while (sb.length() % 8 != 0) sb.append('=');
        return sb.toString();
    }

    public static byte[] base32Decode(String input) {
        if (input == null || input.isEmpty()) return new byte[0];
        String normalized = input.toUpperCase().replaceAll("=", "");
        int buffer = 0;
        int bitsLeft = 0;
        int outputLen = normalized.length() * 5 / 8;
        byte[] output = new byte[outputLen];
        int outputIndex = 0;
        for (char c : normalized.toCharArray()) {
            int val = BASE32_ALPHABET.indexOf(c);
            if (val < 0) {
                throw new IllegalArgumentException("Invalid Base32 character: " + c);
            }
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bitsLeft -= 8;
                output[outputIndex++] = (byte) ((buffer >> bitsLeft) & 0xFF);
            }
        }
        return output;
    }
}
