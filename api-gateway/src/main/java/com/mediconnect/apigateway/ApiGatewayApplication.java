package com.mediconnect.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del API Gateway. Unico punto de acceso externo a la
 * plataforma MediConnect: enruta peticiones hacia los microservicios de
 * negocio, valida JWT en las rutas protegidas, y balancea carga entre
 * instancias replicadas de cada servicio.
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
