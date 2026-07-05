package com.mediconnect.lambda.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Espejo de com.mediconnect.emergencyservice.event.CriticalAlertMessage
 * (Emergency Service, Speed Layer). Este es el payload que la Lambda
 * recibe: o bien invocada directamente con este JSON como "event" (prueba
 * manual via CLI), o consumido desde el topico Kafka "critical-alerts"
 * por el runner puente (ver KafkaAlertBridge).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class CriticalAlertEvent {

    private Long patientId;
    private long criticalEventCount;
    private String windowDescription;
    private String detectedAt; // string ISO, evita depender de un modulo Jackson JSR310 en tiempo de invocacion

    public CriticalAlertEvent() {
    }

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public long getCriticalEventCount() {
        return criticalEventCount;
    }

    public void setCriticalEventCount(long criticalEventCount) {
        this.criticalEventCount = criticalEventCount;
    }

    public String getWindowDescription() {
        return windowDescription;
    }

    public void setWindowDescription(String windowDescription) {
        this.windowDescription = windowDescription;
    }

    public String getDetectedAt() {
        return detectedAt;
    }

    public void setDetectedAt(String detectedAt) {
        this.detectedAt = detectedAt;
    }
}
