package com.mediconnect.emergencyservice.service;

import com.mediconnect.emergencyservice.dto.EmergencyEventRequest;
import com.mediconnect.emergencyservice.event.EmergencyEventMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Punto de entrada de un evento de emergencia: recibe el reporte via REST
 * y lo publica en Kafka. Deliberadamente NO escribe directo en MongoDB
 * aqui - esa responsabilidad es de la topologia de Kafka Streams
 * (EmergencyStreamTopology), para que TODO evento pase primero por el
 * Speed Layer y quede sujeto a deteccion de patrones en tiempo real.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmergencyIngestService {

    private static final String TOPIC = "emergency-events";

    private final KafkaTemplate<String, EmergencyEventMessage> kafkaTemplate;

    public String submitEvent(EmergencyEventRequest request) {
        String eventId = UUID.randomUUID().toString();

        EmergencyEventMessage message = EmergencyEventMessage.builder()
                .eventId(eventId)
                .patientId(request.getPatientId())
                .description(request.getDescription())
                .severity(request.getSeverity())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .sourceChannel(request.getSourceChannel())
                .reportedAt(LocalDateTime.now())
                .build();

        kafkaTemplate.send(TOPIC, String.valueOf(request.getPatientId()), message)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Error publicando evento de emergencia eventId={}: {}", eventId, ex.getMessage());
                    } else {
                        log.info("Evento de emergencia publicado. eventId={}, severity={}, offset={}",
                                eventId, request.getSeverity(), result.getRecordMetadata().offset());
                    }
                });

        return eventId;
    }
}
