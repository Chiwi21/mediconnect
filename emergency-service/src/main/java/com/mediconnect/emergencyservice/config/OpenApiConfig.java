package com.mediconnect.emergencyservice.config;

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

    @Value("${app.public-gateway-url:http://localhost:8080}")
    private String publicGatewayUrl;

    @Bean
    public OpenAPI emergencyServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MediConnect - Emergency Service API")
                        .description("Modulo de emergencias con Arquitectura Lambda: Speed Layer (Kafka Streams) "
                                + "+ Batch Layer (Spring Batch), sobre MongoDB.")
                        .version("v1.0.0"))
                .servers(List.of(new Server().url(publicGatewayUrl).description("Via API Gateway (unico punto de entrada)")))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
