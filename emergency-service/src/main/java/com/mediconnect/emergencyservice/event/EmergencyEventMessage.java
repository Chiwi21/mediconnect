package com.mediconnect.emergencyservice.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.mediconnect.emergencyservice.entity.Severity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Payload publicado en el topico "emergency-events". Es el punto de
 * entrada tanto al Speed Layer (Kafka Streams lo consume en tiempo real)
 * como, indirectamente, al Batch Layer (el consumidor normal lo persiste
 * en MongoDB, de donde luego el batch job lee el historial).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmergencyEventMessage {

    private String eventId;
    private Long patientId;
    private String description;
    private Severity severity;
    private Double latitude;
    private Double longitude;
    private String sourceChannel;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime reportedAt;
}
