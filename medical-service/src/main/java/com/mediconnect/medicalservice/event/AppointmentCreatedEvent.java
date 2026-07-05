package com.mediconnect.medicalservice.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Payload del evento "appointment-created-event" publicado en Apache Kafka.
 * Consumido por servicios interesados: notificaciones, modulo de emergencias,
 * analitica, etc. Desacopla al Medical Service de sus consumidores (Fase 4
 * - Concurrencia y Latencia).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentCreatedEvent {

    private Long appointmentId;
    private Long patientId;
    private Long doctorId;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime scheduledAt;

    private String status;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime emittedAt;
}
