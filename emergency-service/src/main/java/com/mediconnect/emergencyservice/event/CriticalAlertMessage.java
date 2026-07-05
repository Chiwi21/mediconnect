package com.mediconnect.emergencyservice.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Payload publicado por el Speed Layer (Kafka Streams) en el topico
 * "critical-alerts" cuando detecta un patron de riesgo (ej. multiples
 * eventos CRITICAL para el mismo paciente en una ventana de tiempo
 * corta). Consumido, por ejemplo, por un servicio de notificaciones
 * push para alertar a personal medico de guardia.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CriticalAlertMessage {

    private Long patientId;
    private long criticalEventCount;
    private String windowDescription;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime detectedAt;
}
