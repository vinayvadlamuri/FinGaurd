package com.fintech.delivery.service;

import com.fintech.delivery.config.DeliveryProperties;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.HexFormat;
import java.util.UUID;

@Service @RequiredArgsConstructor @Slf4j
public class TokenService {
    private final DeliveryProperties props;

    public record TokenData(String token, LocalDateTime expiresAt) {}

    public TokenData createDownloadToken(UUID statementId, String customerId, int expiryMinutes, int maxDownloads) {
        LocalDateTime expiresAt = LocalDateTime.now(ZoneOffset.UTC).plusMinutes(expiryMinutes);
        Date expiresAtDate = Date.from(expiresAt.toInstant(ZoneOffset.UTC));

        String token = Jwts.builder()
            .subject(customerId)
            .claim("statement_id", statementId.toString())
            .claim("type", "download")
            .claim("max_downloads", maxDownloads)
            .issuedAt(new Date())
            .expiration(expiresAtDate)
            .signWith(getKey())
            .compact();

        return new TokenData(token, expiresAt);
    }

    public Claims verifyToken(String token) {
        try {
            return Jwts.parser().verifyWith(getKey()).build()
                .parseSignedClaims(token).getPayload();
        } catch (ExpiredJwtException e) {
            log.warn("Token expired");
            return null;
        } catch (JwtException e) {
            log.warn("Invalid token: {}", e.getMessage());
            return null;
        }
    }

    public String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    private SecretKey getKey() {
        byte[] keyBytes = props.getToken().getSecret().getBytes(StandardCharsets.UTF_8);
        // Ensure at least 32 bytes for HS256
        if (keyBytes.length < 32) {
            byte[] padded = new byte[32];
            System.arraycopy(keyBytes, 0, padded, 0, keyBytes.length);
            keyBytes = padded;
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
