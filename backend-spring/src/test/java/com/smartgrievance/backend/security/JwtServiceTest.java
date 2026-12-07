package com.smartgrievance.backend.security;

import com.smartgrievance.backend.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret("test-access-secret-key-at-least-32-bytes");
        props.getJwt().setRefreshSecret("test-refresh-secret-key-at-least-32-bytes");
        props.getJwt().setAccessExpirationMs(60_000L);
        props.getJwt().setRefreshExpirationMs(120_000L);
        jwtService = new JwtService(props);
    }

    @Test
    void generatesAndParsesAccessAndRefreshTokens() {
        UserPrincipal principal = new UserPrincipal(
                "usr-123",
                "+919876543210",
                "CITIZEN",
                List.of("CITIZEN"),
                null,
                null,
                "Papum Pare"
        );

        String accessToken = jwtService.generateAccessToken(principal);
        assertNotNull(accessToken);

        UserPrincipal parsed = jwtService.parseAccessToken(accessToken);
        assertEquals("usr-123", parsed.userId());
        assertEquals("+919876543210", parsed.phone());
        assertEquals("CITIZEN", parsed.activeRole());
        assertEquals("Papum Pare", parsed.district());

        String refreshToken = jwtService.generateRefreshToken("usr-123");
        assertEquals("usr-123", jwtService.parseRefreshTokenSubject(refreshToken));
    }
}
