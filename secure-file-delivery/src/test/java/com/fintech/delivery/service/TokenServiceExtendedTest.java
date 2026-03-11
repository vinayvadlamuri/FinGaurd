package com.fintech.delivery.service;

import com.fintech.delivery.config.DeliveryProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenServiceExtendedTest {

    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        DeliveryProperties props = new DeliveryProperties();
        props.getToken().setSecret("test-secret-key-for-testing-32chars");
        tokenService = new TokenService(props);
    }

    // --- createDownloadToken() ---

    @Test
    void createDownloadToken_expiresAtIsInFuture() {
        var data = tokenService.createDownloadToken(UUID.randomUUID(), "C1", 60, 1);
        assertThat(data.expiresAt()).isAfter(LocalDateTime.now(ZoneOffset.UTC));
    }

    @Test
    void createDownloadToken_expiresAtIsCorrectOffset() {
        LocalDateTime before = LocalDateTime.now(ZoneOffset.UTC);
        var data = tokenService.createDownloadToken(UUID.randomUUID(), "C1", 30, 1);
        LocalDateTime after = LocalDateTime.now(ZoneOffset.UTC);

        assertThat(data.expiresAt()).isAfterOrEqualTo(before.plusMinutes(29));
        assertThat(data.expiresAt()).isBeforeOrEqualTo(after.plusMinutes(31));
    }

    @Test
    void createDownloadToken_claimsContainMaxDownloads() {
        UUID statementId = UUID.randomUUID();
        var data = tokenService.createDownloadToken(statementId, "C1", 60, 3);

        Claims claims = tokenService.verifyToken(data.token());
        assertThat(claims).isNotNull();
        assertThat(claims.get("max_downloads", Integer.class)).isEqualTo(3);
    }

    @Test
    void createDownloadToken_shortSecret_stillWorks() {
        // key shorter than 32 bytes – padded internally
        DeliveryProperties shortProps = new DeliveryProperties();
        shortProps.getToken().setSecret("short");
        TokenService svc = new TokenService(shortProps);

        var data = svc.createDownloadToken(UUID.randomUUID(), "C1", 5, 1);
        Claims claims = svc.verifyToken(data.token());
        assertThat(claims).isNotNull();
    }

    // --- verifyToken() ---

    @Test
    void verifyToken_expiredToken_returnsNull() throws InterruptedException {
        // Create a token that expires in 0 minutes (expired immediately; use negative ms trick via reflection is not needed—
        // the JWT library rounds expiry to seconds, so we use 1 sec and sleep)
        DeliveryProperties props = new DeliveryProperties();
        props.getToken().setSecret("test-secret-key-for-testing-32chars");

        // Build an already-expired token manually via JJWT
        io.jsonwebtoken.security.Keys keys = null;
        SecretKeyHelper helper = new SecretKeyHelper(props);
        String expiredToken = helper.buildExpiredToken();

        Claims result = tokenService.verifyToken(expiredToken);
        assertThat(result).isNull();
    }

    @Test
    void verifyToken_invalidSignature_returnsNull() {
        // Token signed with a different key
        DeliveryProperties otherProps = new DeliveryProperties();
        otherProps.getToken().setSecret("completely-different-secret-32XX");
        TokenService otherService = new TokenService(otherProps);

        var data = otherService.createDownloadToken(UUID.randomUUID(), "C1", 60, 1);

        Claims result = tokenService.verifyToken(data.token());
        assertThat(result).isNull();
    }

    @Test
    void verifyToken_malformedToken_returnsNull() {
        assertThat(tokenService.verifyToken("not.a.jwt")).isNull();
    }

    @Test
    void verifyToken_emptyString_throwsOrReturnsNull() {
        // JJWT throws IllegalArgumentException for blank input before even parsing
        // The service's catch block only catches JwtException, so it will propagate.
        // Verify it either returns null or throws — in any case it's not a valid token.
        try {
            Claims result = tokenService.verifyToken("");
            // if it returns, must be null
            assertThat(result).isNull();
        } catch (IllegalArgumentException e) {
            // expected — JJWT rejects blank compact JWTs before parsing
        }
    }

    // --- hashToken() ---

    @Test
    void hashToken_knownValue_matchesSha256() {
        // SHA-256("abc") = ba7816bf8f01cfea414140de5dae2ec73b00361bbef0469fa72a6
        //                   4939144983 → first few chars check
        String hash = tokenService.hashToken("abc");
        assertThat(hash).startsWith("ba7816bf");
        assertThat(hash).hasSize(64);
    }

    @Test
    void hashToken_emptyString_returns64Chars() {
        String hash = tokenService.hashToken("");
        assertThat(hash).hasSize(64);
    }

    // --- helper inner class to build an expired token ---

    static class SecretKeyHelper {
        private final DeliveryProperties props;

        SecretKeyHelper(DeliveryProperties props) {
            this.props = props;
        }

        String buildExpiredToken() {
            byte[] keyBytes = props.getToken().getSecret().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            if (keyBytes.length < 32) {
                byte[] padded = new byte[32];
                System.arraycopy(keyBytes, 0, padded, 0, keyBytes.length);
                keyBytes = padded;
            }
            javax.crypto.SecretKey key = io.jsonwebtoken.security.Keys.hmacShaKeyFor(keyBytes);
            java.util.Date past = new java.util.Date(System.currentTimeMillis() - 60_000);
            return io.jsonwebtoken.Jwts.builder()
                .subject("test")
                .expiration(past)
                .signWith(key)
                .compact();
        }
    }
}

