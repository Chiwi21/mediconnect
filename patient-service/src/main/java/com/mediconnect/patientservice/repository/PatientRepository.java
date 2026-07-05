package com.mediconnect.patientservice.repository;

import com.mediconnect.patientservice.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repositorio Spring Data JPA para la entidad Patient.
 * Spring Data genera las consultas derivadas apoyandose en los indices
 * definidos en la entidad (documentNumber, lastName).
 */
@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

    Optional<Patient> findByDocumentNumber(String documentNumber);

    boolean existsByDocumentNumber(String documentNumber);
}
