package com.mediconnect.emergencyservice.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * Documento MongoDB que representa un evento de emergencia reportado.
 * MongoDB se eligio para este dominio (en lugar de PostgreSQL) porque:
 *  - El volumen de escritura puede llegar en rafagas impredecibles.
 *  - La estructura del evento puede variar segun el canal de origen
 *    (app movil, boton de panico, sensor IoT, llamada telefonica) sin
 *    requerir migraciones de esquema.
 *  - Se beneficia de sharding horizontal nativo si el volumen crece.
 *
 * El indice compuesto (patientId, reportedAt) acelera la consulta mas
 * frecuente: "historial de emergencias de un paciente, mas recientes
 * primero" (ver Fase 4 - Indexacion).
 */
@Document(collection = "emergency_events")
@CompoundIndex(name = "idx_patient_reportedAt", def = "{'patientId': 1, 'reportedAt': -1}")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmergencyEvent {

    @Id
    private String id;

    @Indexed
    private Long patientId;

    private String description;

    private Severity severity;

    /** Estado calculado por el Speed Layer (Kafka Streams). */
    private boolean flaggedAsCritical;

    @Indexed
    private LocalDateTime reportedAt;

    /** Coordenadas opcionales, si el canal de origen las provee (ej. app movil). */
    private Double latitude;
    private Double longitude;

    private String sourceChannel; // ej: "MOBILE_APP", "PANIC_BUTTON", "IOT_SENSOR", "PHONE_CALL"

    /** Marcado por el Batch Layer una vez que fue incluido en un reporte consolidado. */
    private boolean processedInBatch;
}
