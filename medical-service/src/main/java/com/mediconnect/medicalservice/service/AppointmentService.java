package com.mediconnect.medicalservice.service;

import com.mediconnect.medicalservice.dto.AppointmentDTO;
import com.mediconnect.medicalservice.entity.Appointment;
import com.mediconnect.medicalservice.entity.AppointmentStatus;
import com.mediconnect.medicalservice.event.AppointmentCreatedEvent;
import com.mediconnect.medicalservice.exception.ResourceNotFoundException;
import com.mediconnect.medicalservice.kafka.AppointmentEventProducer;
import com.mediconnect.medicalservice.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Logica de negocio de citas medicas. Al crear una cita, primero se
 * persiste en PostgreSQL de forma transaccional y luego se publica el
 * evento de dominio en Kafka, evitando bloquear la base de datos con
 * procesos externos (notificaciones, emergencias, etc.).
 */
@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final AppointmentEventProducer appointmentEventProducer;

    @Transactional(readOnly = true)
    public List<Appointment> findAll() {
        return appointmentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Appointment findById(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cita no encontrada con id: " + id));
    }

    @Transactional
    public Appointment create(AppointmentDTO dto) {
        Appointment appointment = Appointment.builder()
                .patientId(dto.getPatientId())
                .doctorId(dto.getDoctorId())
                .scheduledAt(dto.getScheduledAt())
                .status(AppointmentStatus.SCHEDULED)
                .reason(dto.getReason())
                .build();

        Appointment saved = appointmentRepository.save(appointment);

        // Publicacion asincrona del evento tras el commit logico de la cita.
        AppointmentCreatedEvent event = AppointmentCreatedEvent.builder()
                .appointmentId(saved.getId())
                .patientId(saved.getPatientId())
                .doctorId(saved.getDoctorId())
                .scheduledAt(saved.getScheduledAt())
                .status(saved.getStatus().name())
                .emittedAt(LocalDateTime.now())
                .build();
        appointmentEventProducer.publishAppointmentCreated(event);

        return saved;
    }

    @Transactional
    public Appointment updateStatus(Long id, AppointmentStatus status) {
        Appointment appointment = findById(id);
        appointment.setStatus(status);
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public void delete(Long id) {
        if (!appointmentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Cita no encontrada con id: " + id);
        }
        appointmentRepository.deleteById(id);
    }
}
