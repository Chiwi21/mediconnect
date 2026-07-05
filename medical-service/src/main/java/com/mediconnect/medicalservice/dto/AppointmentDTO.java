package com.mediconnect.medicalservice.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.mediconnect.medicalservice.entity.AppointmentStatus;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentDTO {

    private Long id;

    @NotNull(message = "El id del paciente es obligatorio")
    private Long patientId;

    @NotNull(message = "El id del medico es obligatorio")
    private Long doctorId;

    @NotNull(message = "La fecha de la cita es obligatoria")
    @Future(message = "La cita debe programarse en una fecha futura")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime scheduledAt;

    private AppointmentStatus status;

    private String reason;
}
