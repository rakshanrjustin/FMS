package com.naturals.franchise.auth.service;

import com.naturals.franchise.auth.service.impl.TotpServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests TotpServiceImpl against the official RFC 6238 Appendix B SHA-1 test vectors.
 *
 * RFC 6238 Appendix B specifies test vectors using:
 *   Seed (SHA-1): "12345678901234567890" as ASCII bytes (20 bytes)
 *   Digit count : 8
 *   Time step   : 30 seconds
 *   T0          : 0
 *
 * The computeTotp(byte[], long, int) method is tested directly with raw key bytes
 * so we can provide the exact RFC key without going through Base32 round-tripping.
 */
class TotpServiceTest {

    private static final byte[] RFC_SEED_SHA1 =
        "12345678901234567890".getBytes(StandardCharsets.US_ASCII);

    private TotpServiceImpl totpService;

    @BeforeEach
    void setUp() {
        totpService = new TotpServiceImpl(Clock.systemUTC());
    }

    // ── RFC 6238 Appendix B — SHA-1 test vectors ─────────────────────────────

    @Test
    @DisplayName("RFC 6238 vector: T=1 (epoch=59) → 94287082")
    void rfc6238_t1() {
        assertThat(totpService.computeTotp(RFC_SEED_SHA1, 1L, 8)).isEqualTo("94287082");
    }

    @Test
    @DisplayName("RFC 6238 vector: T=0x23523EC (epoch=1111111109) → 07081804")
    void rfc6238_t0x23523EC() {
        assertThat(totpService.computeTotp(RFC_SEED_SHA1, 0x23523ECL, 8)).isEqualTo("07081804");
    }

    @Test
    @DisplayName("RFC 6238 vector: T=0x23523ED (epoch=1111111111) → 14050471")
    void rfc6238_t0x23523ED() {
        assertThat(totpService.computeTotp(RFC_SEED_SHA1, 0x23523EDL, 8)).isEqualTo("14050471");
    }

    @Test
    @DisplayName("RFC 6238 vector: T=0x273EF07 (epoch=1234567890) → 89005924")
    void rfc6238_t0x273EF07() {
        assertThat(totpService.computeTotp(RFC_SEED_SHA1, 0x273EF07L, 8)).isEqualTo("89005924");
    }

    @Test
    @DisplayName("RFC 6238 vector: T=0x3F940AA (epoch=2000000000) → 69279037")
    void rfc6238_t0x3F940AA() {
        assertThat(totpService.computeTotp(RFC_SEED_SHA1, 0x3F940AAL, 8)).isEqualTo("69279037");
    }

    @Test
    @DisplayName("RFC 6238 vector: T=0x27BC86AA (epoch=20000000000) → 65353130")
    void rfc6238_t0x27BC86AA() {
        assertThat(totpService.computeTotp(RFC_SEED_SHA1, 0x27BC86AAL, 8)).isEqualTo("65353130");
    }

    // ── Base32 encode/decode round-trip ──────────────────────────────────────

    @Test
    @DisplayName("Base32 encode then decode round-trips 20-byte secret")
    void base32RoundTrip() {
        byte[] original = RFC_SEED_SHA1;
        String encoded = TotpServiceImpl.base32Encode(original);
        byte[] decoded = TotpServiceImpl.base32Decode(encoded);
        assertThat(decoded).isEqualTo(original);
    }

    @Test
    @DisplayName("Base32 decode handles lowercase input")
    void base32DecodesCaseInsensitive() {
        String encoded = TotpServiceImpl.base32Encode(RFC_SEED_SHA1).toLowerCase();
        byte[] decoded = TotpServiceImpl.base32Decode(encoded);
        assertThat(decoded).isEqualTo(RFC_SEED_SHA1);
    }

    @Test
    @DisplayName("Base32 decode rejects characters outside alphabet")
    void base32DecodeRejectsInvalid() {
        assertThatThrownBy(() -> TotpServiceImpl.base32Decode("AAAA!"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    // ── Verify with time window ───────────────────────────────────────────────

    @Test
    @DisplayName("verifyTotp accepts code from current time step")
    void verifyCurrentStep() {
        // Fix the clock so we can produce a known OTP, then verify it
        long fixedEpoch = 1234567890L; // T = 0x273EF07
        Clock fixed = Clock.fixed(Instant.ofEpochSecond(fixedEpoch), ZoneOffset.UTC);
        TotpServiceImpl svc = new TotpServiceImpl(fixed);

        String secret = TotpServiceImpl.base32Encode(RFC_SEED_SHA1);
        // 8-digit: 89005924 → 6-digit: last 6 digits of (89005924 % 1_000_000) = 005924
        String expected = svc.computeTotp(RFC_SEED_SHA1, fixedEpoch / 30, 6);

        assertThat(svc.verifyTotp(secret, expected)).isTrue();
    }

    @Test
    @DisplayName("verifyTotp accepts code from previous time step (clock skew)")
    void verifyPreviousStep() {
        long fixedEpoch = 1234567890L;
        Clock fixed = Clock.fixed(Instant.ofEpochSecond(fixedEpoch), ZoneOffset.UTC);
        TotpServiceImpl svc = new TotpServiceImpl(fixed);

        String secret = TotpServiceImpl.base32Encode(RFC_SEED_SHA1);
        // OTP for one step earlier
        String prevOtp = svc.computeTotp(RFC_SEED_SHA1, (fixedEpoch / 30) - 1, 6);

        assertThat(svc.verifyTotp(secret, prevOtp)).isTrue();
    }

    @Test
    @DisplayName("verifyTotp rejects code more than one step old")
    void verifyTooOldCode() {
        long fixedEpoch = 1234567890L;
        Clock fixed = Clock.fixed(Instant.ofEpochSecond(fixedEpoch), ZoneOffset.UTC);
        TotpServiceImpl svc = new TotpServiceImpl(fixed);

        String secret = TotpServiceImpl.base32Encode(RFC_SEED_SHA1);
        String oldOtp = svc.computeTotp(RFC_SEED_SHA1, (fixedEpoch / 30) - 2, 6);

        assertThat(svc.verifyTotp(secret, oldOtp)).isFalse();
    }

    @Test
    @DisplayName("generateSecret returns a 32-char (no-padding) Base32 string of 20 bytes")
    void generateSecretLength() {
        String secret = totpService.generateSecret();
        // 20 bytes * 8/5 = 32 chars, padded to next multiple of 8 = 32 (already aligned)
        assertThat(secret).hasSizeGreaterThanOrEqualTo(32);
        byte[] decoded = TotpServiceImpl.base32Decode(secret);
        assertThat(decoded).hasSize(20);
    }
}
