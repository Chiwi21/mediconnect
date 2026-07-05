package com.mediconnect.apigateway.filter;

import com.mediconnect.apigateway.security.JwtValidator;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Filtro global del Gateway: se ejecuta en TODA peticion entrante antes
 * de que sea enrutada a un microservicio.
 *
 * Logica:
 *  1. Si la ruta esta en la lista blanca (login, registro, swagger,
 *     health) -> deja pasar sin exigir token.
 *  2. En caso contrario, exige el header "Authorization: Bearer <token>",
 *     valida su firma/expiracion, y si es valido, propaga la identidad
 *     del usuario (email y rol) como headers internos hacia el
 *     microservicio destino (X-User-Email, X-User-Role), para que este
 *     pueda usarlos sin tener que re-validar el JWT el mismo.
 *  3. Si el token falta, es invalido o expiro -> responde 401 y NUNCA
 *     reenvia la peticion al microservicio.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private final JwtValidator jwtValidator;

    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/v3/api-docs",
            "/swagger-ui",
            "/actuator/health",
            "/auth-service/v3/api-docs",
            "/patient-service/v3/api-docs",
            "/medical-service/v3/api-docs",
            "/emergency-service/v3/api-docs"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized(exchange, "Falta el header Authorization con un token Bearer");
        }

        String token = authHeader.substring(7);

        try {
            Claims claims = jwtValidator.validateAndExtractClaims(token);
            String email = claims.getSubject();
            String role = claims.get("role", String.class);

            // Se reconstruye la peticion agregando headers internos con la
            // identidad ya verificada, para que Patient/Medical Service
            // puedan usarla sin volver a decodificar el JWT.
            ServerHttpRequest mutatedRequest = request.mutate()
                    .header("X-User-Email", email)
                    .header("X-User-Role", role)
                    .build();

            return chain.filter(exchange.mutate().request(mutatedRequest).build());

        } catch (JwtException | IllegalArgumentException ex) {
            return unauthorized(exchange, "Token invalido o expirado");
        }
    }

    private boolean isPublicPath(String path) {
        return PUBLIC_PATHS.stream().anyMatch(path::startsWith);
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add("Content-Type", "application/json");
        byte[] bytes = ("{\"status\":401,\"message\":\"" + message + "\"}").getBytes();
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }

    @Override
    public int getOrder() {
        // Prioridad alta: debe ejecutarse antes que el enrutamiento.
        return -1;
    }
}
