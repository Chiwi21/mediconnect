package com.mediconnect.emergencyservice.batch;

import com.mediconnect.emergencyservice.entity.EmergencyEvent;
import com.mediconnect.emergencyservice.entity.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

class EmergencyEventItemProcessorTest {

    private final EmergencyEventItemProcessor processor = new EmergencyEventItemProcessor();

    @Test
    void deberiaMarcarElEventoComoProcesadoEnBatch() {
        EmergencyEvent event = EmergencyEvent.builder()
                .id("evt-1")
                .patientId(1L)
                .severity(Severity.HIGH)
                .reportedAt(LocalDateTime.now())
                .processedInBatch(false)
                .build();

        EmergencyEvent result = processor.process(event);

        assertTrue(result.isProcessedInBatch());
        // El processor no debe alterar otros campos del evento.
        assertEquals("evt-1", result.getId());
        assertEquals(Severity.HIGH, result.getSeverity());
    }
}
