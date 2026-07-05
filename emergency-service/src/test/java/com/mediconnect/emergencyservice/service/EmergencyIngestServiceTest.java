package com.mediconnect.emergencyservice.service;

import com.mediconnect.emergencyservice.dto.EmergencyEventRequest;
import com.mediconnect.emergencyservice.entity.Severity;
import com.mediconnect.emergencyservice.event.EmergencyEventMessage;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitario de EmergencyIngestService, con KafkaTemplate mockeado -
 * no requiere un broker Kafka real corriendo. Verifica que el evento se
 * publique en el topico correcto ("emergency-events"), con la clave de
 * particion correcta (patientId, para que todos los eventos del mismo
 * paciente vayan a la misma particion y Kafka Streams pueda agruparlos
 * por ventana de forma consistente).
 */
@ExtendWith(MockitoExtension.class)
class EmergencyIngestServiceTest {

    @Mock
    private KafkaTemplate<String, EmergencyEventMessage> kafkaTemplate;

    @Test
    void deberiaPublicarElEventoEnElTopicoCorrectoConLaClaveDeParticionCorrecta() {
        // KafkaTemplate.send() retorna CompletableFuture<SendResult<K, V>>;
        // se simula un envio exitoso con metadata minima valida.
        RecordMetadata metadata = new RecordMetadata(new TopicPartition("emergency-events", 0), 0, 0, 0, 0, 0);
        ProducerRecord<String, EmergencyEventMessage> producerRecord =
                new ProducerRecord<>("emergency-events", "1", null);
        SendResult<String, EmergencyEventMessage> sendResult = new SendResult<>(producerRecord, metadata);
        CompletableFuture<SendResult<String, EmergencyEventMessage>> future =
                CompletableFuture.completedFuture(sendResult);

        when(kafkaTemplate.send(eq("emergency-events"), eq("1"), any(EmergencyEventMessage.class)))
                .thenReturn(future);

        EmergencyIngestService ingestService = new EmergencyIngestService(kafkaTemplate);

        EmergencyEventRequest request = EmergencyEventRequest.builder()
                .patientId(1L)
                .description("Dolor toracico intenso")
                .severity(Severity.CRITICAL)
                .sourceChannel("MOBILE_APP")
                .build();

        String eventId = ingestService.submitEvent(request);

        assertNotNull(eventId);

        ArgumentCaptor<EmergencyEventMessage> messageCaptor = ArgumentCaptor.forClass(EmergencyEventMessage.class);
        verify(kafkaTemplate).send(eq("emergency-events"), eq("1"), messageCaptor.capture());

        EmergencyEventMessage publishedMessage = messageCaptor.getValue();
        assertEquals(1L, publishedMessage.getPatientId());
        assertEquals(Severity.CRITICAL, publishedMessage.getSeverity());
        assertEquals(eventId, publishedMessage.getEventId());
    }
}
