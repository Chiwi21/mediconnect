package com.mediconnect.emergencyservice.repository;

import com.mediconnect.emergencyservice.entity.IncidentReport;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IncidentReportRepository extends MongoRepository<IncidentReport, String> {
}
