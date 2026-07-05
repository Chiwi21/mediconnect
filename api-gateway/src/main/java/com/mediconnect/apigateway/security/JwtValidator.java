package com.mediconnect.apigateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;

/**
 * Valida JWT emitidos por el Auth Service. Usa la MISMA clave secreta
 * (jwt.secret) configurada alli, por lo que nunca necesita llamar por red
 * al Auth Service para verificar un token: la validacion de firma es
 * puramente local y muy rapida (importante para no anadir latencia a
 * cada peticion que pasa por el Gateway).
 */
@Component
public class JwtValidator {

    @Value("${jwt.secret}")
    private String secretKey;

    /**
     * Retorna los claims del token si la firma y expiracion son validas,
     * o lanza JwtException si el token fue alterado, expiro, o esta
     * mal formado.
     */
    public Claims validateAndExtractClaims(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes());
    }
}
