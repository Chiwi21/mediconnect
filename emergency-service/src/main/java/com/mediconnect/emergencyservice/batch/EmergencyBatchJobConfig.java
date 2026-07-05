package com.mediconnect.emergencyservice.batch;

import com.mediconnect.emergencyservice.entity.EmergencyEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Ensambla el Job del Batch Layer con dos Steps secuenciales:
 *
 *  1. "markProcessedEventsStep" (chunk-oriented, tamano de chunk=10):
 *     lee eventos pendientes -> marca processedInBatch=true -> escribe.
 *     El patron Reader/Processor/Writer es el idiomatico de Spring Batch
 *     para grandes volumenes, procesando en lotes pequenos en vez de
 *     cargar y commitear todo de una vez.
 *
 *  2. "generateReportStep" (tasklet): agrega TODO el historial y escribe
 *     el IncidentReport consolidado.
 *
 * Este Job se dispara periodicamente via EmergencyBatchScheduler.
 */
@Configuration
@RequiredArgsConstructor
public class EmergencyBatchJobConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final EmergencyEventItemReader itemReader;
    private final EmergencyEventItemProcessor itemProcessor;
    private final EmergencyEventItemWriter itemWriter;
    private final EmergencyReportTasklet reportTasklet;

    private static final int CHUNK_SIZE = 10;

    @Bean
    public Step markProcessedEventsStep() {
        return new StepBuilder("markProcessedEventsStep", jobRepository)
                .<EmergencyEvent, EmergencyEvent>chunk(CHUNK_SIZE, transactionManager)
                .reader(itemReader)
                .processor(itemProcessor)
                .writer(itemWriter)
                .build();
    }

    @Bean
    public Step generateReportStep() {
        return new StepBuilder("generateReportStep", jobRepository)
                .tasklet(reportTasklet, transactionManager)
                .build();
    }

    @Bean
    public Job incidentReportJob() {
        return new JobBuilder("incidentReportJob", jobRepository)
                .start(markProcessedEventsStep())
                .next(generateReportStep())
                .build();
    }
}
