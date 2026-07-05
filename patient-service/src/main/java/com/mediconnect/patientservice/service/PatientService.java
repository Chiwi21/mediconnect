package com.mediconnect.patientservice.service;

import com.mediconnect.patientservice.dto.PatientDTO;
import com.mediconnect.patientservice.entity.Patient;
import com.mediconnect.patientservice.exception.ResourceNotFoundException;
import com.mediconnect.patientservice.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Logica de negocio del modulo de pacientes.
 * Se anota con @Cacheable pensando en una futura integracion con Redis
 * (ver Fase 4 - Estrategia de Cache) para las lecturas mas frecuentes.
 */
@Service
@RequiredArgsConstructor
public class PatientService {

    private final PatientRepository patientRepository;

    @Transactional(readOnly = true)
    public List<Patient> findAll() {
        return patientRepository.findAll();
    }

    @Cacheable(value = "patients", key = "#id")
    @Transactional(readOnly = true)
    public Patient findById(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Paciente no encontrado con id: " + id));
    }

    @Transactional
    public Patient create(PatientDTO dto) {
        Patient patient = Patient.builder()
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .documentNumber(dto.getDocumentNumber())
                .birthDate(dto.getBirthDate())
                .email(dto.getEmail())
                .phone(dto.getPhone())
                .bloodType(dto.getBloodType())
                .build();
        return patientRepository.save(patient);
    }

    @CacheEvict(value = "patients", key = "#id")
    @Transactional
    public Patient update(Long id, PatientDTO dto) {
        Patient existing = findById(id);
        existing.setFirstName(dto.getFirstName());
        existing.setLastName(dto.getLastName());
        existing.setDocumentNumber(dto.getDocumentNumber());
        existing.setBirthDate(dto.getBirthDate());
        existing.setEmail(dto.getEmail());
        existing.setPhone(dto.getPhone());
        existing.setBloodType(dto.getBloodType());
        return patientRepository.save(existing);
    }

    @CacheEvict(value = "patients", key = "#id")
    @Transactional
    public void delete(Long id) {
        if (!patientRepository.existsById(id)) {
            throw new ResourceNotFoundException("Paciente no encontrado con id: " + id);
        }
        patientRepository.deleteById(id);
    }
}
