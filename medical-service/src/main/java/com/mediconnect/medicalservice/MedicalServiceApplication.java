package com.mediconnect.medicalservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del microservicio Medical Service.
 * Gestiona medicos y citas medicas, y publica eventos de dominio en
 * Apache Kafka para desacoplar procesos posteriores (notificaciones,
 * modulo de emergencias, analitica, etc.).
 */
@SpringBootApplication
public class MedicalServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MedicalServiceApplication.class, args);
    }
}
