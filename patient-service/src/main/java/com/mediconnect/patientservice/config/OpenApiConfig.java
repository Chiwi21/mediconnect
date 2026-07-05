package com.mediconnect.patientservice.config;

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

/**
 * Configuracion centralizada de OpenAPI 3 para que el API Gateway
 * pueda agregar la documentacion de este microservicio en su Swagger UI
 * centralizado.
 */
@Configuration
public class OpenApiConfig {

    // Ver el comentario equivalente en auth-service/OpenApiConfig: se
    // declara el Gateway como servidor publico para que "Try it out"
    // funcione desde el navegador, en vez del hostname interno de Docker.
    @Value("${app.public-gateway-url:http://localhost:8080}")
    private String publicGatewayUrl;

    @Bean
    public OpenAPI patientServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MediConnect - Patient Service API")
                        .description("Microservicio encargado de la gestion de pacientes: "
                                + "registro, actualizacion, consulta e historial basico.")
                        .version("v1.0.0")
                        .contact(new Contact().name("Equipo MediConnect").email("dev@mediconnect.edu"))
                        .license(new License().name("Uso Academico").url("https://mediconnect.edu/license")))
                .servers(List.of(new Server().url(publicGatewayUrl).description("Via API Gateway (unico punto de entrada)")))
                // Declara el MISMO nombre de esquema ("bearerAuth") que
                // auth-service, medical-service y emergency-service. Con
                // esto, cuando Swagger UI agrega las 4 definiciones en un
                // solo selector, reconoce que comparten el mismo tipo de
                // autorizacion y el boton "Authorize" (llenado una sola
                // vez) aplica el token a las 4 al cambiar entre ellas.
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
