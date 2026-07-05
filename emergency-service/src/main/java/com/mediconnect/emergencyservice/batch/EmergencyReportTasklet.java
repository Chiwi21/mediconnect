package com.mediconnect.emergencyservice.batch;

import com.mediconnect.emergencyservice.entity.EmergencyEvent;
import com.mediconnect.emergencyservice.entity.IncidentReport;
import com.mediconnect.emergencyservice.entity.Severity;
import com.mediconnect.emergencyservice.repository.EmergencyEventRepository;
import com.mediconnect.emergencyservice.repository.IncidentReportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Segundo Step del Batch Job: un Tasklet (procesamiento de un solo paso,
 * a diferencia del chunk-oriented Step anterior) que agrega TODO el
 * historial de eventos en MongoDB y escribe un IncidentReport
 * consolidado. Esta es la "vista exacta" que caracteriza al Batch Layer,
 * en contraste con la vista aproximada e inmediata del Speed Layer.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmergencyReportTasklet implements Tasklet {

    private final EmergencyEventRepository emergencyEventRepository;
    private final IncidentReportRepository incidentReportRepository;

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        List<EmergencyEvent> allEvents = emergencyEventRepository.findAll();

        Map<Severity, Long> countBySeverity = allEvents.stream()
                .collect(Collectors.groupingBy(EmergencyEvent::getSeverity, Collectors.counting()));

        long criticalCount = countBySeverity.getOrDefault(Severity.CRITICAL, 0L);

        LocalDateTime periodStart = allEvents.stream()
                .map(EmergencyEvent::getReportedAt)
                .min(LocalDateTime::compareTo)
                .orElse(LocalDateTime.now());

        LocalDateTime periodEnd = LocalDateTime.now();

        IncidentReport report = IncidentReport.builder()
                .generatedAt(LocalDateTime.now())
                .periodStart(periodStart)
                .periodEnd(periodEnd)
                .totalEvents(allEvents.size())
                .countBySeverity(countBySeverity)
                .criticalEventsCount(criticalCount)
                .build();

        incidentReportRepository.save(report);

        log.info("Reporte de incidentes generado (Batch Layer): totalEvents={}, critical={}",
                allEvents.size(), criticalCount);

        return RepeatStatus.FINISHED;
    }
}
