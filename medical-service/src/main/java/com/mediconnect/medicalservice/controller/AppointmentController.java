package com.mediconnect.medicalservice.controller;

import com.mediconnect.medicalservice.dto.AppointmentDTO;
import com.mediconnect.medicalservice.entity.Appointment;
import com.mediconnect.medicalservice.entity.AppointmentStatus;
import com.mediconnect.medicalservice.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
@Tag(name = "Appointments", description = "Gestion de citas medicas y emision de eventos a Kafka")
public class AppointmentController {

    private final AppointmentService appointmentService;

    @GetMapping
    @Operation(summary = "Listar citas", description = "Retorna todas las citas medicas registradas.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Listado obtenido correctamente",
            content = @Content(schema = @Schema(implementation = Appointment.class))))
    public ResponseEntity<List<Appointment>> getAllAppointments() {
        return ResponseEntity.ok(appointmentService.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener cita por ID", description = "Retorna el detalle de una cita especifica.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Cita encontrada",
                    content = @Content(schema = @Schema(implementation = Appointment.class))),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada", content = @Content)
    })
    public ResponseEntity<Appointment> getAppointmentById(@PathVariable Long id) {
        return ResponseEntity.ok(appointmentService.findById(id));
    }

    @PostMapping
    @Operation(
            summary = "Crear cita medica",
            description = "Registra una nueva cita medica en PostgreSQL y publica de forma asincrona "
                    + "el evento 'appointment-created-event' en Apache Kafka para que otros servicios "
                    + "(notificaciones, modulo de emergencias) reaccionen sin bloquear esta transaccion."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Cita creada y evento publicado en Kafka",
                    content = @Content(schema = @Schema(implementation = Appointment.class))),
            @ApiResponse(responseCode = "400", description = "Datos invalidos", content = @Content)
    })
    public ResponseEntity<Appointment> createAppointment(@Valid @RequestBody AppointmentDTO appointmentDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.create(appointmentDTO));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Actualizar estado de la cita",
            description = "Cambia el estado de una cita (SCHEDULED, CONFIRMED, COMPLETED, CANCELLED).")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Estado actualizado",
                    content = @Content(schema = @Schema(implementation = Appointment.class))),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada", content = @Content)
    })
    public ResponseEntity<Appointment> updateStatus(
            @PathVariable Long id, @RequestParam AppointmentStatus status) {
        return ResponseEntity.ok(appointmentService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar cita", description = "Elimina una cita medica por su identificador.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Cita eliminada exitosamente", content = @Content),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada", content = @Content)
    })
    public ResponseEntity<Void> deleteAppointment(@PathVariable Long id) {
        appointmentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
