package com.mediconnect.medicalservice.controller;

import com.mediconnect.medicalservice.dto.DoctorDTO;
import com.mediconnect.medicalservice.entity.Doctor;
import com.mediconnect.medicalservice.service.DoctorService;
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
@RequestMapping("/api/v1/doctors")
@RequiredArgsConstructor
@Tag(name = "Doctors", description = "Operaciones CRUD sobre el recurso Medico")
public class DoctorController {

    private final DoctorService doctorService;

    @GetMapping
    @Operation(summary = "Listar medicos", description = "Retorna todos los medicos registrados.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Listado obtenido correctamente",
            content = @Content(schema = @Schema(implementation = Doctor.class))))
    public ResponseEntity<List<Doctor>> getAllDoctors() {
        return ResponseEntity.ok(doctorService.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener medico por ID", description = "Retorna el detalle de un medico especifico.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Medico encontrado",
                    content = @Content(schema = @Schema(implementation = Doctor.class))),
            @ApiResponse(responseCode = "404", description = "Medico no encontrado", content = @Content)
    })
    public ResponseEntity<Doctor> getDoctorById(@PathVariable Long id) {
        return ResponseEntity.ok(doctorService.findById(id));
    }

    @PostMapping
    @Operation(summary = "Crear medico", description = "Registra un nuevo medico en el sistema.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Medico creado exitosamente",
                    content = @Content(schema = @Schema(implementation = Doctor.class))),
            @ApiResponse(responseCode = "400", description = "Datos invalidos", content = @Content)
    })
    public ResponseEntity<Doctor> createDoctor(@Valid @RequestBody DoctorDTO doctorDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(doctorService.create(doctorDTO));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar medico", description = "Actualiza los datos de un medico existente.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Medico actualizado",
                    content = @Content(schema = @Schema(implementation = Doctor.class))),
            @ApiResponse(responseCode = "404", description = "Medico no encontrado", content = @Content)
    })
    public ResponseEntity<Doctor> updateDoctor(@PathVariable Long id, @Valid @RequestBody DoctorDTO doctorDTO) {
        return ResponseEntity.ok(doctorService.update(id, doctorDTO));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar medico", description = "Elimina un medico por su identificador.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Medico eliminado exitosamente", content = @Content),
            @ApiResponse(responseCode = "404", description = "Medico no encontrado", content = @Content)
    })
    public ResponseEntity<Void> deleteDoctor(@PathVariable Long id) {
        doctorService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
