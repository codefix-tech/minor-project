package com.smartgrievance.backend.security;

import com.smartgrievance.backend.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

@Service
public class JwtService {

    private final AppProperties properties;

    public JwtService(AppProperties properties) {
        this.properties = properties;
    }

    public String generateAccessToken(UserPrincipal principal) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + properties.getJwt().getAccessExpirationMs());

        return Jwts.builder()
                .subject(principal.userId())
                .claim("phone", principal.phone())
                .claim("activeRole", principal.activeRole())
                .claim("roles", principal.roles())
                .claim("departmentId", principal.departmentId())
                .claim("jurisdictionId", principal.jurisdictionId())
                .claim("district", principal.district())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(accessKey())
                .compact();
    }

    public String generateRefreshToken(String userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + properties.getJwt().getRefreshExpirationMs());

        return Jwts.builder()
                .subject(userId)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(refreshKey())
                .compact();
    }

    public UserPrincipal parseAccessToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(accessKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        @SuppressWarnings("unchecked")
        List<String> roles = claims.get("roles", List.class);
        String activeRole = claims.get("activeRole", String.class);

        return new UserPrincipal(
                claims.getSubject(),
                claims.get("phone", String.class),
                activeRole,
                roles != null ? roles : (activeRole != null ? List.of(activeRole) : List.of()),
                claims.get("departmentId", String.class),
                claims.get("jurisdictionId", String.class),
                claims.get("district", String.class)
        );
    }

    public String parseRefreshTokenSubject(String refreshToken) {
        return Jwts.parser()
                .verifyWith(refreshKey())
                .build()
                .parseSignedClaims(refreshToken)
                .getPayload()
                .getSubject();
    }

    private SecretKey accessKey() {
        return Keys.hmacShaKeyFor(properties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8));
    }

    private SecretKey refreshKey() {
        return Keys.hmacShaKeyFor(properties.getJwt().getRefreshSecret().getBytes(StandardCharsets.UTF_8));
    }
}
