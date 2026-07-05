package com.mediconnect.emergencyservice.service;

import com.mediconnect.emergencyservice.entity.EmergencyEvent;
import com.mediconnect.emergencyservice.entity.IncidentReport;
import com.mediconnect.emergencyservice.repository.EmergencyEventRepository;
import com.mediconnect.emergencyservice.repository.IncidentReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Lecturas del "Serving Layer": expone tanto el historial crudo de
 * eventos (alimentado en tiempo real por el Speed Layer) como los
 * reportes consolidados generados periodicamente por el Batch Layer.
 */
@Service
@RequiredArgsConstructor
public class EmergencyQueryService {

    private final EmergencyEventRepository emergencyEventRepository;
    private final IncidentReportRepository incidentReportRepository;

    public List<EmergencyEvent> findAll() {
        return emergencyEventRepository.findAll();
    }

    public List<EmergencyEvent> findByPatientId(Long patientId) {
        return emergencyEventRepository.findByPatientIdOrderByReportedAtDesc(patientId);
    }

    public List<EmergencyEvent> findCriticalEvents() {
        return emergencyEventRepository.findByFlaggedAsCriticalTrue();
    }

    public List<IncidentReport> findAllReports() {
        return incidentReportRepository.findAll();
    }
}
