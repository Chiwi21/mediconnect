package com.mediconnect.emergencyservice.batch;

import com.mediconnect.emergencyservice.entity.EmergencyEvent;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

/**
 * ItemProcessor (fase PROCESS de Spring Batch): por cada evento leido,
 * lo marca como incluido en el batch. La entidad resultante es la que
 * el Writer luego persiste de vuelta en MongoDB.
 */
@Component
public class EmergencyEventItemProcessor implements ItemProcessor<EmergencyEvent, EmergencyEvent> {

    @Override
    public EmergencyEvent process(EmergencyEvent event) {
        event.setProcessedInBatch(true);
        return event;
    }
}
