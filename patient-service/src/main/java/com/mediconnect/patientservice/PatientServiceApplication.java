package com.mediconnect.patientservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del microservicio Patient Service.
 * Responsable del ciclo de vida y datos clinicos basicos de los pacientes
 * dentro de la plataforma MediConnect.
 */
@SpringBootApplication
public class PatientServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PatientServiceApplication.class, args);
    }
}
