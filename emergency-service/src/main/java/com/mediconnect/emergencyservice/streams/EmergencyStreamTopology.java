package com.mediconnect.emergencyservice.streams;

import com.mediconnect.emergencyservice.entity.EmergencyEvent;
import com.mediconnect.emergencyservice.entity.Severity;
import com.mediconnect.emergencyservice.event.CriticalAlertMessage;
import com.mediconnect.emergencyservice.event.EmergencyEventMessage;
import com.mediconnect.emergencyservice.repository.EmergencyEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.*;
import org.springframework.kafka.support.serializer.JsonSerde;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * SPEED LAYER de la arquitectura Lambda.
 *
 * Topologia:
 *  1. Lee el topico "emergency-events" (cada emergencia reportada).
 *  2. Por cada evento: lo persiste inmediatamente en MongoDB (vista
 *     "cruda" disponible al instante para consultas por paciente) y
 *     filtra los de severidad CRITICAL.
 *  3. Agrupa los eventos CRITICAL por patientId en una ventana deslizante
 *     de 5 minutos (tumbling window) y cuenta cuantos ocurrieron.
 *  4. Si el conteo en la ventana es >= 2, emite una CriticalAlertMessage
 *     al topico "critical-alerts": esta es la senal de "algo esta pasando
 *     con este paciente ahora mismo", disponible en segundos, sin esperar
 *     al proceso batch nocturno.
 *
 * Esta vista es "aproximada" (poda estar sujeta a reprocesamiento o
 * pequenos ajustes de late-arriving data), a cambio de baja latencia -
 * la esencia del principio Speed Layer en Lambda Architecture.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmergencyStreamTopology {

    private static final String EMERGENCY_EVENTS_TOPIC = "emergency-events";
    private static final String CRITICAL_ALERTS_TOPIC = "critical-alerts";
    private static final long CRITICAL_THRESHOLD = 2;
    private static final Duration WINDOW_SIZE = Duration.ofMinutes(5);

    private final EmergencyEventRepository emergencyEventRepository;

    @org.springframework.context.annotation.Bean
    public KStream<String, EmergencyEventMessage> buildTopology(StreamsBuilder streamsBuilder) {

        JsonSerde<EmergencyEventMessage> eventSerde = new JsonSerde<>(EmergencyEventMessage.class);
        JsonSerde<CriticalAlertMessage> alertSerde = new JsonSerde<>(CriticalAlertMessage.class);

        KStream<String, EmergencyEventMessage> emergencyStream = streamsBuilder
                .stream(EMERGENCY_EVENTS_TOPIC, Consumed.with(Serdes.String(), eventSerde));

        // Paso 1: persistir cada evento crudo en MongoDB tan pronto llega
        // (side-effect deliberado dentro del stream; alimenta tanto las
        // consultas "en vivo" como, mas tarde, el Batch Layer).
        emergencyStream.foreach((key, message) -> persistRawEvent(message));

        // Paso 2: quedarnos solo con los eventos CRITICAL para el calculo
        // de alertas en tiempo real.
        KStream<String, EmergencyEventMessage> criticalStream = emergencyStream
                .filter((key, message) -> message.getSeverity() == Severity.CRITICAL);

        // Paso 3: re-keyear por patientId y contar ocurrencias en ventanas
        // de 5 minutos (tumbling window: ventanas fijas, no solapadas).
        KTable<Windowed<String>, Long> criticalCounts = criticalStream
                .selectKey((key, message) -> String.valueOf(message.getPatientId()))
                .groupByKey(Grouped.with(Serdes.String(), eventSerde))
                .windowedBy(TimeWindows.ofSizeWithNoGrace(WINDOW_SIZE))
                .count();

        // Paso 4: cuando el conteo en la ventana alcanza el umbral, emitir
        // una alerta critica al topico de salida.
        criticalCounts
                .toStream()
                .filter((windowedKey, count) -> count != null && count >= CRITICAL_THRESHOLD)
                .map((windowedKey, count) -> {
                    Long patientId = Long.valueOf(windowedKey.key());
                    CriticalAlertMessage alert = CriticalAlertMessage.builder()
                            .patientId(patientId)
                            .criticalEventCount(count)
                            .windowDescription("Ventana de " + WINDOW_SIZE.toMinutes() + " minutos")
                            .detectedAt(LocalDateTime.now())
                            .build();
                    log.warn("ALERTA CRITICA detectada (Speed Layer): paciente={}, eventos={}", patientId, count);
                    return KeyValue.pair(String.valueOf(patientId), alert);
                })
                .to(CRITICAL_ALERTS_TOPIC, Produced.with(Serdes.String(), alertSerde));

        // Se retorna el stream de entrada (ya con los side-effects/branches
        // enganchados arriba) para satisfacer el binding automatico de
        // Spring Kafka Streams, que registra cualquier KStream expuesto
        // como @Bean dentro de la topologia global.
        return emergencyStream;
    }

    private void persistRawEvent(EmergencyEventMessage message) {
        try {
            EmergencyEvent event = EmergencyEvent.builder()
                    .id(message.getEventId() != null ? message.getEventId() : UUID.randomUUID().toString())
                    .patientId(message.getPatientId())
                    .description(message.getDescription())
                    .severity(message.getSeverity())
                    .flaggedAsCritical(message.getSeverity() == Severity.CRITICAL)
                    .reportedAt(message.getReportedAt() != null ? message.getReportedAt() : LocalDateTime.now())
                    .latitude(message.getLatitude())
                    .longitude(message.getLongitude())
                    .sourceChannel(message.getSourceChannel())
                    .processedInBatch(false)
                    .build();

            emergencyEventRepository.save(event);
        } catch (Exception ex) {
            log.error("Error persistiendo evento de emergencia en MongoDB: {}", ex.getMessage(), ex);
        }
    }
}
