package com.mediconnect.patientservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entidad JPA que representa a un paciente dentro de PostgreSQL.
 * El indice sobre "documentNumber" acelera la busqueda por identificacion,
 * operacion mas frecuente en el modulo (ver Fase 4 - Indexacion).
 */
@Entity
@Table(
        name = "patients",
        indexes = {
                @Index(name = "idx_patient_document", columnList = "documentNumber", unique = true),
                @Index(name = "idx_patient_lastname", columnList = "lastName")
        }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, length = 100)
    private String firstName;

    @NotBlank
    @Column(nullable = false, length = 100)
    private String lastName;

    @NotBlank
    @Column(nullable = false, unique = true, length = 20)
    private String documentNumber;

    @Past
    @Column(nullable = false)
    private LocalDate birthDate;

    @Email
    @Column(length = 150)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(length = 5)
    private String bloodType;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
