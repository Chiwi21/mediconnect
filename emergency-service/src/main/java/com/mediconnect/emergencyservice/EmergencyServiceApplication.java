package com.mediconnect.emergencyservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Punto de entrada del Emergency Service.
 *
 * Implementa una Arquitectura Lambda simplificada para el procesamiento
 * de eventos de emergencia:
 *
 *  - SPEED LAYER (tiempo real): Kafka Streams procesa el topico
 *    "emergency-events" al vuelo, calculando alertas inmediatas (ej.
 *    "3+ emergencias criticas en los ultimos 5 minutos") sin esperar a
 *    que termine ningun proceso batch. Baja latencia, vista aproximada.
 *
 *  - BATCH LAYER (procesamiento por lotes): Spring Batch corre
 *    periodicamente (via @Scheduled) sobre el historial completo
 *    almacenado en MongoDB, generando reportes de incidentes exactos y
 *    consolidados. Alta latencia, vista exacta y completa.
 *
 *  - SERVING LAYER: MongoDB actua como almacen unificado que ambas capas
 *    alimentan; los endpoints REST leen de alli para servir tanto las
 *    vistas rapidas (speed) como los reportes agregados (batch).
 */
@SpringBootApplication
@EnableScheduling
public class EmergencyServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EmergencyServiceApplication.class, args);
    }
}
