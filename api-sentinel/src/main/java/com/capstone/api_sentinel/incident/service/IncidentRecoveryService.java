
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.alert.entity.AlertType;
import com.capstone.api_sentinel.alert.service.AlertService;
import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.incident.entity.IncidentStatus;
import com.capstone.api_sentinel.incident.entity.IncidentType;
import com.capstone.api_sentinel.incident.repository.IncidentRepository;
import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class IncidentRecoveryService {

    private final IncidentRepository incidentRepository;
    private final MonitoringResultRepository monitoringResultRepository;
    private final RecoveryDetectionPolicy recoveryDetectionPolicy;
    private final AlertService alertService;

    public IncidentRecoveryService(
            IncidentRepository incidentRepository,
            MonitoringResultRepository monitoringResultRepository,
            RecoveryDetectionPolicy recoveryDetectionPolicy,
            AlertService alertService) {

        this.incidentRepository = incidentRepository;
        this.monitoringResultRepository = monitoringResultRepository;
        this.recoveryDetectionPolicy = recoveryDetectionPolicy;
        this.alertService = alertService;
    }

    @Transactional
    public int analyzeRecoveryForEndpoint(Long endpointId) {

        if (endpointId == null || endpointId <= 0) {
            throw new IllegalArgumentException("A valid endpoint ID is required.");
        }

        List<MonitoringResult> recentResults =
                monitoringResultRepository
                        .findTop20ByEndpoint_IdOrderByCheckedAtDesc(endpointId);

        if (recentResults.size() < 3) {
            return 0;
        }

        List<Incident> activeIncidents =
                incidentRepository
                        .findByEndpoint_IdAndStatusInOrderByDetectedAtDesc(
                                endpointId,
                                List.of(
                                        IncidentStatus.OPEN,
                                        IncidentStatus.ACKNOWLEDGED
                                )
                        );

        int recoveredCount = 0;

        for (Incident incident : activeIncidents) {

            boolean recovered = switch (incident.getIncidentType()) {
                case AVAILABILITY ->
                        recoveryDetectionPolicy.shouldRecoverAvailability(
                                incident, recentResults);

                case PERFORMANCE ->
                        recoveryDetectionPolicy.shouldRecoverPerformance(
                                incident, recentResults);

                case SECURITY_SIGNAL -> false;
            };

            if (!recovered) {
                continue;
            }

            incident.resolve(LocalDateTime.now());

            incidentRepository.save(incident);

            alertService.createAlertForIncident(
                    incident,
                    AlertType.INCIDENT_RECOVERED,
                    "API recovered",
                    "The endpoint has recorded three consecutive healthy "
                            + "monitoring checks. The incident has been marked "
                            + "as resolved."
            );

            recoveredCount++;
        }

        return recoveredCount;
    }
}
