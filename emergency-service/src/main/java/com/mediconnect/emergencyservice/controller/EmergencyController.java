package com.mediconnect.emergencyservice.controller;

import com.mediconnect.emergencyservice.dto.EmergencyEventRequest;
import com.mediconnect.emergencyservice.entity.EmergencyEvent;
import com.mediconnect.emergencyservice.entity.IncidentReport;
import com.mediconnect.emergencyservice.service.EmergencyIngestService;
import com.mediconnect.emergencyservice.service.EmergencyQueryService;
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
import java.util.Map;

@RestController
@RequestMapping("/api/v1/emergencies")
@RequiredArgsConstructor
@Tag(name = "Emergencies", description = "Ingesta y consulta de eventos de emergencia (Arquitectura Lambda)")
public class EmergencyController {

    private final EmergencyIngestService ingestService;
    private final EmergencyQueryService queryService;

    @PostMapping
    @Operation(
            summary = "Reportar emergencia",
            description = "Publica el evento en Kafka (topico emergency-events). El Speed Layer (Kafka Streams) "
                    + "lo procesa en tiempo real: lo persiste en MongoDB y evalua si dispara una alerta critica. "
                    + "Esta llamada NO espera a que termine ese procesamiento (202 Accepted)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "202", description = "Evento aceptado y encolado para procesamiento"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos", content = @Content)
    })
    public ResponseEntity<Map<String, String>> reportEmergency(@Valid @RequestBody EmergencyEventRequest request) {
        String eventId = ingestService.submitEvent(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of("eventId", eventId, "status", "QUEUED"));
    }

    @GetMapping
    @Operation(summary = "Listar todos los eventos", description = "Retorna el historial completo de eventos de emergencia.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Listado obtenido correctamente",
            content = @Content(schema = @Schema(implementation = EmergencyEvent.class))))
    public ResponseEntity<List<EmergencyEvent>> getAll() {
        return ResponseEntity.ok(queryService.findAll());
    }

    @GetMapping("/patient/{patientId}")
    @Operation(summary = "Historial de un paciente", description = "Retorna las emergencias de un paciente, ordenadas de mas reciente a mas antigua.")
    public ResponseEntity<List<EmergencyEvent>> getByPatient(@PathVariable Long patientId) {
        return ResponseEntity.ok(queryService.findByPatientId(patientId));
    }

    @GetMapping("/critical")
    @Operation(summary = "Eventos criticos", description = "Retorna unicamente los eventos marcados como criticos por el Speed Layer.")
    public ResponseEntity<List<EmergencyEvent>> getCritical() {
        return ResponseEntity.ok(queryService.findCriticalEvents());
    }

    @GetMapping("/reports")
    @Operation(summary = "Reportes consolidados", description = "Retorna los reportes generados periodicamente por el Batch Layer (Spring Batch).")
    public ResponseEntity<List<IncidentReport>> getReports() {
        return ResponseEntity.ok(queryService.findAllReports());
    }
}
