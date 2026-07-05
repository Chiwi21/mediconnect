package com.mediconnect.medicalservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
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
    public OpenAPI medicalServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MediConnect - Medical Service API")
                        .description("Microservicio encargado de la gestion de medicos y citas medicas. "
                                + "Publica eventos de dominio en Apache Kafka.")
                        .version("v1.0.0")
                        .contact(new Contact().name("Equipo MediConnect").email("dev@mediconnect.edu"))
                        .license(new License().name("Uso Academico").url("https://mediconnect.edu/license")))
                .servers(List.of(new Server().url(publicGatewayUrl).description("Via API Gateway (unico punto de entrada)")))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
