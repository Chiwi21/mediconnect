package com.mediconnect.emergencyservice.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Resultado consolidado que el Batch Layer (Spring Batch) escribe
 * periodicamente, agregando el historial completo de EmergencyEvent en
 * metricas exactas (a diferencia del Speed Layer, que da una vista
 * aproximada e inmediata).
 */
@Document(collection = "incident_reports")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncidentReport {

    @Id
    private String id;

    private LocalDateTime generatedAt;

    private LocalDateTime periodStart;
    private LocalDateTime periodEnd;

    private long totalEvents;

    // Spring Data MongoDB serializa las claves de tipo enum como String
    // (Severity.name()) de forma nativa al persistir en BSON, y las
    // reconstruye al leer - no requiere un converter custom, a diferencia
    // de JPA/Hibernate con bases relacionales.
    private Map<Severity, Long> countBySeverity;

    private long criticalEventsCount;
}
