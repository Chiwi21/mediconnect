package com.mediconnect.emergencyservice.batch;

import com.mediconnect.emergencyservice.entity.EmergencyEvent;
import com.mediconnect.emergencyservice.repository.EmergencyEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * ItemWriter (fase WRITE de Spring Batch): persiste de vuelta en MongoDB
 * el chunk de eventos ya marcados como processedInBatch=true, para que
 * la proxima corrida del job no los vuelva a tomar.
 *
 * El calculo de estadisticas agregadas (para el IncidentReport final) se
 * hace aparte, en EmergencyReportTasklet, releyendo desde MongoDB una vez
 * que este Step termina - separacion simple y explicita entre "marcar
 * como procesado" (Step 1) y "agregar y reportar" (Step 2).
 */
@Component
@RequiredArgsConstructor
public class EmergencyEventItemWriter implements ItemWriter<EmergencyEvent> {

    private final EmergencyEventRepository emergencyEventRepository;

    @Override
    public void write(Chunk<? extends EmergencyEvent> chunk) {
        List<? extends EmergencyEvent> items = chunk.getItems();
        emergencyEventRepository.saveAll(items);
    }
}
