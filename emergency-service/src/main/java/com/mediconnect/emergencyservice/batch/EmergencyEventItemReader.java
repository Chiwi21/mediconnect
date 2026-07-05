package com.mediconnect.emergencyservice.batch;

import com.mediconnect.emergencyservice.entity.EmergencyEvent;
import com.mediconnect.emergencyservice.repository.EmergencyEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.List;

/**
 * ItemReader (fase READ de Spring Batch): trae de MongoDB todos los
 * eventos que aun no fueron incluidos en un reporte consolidado
 * (processedInBatch = false). Se cargan en memoria de una vez porque el
 * volumen esperado por corrida es modesto para un proyecto academico;
 * en un escenario de mayor escala se reemplazaria por un reader paginado.
 *
 * @StepScope es importante aqui: sin el, Spring crearia un UNICO bean
 * singleton reutilizado en cada ejecucion del job (disparado cada 5 min
 * por EmergencyBatchScheduler), y el estado mutable "eventIterator"
 * podria quedar en un estado inconsistente si dos ejecuciones llegaran a
 * solaparse. Con @StepScope, Spring instancia un reader nuevo (con su
 * propio iterador limpio) en cada ejecucion del Step.
 */
@Component
@StepScope
@RequiredArgsConstructor
public class EmergencyEventItemReader implements ItemReader<EmergencyEvent> {

    private final EmergencyEventRepository emergencyEventRepository;

    private Iterator<EmergencyEvent> eventIterator;

    @Override
    public EmergencyEvent read() {
        if (eventIterator == null) {
            List<EmergencyEvent> pending = emergencyEventRepository.findByProcessedInBatchFalse();
            eventIterator = pending.iterator();
        }

        if (eventIterator.hasNext()) {
            return eventIterator.next();
        }

        return null;
    }
}
