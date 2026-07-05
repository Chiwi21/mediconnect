package com.mediconnect.medicalservice.service;

import com.mediconnect.medicalservice.dto.AppointmentDTO;
import com.mediconnect.medicalservice.entity.Appointment;
import com.mediconnect.medicalservice.entity.AppointmentStatus;
import com.mediconnect.medicalservice.event.AppointmentCreatedEvent;
import com.mediconnect.medicalservice.exception.ResourceNotFoundException;
import com.mediconnect.medicalservice.kafka.AppointmentEventProducer;
import com.mediconnect.medicalservice.repository.AppointmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Test unitario de AppointmentService, con AppointmentRepository y
 * AppointmentEventProducer mockeados (Mockito) - no requiere PostgreSQL
 * ni Kafka reales corriendo. Verifica en particular que crear una cita
 * SIEMPRE dispare exactamente una publicacion del evento de dominio
 * appointment-created-event, el comportamiento central de la
 * integracion con el gestor de colas.
 */
@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private AppointmentEventProducer appointmentEventProducer;

    @InjectMocks
    private AppointmentService appointmentService;

    @Test
    void deberiaCrearLaCitaYPublicarElEventoExactamenteUnaVez() {
        AppointmentDTO dto = AppointmentDTO.builder()
                .patientId(1L)
                .doctorId(1L)
                .scheduledAt(LocalDateTime.now().plusDays(1))
                .reason("Control general")
                .build();

        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment a = invocation.getArgument(0);
            a.setId(10L);
            return a;
        });

        Appointment result = appointmentService.create(dto);

        assertEquals(10L, result.getId());
        assertEquals(AppointmentStatus.SCHEDULED, result.getStatus());

        // Verifica que el evento se publico UNA sola vez, con los datos
        // correctos de la cita recien creada.
        ArgumentCaptor<AppointmentCreatedEvent> eventCaptor = ArgumentCaptor.forClass(AppointmentCreatedEvent.class);
        verify(appointmentEventProducer, times(1)).publishAppointmentCreated(eventCaptor.capture());

        AppointmentCreatedEvent publishedEvent = eventCaptor.getValue();
        assertEquals(10L, publishedEvent.getAppointmentId());
        assertEquals(1L, publishedEvent.getPatientId());
        assertEquals("SCHEDULED", publishedEvent.getStatus());
    }

    @Test
    void deberiaLanzarExcepcionSiLaCitaNoExiste() {
        when(appointmentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> appointmentService.findById(99L));
    }

    @Test
    void deberiaActualizarElEstadoSinPublicarEventoAdicional() {
        Appointment existing = Appointment.builder()
                .id(5L)
                .patientId(1L)
                .doctorId(1L)
                .status(AppointmentStatus.SCHEDULED)
                .build();

        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Appointment updated = appointmentService.updateStatus(5L, AppointmentStatus.CONFIRMED);

        assertEquals(AppointmentStatus.CONFIRMED, updated.getStatus());
        // updateStatus no publica eventos nuevos en el diseño actual;
        // confirma que no se llame al productor en este flujo.
        verify(appointmentEventProducer, never()).publishAppointmentCreated(any());
    }
}
