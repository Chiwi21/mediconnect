package com.mediconnect.medicalservice.kafka;

import com.mediconnect.medicalservice.event.AppointmentCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Productor responsable de emitir el evento "appointment-created-event"
 * hacia el topico de Kafka cada vez que se agenda una nueva cita.
 * El envio es asincrono: no bloquea la respuesta HTTP ni la transaccion
 * de PostgreSQL (ver Fase 4 - Concurrencia y Latencia).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentEventProducer {

    private static final String TOPIC = "appointment-created-event";

    private final KafkaTemplate<String, AppointmentCreatedEvent> kafkaTemplate;

    public void publishAppointmentCreated(AppointmentCreatedEvent event) {
        kafkaTemplate.send(TOPIC, String.valueOf(event.getAppointmentId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Error al publicar appointment-created-event para appointmentId={}: {}",
                                event.getAppointmentId(), ex.getMessage());
                    } else {
                        log.info("Evento appointment-created-event publicado. appointmentId={}, offset={}",
                                event.getAppointmentId(), result.getRecordMetadata().offset());
                    }
                });
    }
}
