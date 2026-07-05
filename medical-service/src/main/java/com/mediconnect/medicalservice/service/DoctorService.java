package com.mediconnect.medicalservice.service;

import com.mediconnect.medicalservice.dto.DoctorDTO;
import com.mediconnect.medicalservice.entity.Doctor;
import com.mediconnect.medicalservice.exception.ResourceNotFoundException;
import com.mediconnect.medicalservice.repository.DoctorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorService {

    private final DoctorRepository doctorRepository;

    @Transactional(readOnly = true)
    public List<Doctor> findAll() {
        return doctorRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Doctor findById(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medico no encontrado con id: " + id));
    }

    @Transactional
    public Doctor create(DoctorDTO dto) {
        Doctor doctor = Doctor.builder()
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .licenseNumber(dto.getLicenseNumber())
                .specialty(dto.getSpecialty())
                .phone(dto.getPhone())
                .active(true)
                .build();
        return doctorRepository.save(doctor);
    }

    @Transactional
    public Doctor update(Long id, DoctorDTO dto) {
        Doctor existing = findById(id);
        existing.setFirstName(dto.getFirstName());
        existing.setLastName(dto.getLastName());
        existing.setLicenseNumber(dto.getLicenseNumber());
        existing.setSpecialty(dto.getSpecialty());
        existing.setPhone(dto.getPhone());
        return doctorRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        if (!doctorRepository.existsById(id)) {
            throw new ResourceNotFoundException("Medico no encontrado con id: " + id);
        }
        doctorRepository.deleteById(id);
    }
}
