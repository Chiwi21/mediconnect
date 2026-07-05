package com.mediconnect.emergencyservice.batch;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Dispara el Job del Batch Layer cada 5 minutos (configurable). Cada
 * ejecucion recibe un parametro "runId" unico (timestamp), requisito de
 * Spring Batch para permitir relanzar el mismo Job multiples veces: sin
 * un parametro que cambie, Spring Batch consideraria que ya se ejecuto
 * exitosamente antes y rechazaria el nuevo lanzamiento.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmergencyBatchScheduler {

    private final JobLauncher jobLauncher;
    private final Job incidentReportJob;

    // Cada 5 minutos. En un escenario real esto tipicamente corre menos
    // frecuente (ej. cada hora o una vez al dia); se deja corto aqui para
    // que sea facil de demostrar y probar.
    @Scheduled(fixedRateString = "${batch.incident-report.fixed-rate-ms:300000}")
    public void runIncidentReportJob() {
        try {
            var jobParameters = new JobParametersBuilder()
                    .addLong("runId", System.currentTimeMillis())
                    .toJobParameters();

            jobLauncher.run(incidentReportJob, jobParameters);
        } catch (Exception ex) {
            log.error("Error ejecutando incidentReportJob: {}", ex.getMessage(), ex);
        }
    }
}
