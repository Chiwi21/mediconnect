package com.mediconnect.emergencyservice.repository;

import com.mediconnect.emergencyservice.entity.EmergencyEvent;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EmergencyEventRepository extends MongoRepository<EmergencyEvent, String> {

    List<EmergencyEvent> findByPatientIdOrderByReportedAtDesc(Long patientId);

    List<EmergencyEvent> findByReportedAtBetween(LocalDateTime start, LocalDateTime end);

    List<EmergencyEvent> findByProcessedInBatchFalse();

    List<EmergencyEvent> findByFlaggedAsCriticalTrue();
}
