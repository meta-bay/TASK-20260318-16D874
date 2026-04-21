package com.petplatform.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private final AuthProperties authProperties;
    private final Clock clock;

    public JwtTokenService(AuthProperties authProperties, Clock clock) {
        this.authProperties = authProperties;
        this.clock = clock;
    }

    public TokenPayload generateAccessToken(Long userId, String username, String roleCode) {
        Instant issuedAt = clock.instant();
        Instant expiresAt = issuedAt.plusSeconds(authProperties.getAccessTokenExpirationSeconds());
        String jti = UUID.randomUUID().toString();

        String token = Jwts.builder()
            .setSubject(username)
            .setId(jti)
            .claim("uid", userId)
            .claim("role", roleCode)
            .setIssuedAt(Date.from(issuedAt))
            .setExpiration(Date.from(expiresAt))
            .signWith(resolveSigningKey(), SignatureAlgorithm.HS256)
            .compact();

        return new TokenPayload(token, jti, issuedAt, expiresAt);
    }

    public Claims parseClaims(String token) {
        try {
            return Jwts.parserBuilder()
                .setSigningKey(resolveSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
        } catch (ExpiredJwtException ex) {
            throw new JwtValidationException("Token expired", true);
        } catch (MalformedJwtException | UnsupportedJwtException | SignatureException | IllegalArgumentException ex) {
            throw new JwtValidationException("Invalid token", false);
        }
    }

    public Optional<String> extractBearerToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return Optional.empty();
        }
        return Optional.of(authorizationHeader.substring(7));
    }

    private Key resolveSigningKey() {
        String secret = authProperties.getSecret();
        try {
            return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        } catch (IllegalArgumentException ignored) {
            byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
            return Keys.hmacShaKeyFor(secretBytes);
        }
    }

    public record TokenPayload(String token, String jti, Instant issuedAt, Instant expiresAt) {
    }
}
