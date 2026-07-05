package com.mediconnect.lambda.model;

/**
 * Respuesta de la funcion: confirma que la notificacion fue "enviada"
 * (simulada) y con que canal/prioridad se trato.
 */
public class NotificationResult {

    private String status;
    private Long patientId;
    private String channel;
    private String priority;
    private String message;

    public NotificationResult() {
    }

    public NotificationResult(String status, Long patientId, String channel, String priority, String message) {
        this.status = status;
        this.patientId = patientId;
        this.channel = channel;
        this.priority = priority;
        this.message = message;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
