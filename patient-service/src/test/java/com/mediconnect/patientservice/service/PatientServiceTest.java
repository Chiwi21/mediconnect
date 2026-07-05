package com.mediconnect.patientservice.service;

import com.mediconnect.patientservice.dto.PatientDTO;
import com.mediconnect.patientservice.entity.Patient;
import com.mediconnect.patientservice.exception.ResourceNotFoundException;
import com.mediconnect.patientservice.repository.PatientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Test unitario de la logica de negocio de PatientService, con
 * PatientRepository mockeado (Mockito) - no requiere PostgreSQL real ni
 * levantar el contexto completo de Spring, por lo que corre rapido y de
 * forma confiable en el pipeline de CI (GitHub Actions), sin necesitar
 * infraestructura de base de datos disponible en el runner.
 */
@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @InjectMocks
    private PatientService patientService;

    @Test
    void deberiaLanzarExcepcionSiElPacienteNoExiste() {
        when(patientRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> patientService.findById(99L));
    }

    @Test
    void deberiaRetornarElPacienteSiExiste() {
        Patient patient = Patient.builder()
                .id(1L)
                .firstName("Ana")
                .lastName("Torres")
                .documentNumber("1712345678")
                .birthDate(LocalDate.of(1990, 5, 14))
                .build();

        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));

        Patient result = patientService.findById(1L);

        assertEquals("Ana", result.getFirstName());
        assertEquals("1712345678", result.getDocumentNumber());
    }

    @Test
    void deberiaCrearUnPacienteAPartirDelDTO() {
        PatientDTO dto = PatientDTO.builder()
                .firstName("Luis")
                .lastName("Pérez")
                .documentNumber("0987654321")
                .birthDate(LocalDate.of(1985, 3, 20))
                .email("luis.perez@example.com")
                .bloodType("A+")
                .build();

        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> {
            Patient p = invocation.getArgument(0);
            p.setId(3L);
            return p;
        });

        Patient created = patientService.create(dto);

        assertEquals(3L, created.getId());
        assertEquals("Luis", created.getFirstName());
        verify(patientRepository, times(1)).save(any(Patient.class));
    }

    @Test
    void deberiaLanzarExcepcionAlEliminarUnPacienteInexistente() {
        when(patientRepository.existsById(42L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> patientService.delete(42L));
        verify(patientRepository, never()).deleteById(any());
    }
}
