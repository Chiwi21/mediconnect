package com.mediconnect.authservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del Auth Service. Responsable de registrar usuarios,
 * autenticarlos y emitir JSON Web Tokens (JWT) que el API Gateway valida
 * en cada peticion antes de enrutarla a los microservicios de negocio.
 */
@SpringBootApplication
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
