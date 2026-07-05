package com.mediconnect.emergencyservice.dto;

import com.mediconnect.emergencyservice.entity.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmergencyEventRequest {

    @NotNull(message = "El id del paciente es obligatorio")
    private Long patientId;

    @NotBlank(message = "La descripcion es obligatoria")
    private String description;

    @NotNull(message = "La severidad es obligatoria")
    private Severity severity;

    private Double latitude;
    private Double longitude;

    @NotBlank(message = "El canal de origen es obligatorio")
    private String sourceChannel;
}
