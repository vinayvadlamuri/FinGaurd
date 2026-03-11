package com.fintech.delivery.service;

import com.fintech.delivery.config.DeliveryProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

class TokenServiceTest {
    private TokenService tokenService;

    @BeforeEach void setUp() {
        DeliveryProperties props = new DeliveryProperties();
        props.getToken().setSecret("test-secret-key-for-testing-32chars");
        tokenService = new TokenService(props);
    }

    @Test void createAndVerify_success() {
        UUID statementId = UUID.randomUUID();
        var data = tokenService.createDownloadToken(statementId, "CUST-001", 60, 1);
        assertThat(data.token()).isNotBlank();
        assertThat(data.expiresAt()).isAfter(LocalDateTime.now(ZoneOffset.UTC));

        Claims claims = tokenService.verifyToken(data.token());
        assertThat(claims).isNotNull();
        assertThat(claims.getSubject()).isEqualTo("CUST-001");
        assertThat(claims.get("statement_id", String.class)).isEqualTo(statementId.toString());
        assertThat(claims.get("type", String.class)).isEqualTo("download");
    }

    @Test void verifyInvalidToken_returnsNull() {
        Claims result = tokenService.verifyToken("invalid.token.here");
        assertThat(result).isNull();
    }

    @Test void hashToken_isDeterministic() {
        String hash1 = tokenService.hashToken("my-test-token");
        String hash2 = tokenService.hashToken("my-test-token");
        assertThat(hash1).isEqualTo(hash2);
        assertThat(hash1).hasSize(64); // SHA-256 hex
    }

    @Test void differentTokens_differentHashes() {
        String hash1 = tokenService.hashToken("token-1");
        String hash2 = tokenService.hashToken("token-2");
        assertThat(hash1).isNotEqualTo(hash2);
    }
}
