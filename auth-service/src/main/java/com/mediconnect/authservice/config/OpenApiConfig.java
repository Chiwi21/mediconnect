package com.mediconnect.authservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    // Se declara explicitamente el servidor publico (el Gateway) en vez
    // de dejar que springdoc infiera el hostname interno de Docker
    // (auth-service:8083), que no es alcanzable desde el navegador. Asi,
    // cuando el Gateway agrega esta documentacion en su Swagger UI
    // centralizado, el boton "Try it out" apunta correctamente a
    // localhost:8080 y no a un hostname interno inexistente para el cliente.
    @Value("${app.public-gateway-url:http://localhost:8080}")
    private String publicGatewayUrl;

    @Bean
    public OpenAPI authServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MediConnect - Auth Service API")
                        .description("Microservicio de autenticacion: registro, login y emision de JWT.")
                        .version("v1.0.0"))
                .servers(List.of(new Server().url(publicGatewayUrl).description("Via API Gateway (unico punto de entrada)")))
                // Mismo nombre de esquema ("bearerAuth") que los demas
                // microservicios, para que el boton "Authorize" (llenado
                // una vez en Swagger UI) aplique consistentemente al
                // cambiar entre las 4 definiciones agregadas.
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
