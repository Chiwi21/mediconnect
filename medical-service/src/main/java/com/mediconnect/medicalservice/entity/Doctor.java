package com.mediconnect.medicalservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "doctors",
        indexes = {
                @Index(name = "idx_doctor_license", columnList = "licenseNumber", unique = true),
                @Index(name = "idx_doctor_specialty", columnList = "specialty")
        }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Doctor {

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
    @Column(nullable = false, unique = true, length = 30)
    private String licenseNumber;

    @NotBlank
    @Column(nullable = false, length = 80)
    private String specialty;

    @Column(length = 20)
    private String phone;

    @Column(nullable = false)
    private boolean active;
}
