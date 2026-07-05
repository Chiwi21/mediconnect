package com.mediconnect.medicalservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entidad que representa una cita medica. El campo patientId referencia
 * al Patient Service (no hay FK fisica entre microservicios, se respeta
 * el principio de "database per service").
 */
@Entity
@Table(
        name = "appointments",
        indexes = {
                @Index(name = "idx_appointment_patient", columnList = "patientId"),
                @Index(name = "idx_appointment_doctor", columnList = "doctorId"),
                @Index(name = "idx_appointment_date", columnList = "scheduledAt")
        }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long patientId;

    @Column(nullable = false)
    private Long doctorId;

    @Column(nullable = false)
    private LocalDateTime scheduledAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AppointmentStatus status;

    @Column(length = 500)
    private String reason;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = AppointmentStatus.SCHEDULED;
        }
    }
}
