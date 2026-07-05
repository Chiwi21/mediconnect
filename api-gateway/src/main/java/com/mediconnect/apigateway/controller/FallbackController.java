package com.mediconnect.apigateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * Endpoint de respaldo al que el Gateway puede redirigir cuando un
 * microservicio destino no responde (util para circuit breakers o para
 * mostrar un mensaje claro en vez de un error crudo de conexion).
 */
@RestController
public class FallbackController {

    @GetMapping("/fallback")
    public ResponseEntity<Map<String, Object>> fallback() {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "timestamp", Instant.now().toString(),
                        "status", 503,
                        "message", "El servicio solicitado no esta disponible en este momento. Intenta nuevamente en unos segundos."
                ));
    }
}
