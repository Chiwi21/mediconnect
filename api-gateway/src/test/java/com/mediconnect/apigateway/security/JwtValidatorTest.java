package com.mediconnect.apigateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test unitario de JwtValidator: genera tokens manualmente con la misma
 * libreria (JJWT) que usaria Auth Service, para verificar de forma
 * aislada (sin depender de Auth Service real corriendo) que el Gateway
 * acepta tokens validos y rechaza los invalidos/expirados/mal firmados -
 * el comportamiento central de seguridad de todo el sistema.
 */
class JwtValidatorTest {

    private static final String SECRET = "test-secret-key-at-least-32-characters-long-for-hmac-sha256";

    private JwtValidator jwtValidator;

    @BeforeEach
    void setUp() {
        jwtValidator = new JwtValidator();
        ReflectionTestUtils.setField(jwtValidator, "secretKey", SECRET);
    }

    private String buildToken(String subject, String role, long expirationMs, String secret) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes());
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .claims(Map.of("role", role))
                .subject(subject)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    @Test
    void deberiaAceptarUnTokenValidoYExtraerSusClaims() {
        String token = buildToken("admin@mediconnect.com", "ADMIN", 3600000, SECRET);

        Claims claims = jwtValidator.validateAndExtractClaims(token);

        assertEquals("admin@mediconnect.com", claims.getSubject());
        assertEquals("ADMIN", claims.get("role", String.class));
    }

    @Test
    void deberiaRechazarUnTokenFirmadoConClaveDistinta() {
        String tokenConClaveIncorrecta = buildToken(
                "admin@mediconnect.com", "ADMIN", 3600000, "una-clave-completamente-diferente-de-32-caracteres"
        );

        assertThrows(JwtException.class, () -> jwtValidator.validateAndExtractClaims(tokenConClaveIncorrecta));
    }

    @Test
    void deberiaRechazarUnTokenExpirado() {
        // Token "emitido" hace mas tiempo del que dura, ya vencido.
        String tokenExpirado = buildToken("admin@mediconnect.com", "ADMIN", -1000, SECRET);

        assertThrows(JwtException.class, () -> jwtValidator.validateAndExtractClaims(tokenExpirado));
    }

    @Test
    void deberiaRechazarUnTokenMalformado() {
        assertThrows(Exception.class, () -> jwtValidator.validateAndExtractClaims("esto-no-es-un-jwt-valido"));
    }
}
