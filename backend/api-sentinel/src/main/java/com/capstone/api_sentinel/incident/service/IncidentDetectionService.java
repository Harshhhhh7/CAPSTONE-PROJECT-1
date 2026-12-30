
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.alert.service.AlertService;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.incident.entity.IncidentEvidence;
import com.capstone.api_sentinel.incident.entity.IncidentEvidenceType;
import com.capstone.api_sentinel.incident.entity.IncidentSeverity;
import com.capstone.api_sentinel.incident.entity.IncidentStatus;
import com.capstone.api_sentinel.incident.entity.IncidentType;
import com.capstone.api_sentinel.incident.repository.IncidentEvidenceRepository;
import com.capstone.api_sentinel.incident.repository.IncidentRepository;
import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;
import com.capstone.api_sentinel.monitoring.service.MonitoringStatisticsService;
import com.capstone.api_sentinel.risk.dto.MonitoringStatistics;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class IncidentDetectionService {

    private static final int AVAILABILITY_FAILURE_THRESHOLD = 3;
    private static final long SLOW_RESPONSE_THRESHOLD_MS = 2000;
    private static final int PERFORMANCE_HISTORY_SIZE = 5;

    private final MonitoringResultRepository monitoringResultRepository;
    private final MonitoringStatisticsService monitoringStatisticsService;
    private final IncidentRepository incidentRepository;
    private final IncidentEvidenceRepository incidentEvidenceRepository;
    private final IncidentDetectionPolicy detectionPolicy;
    private final IncidentSeverityPolicy severityPolicy;
    private final IncidentAnalysisService incidentAnalysisService;
    private final BusinessImpactCalculator businessImpactCalculator;
    private final AlertService alertService;

    public IncidentDetectionService(
            MonitoringResultRepository monitoringResultRepository,
            MonitoringStatisticsService monitoringStatisticsService,
            IncidentRepository incidentRepository,
            IncidentEvidenceRepository incidentEvidenceRepository,
            IncidentDetectionPolicy detectionPolicy,
            IncidentSeverityPolicy severityPolicy,
            IncidentAnalysisService incidentAnalysisService,
            BusinessImpactCalculator businessImpactCalculator,
            AlertService alertService) {

        this.monitoringResultRepository = monitoringResultRepository;
        this.monitoringStatisticsService = monitoringStatisticsService;
        this.incidentRepository = incidentRepository;
        this.incidentEvidenceRepository = incidentEvidenceRepository;
        this.detectionPolicy = detectionPolicy;
        this.severityPolicy = severityPolicy;
        this.incidentAnalysisService = incidentAnalysisService;
        this.businessImpactCalculator = businessImpactCalculator;
        this.alertService = alertService;
    }

    /**
     * Analyzes a persisted monitoring result and creates or updates
     * incidents when the configured detection policies are satisfied.
     */
    @Transactional
    public void analyzeMonitoringResult(Long monitoringResultId) {

        if (monitoringResultId == null || monitoringResultId <= 0) {
            throw new IllegalArgumentException(
                    "A valid monitoring result ID is required."
            );
        }

        MonitoringResult currentResult =
                monitoringResultRepository.findById(monitoringResultId)
                        .orElseThrow(() -> new EntityNotFoundException(
                                "Monitoring result not found: " + monitoringResultId
                        ));

        ApiEndpoint endpoint = currentResult.getEndpoint();

        if (endpoint == null || endpoint.getId() == null) {
            throw new IllegalStateException(
                    "Monitoring result does not have a valid endpoint."
            );
        }

        BusinessPriority businessPriority = endpoint.getBusinessPriority();

        if (businessPriority == null) {
            throw new IllegalStateException(
                    "Endpoint business priority has not been assigned."
            );
        }

        Long endpointId = endpoint.getId();

        MonitoringStatistics statistics =
                monitoringStatisticsService.calculateForEndpoint(endpointId);

        List<MonitoringResult> recentResults =
                monitoringResultRepository
                        .findTop20ByEndpoint_IdOrderByCheckedAtDesc(endpointId);

        if (detectionPolicy.shouldDetectAvailability(statistics)) {
            detectAvailabilityIncident(
                    endpoint,
                    businessPriority,
                    statistics,
                    recentResults
            );
        }

        if (detectionPolicy.shouldDetectPerformance(recentResults)) {
            detectPerformanceIncident(
                    endpoint,
                    businessPriority,
                    recentResults
            );
        }

        if (detectionPolicy.shouldDetectSecuritySignal(statistics)) {
            detectSecurityIncident(
                    endpoint,
                    businessPriority,
                    recentResults
            );
        }
    }

    // --------------------------------------------------
    // AVAILABILITY INCIDENT
    // --------------------------------------------------

    private void detectAvailabilityIncident(
            ApiEndpoint endpoint,
            BusinessPriority businessPriority,
            MonitoringStatistics statistics,
            List<MonitoringResult> recentResults) {

        List<MonitoringResult> failureResults = recentResults.stream()
                .filter(this::isAvailabilityFailure)
                .toList();

        Incident existingIncident = findActiveIncident(
                endpoint,
                IncidentType.AVAILABILITY
        );

        // Do not update an incident using evidence already recorded.
        if (!hasNewEvidence(existingIncident, failureResults)) {
            return;
        }

        IncidentSeverity severity = severityPolicy.determineSeverity(
                IncidentType.AVAILABILITY,
                businessPriority
        );

        String description =
                "The endpoint has experienced "
                        + statistics.consecutiveFailures()
                        + " consecutive availability failures. "
                        + "The configured detection threshold is "
                        + AVAILABILITY_FAILURE_THRESHOLD + ".";

        Incident incident = createOrUpdateIncident(
                endpoint,
                existingIncident,
                IncidentType.AVAILABILITY,
                severity,
                "API availability failure",
                description
        );

        boolean newEvidenceAdded = false;

        for (MonitoringResult result : failureResults) {

            IncidentEvidenceType evidenceType =
                    result.getStatus() == MonitoringStatus.HTTP_ERROR
                            ? IncidentEvidenceType.SERVER_ERROR
                            : IncidentEvidenceType.AVAILABILITY_FAILURE;

            boolean added = addEvidence(
                    incident,
                    result,
                    evidenceType,
                    "Monitoring recorded an availability failure."
            );

            newEvidenceAdded = newEvidenceAdded || added;
        }

        if (newEvidenceAdded) {
            incidentAnalysisService.analyzeIncident(incident.getId());
        }
    }

    // --------------------------------------------------
    // PERFORMANCE INCIDENT
    // --------------------------------------------------

    private void detectPerformanceIncident(
            ApiEndpoint endpoint,
            BusinessPriority businessPriority,
            List<MonitoringResult> recentResults) {

        List<MonitoringResult> slowResults = recentResults.stream()
                .limit(PERFORMANCE_HISTORY_SIZE)
                .filter(this::isSlowResponse)
                .toList();

        Incident existingIncident = findActiveIncident(
                endpoint,
                IncidentType.PERFORMANCE
        );

        // Old slow responses must not repeatedly refresh
        // the incident while healthy checks are arriving.
        if (!hasNewEvidence(existingIncident, slowResults)) {
            return;
        }

        IncidentSeverity severity = severityPolicy.determineSeverity(
                IncidentType.PERFORMANCE,
                businessPriority
        );

        String description =
                "At least 3 of the latest 5 monitoring results "
                        + "exceeded the 2000 ms response-time threshold.";

        Incident incident = createOrUpdateIncident(
                endpoint,
                existingIncident,
                IncidentType.PERFORMANCE,
                severity,
                "API response time degradation",
                description
        );

        boolean newEvidenceAdded = false;

        for (MonitoringResult result : slowResults) {

            boolean added = addEvidence(
                    incident,
                    result,
                    IncidentEvidenceType.SLOW_RESPONSE,
                    "Response time exceeded "
                            + SLOW_RESPONSE_THRESHOLD_MS + " ms."
            );

            newEvidenceAdded = newEvidenceAdded || added;
        }

        if (newEvidenceAdded) {
            incidentAnalysisService.analyzeIncident(incident.getId());
        }
    }

    // --------------------------------------------------
    // SECURITY SIGNAL INCIDENT
    // --------------------------------------------------

    private void detectSecurityIncident(
            ApiEndpoint endpoint,
            BusinessPriority businessPriority,
            List<MonitoringResult> recentResults) {

        LocalDateTime evidenceCutoff = LocalDateTime.now().minusMinutes(30);

        List<MonitoringResult> securityResults = recentResults.stream()
                .filter(result ->
                        result.getCheckedAt() != null
                                && !result.getCheckedAt().isBefore(evidenceCutoff)
                )
                .filter(result -> {
                    Integer statusCode = result.getHttpStatusCode();

                    return statusCode != null
                            && (statusCode == 401 || statusCode == 403);
                })
                .toList();

        Incident existingIncident = findActiveIncident(
                endpoint,
                IncidentType.SECURITY_SIGNAL
        );

        if (!hasNewEvidence(existingIncident, securityResults)) {
            return;
        }

        IncidentSeverity severity = severityPolicy.determineSeverity(
                IncidentType.SECURITY_SIGNAL,
                businessPriority
        );

        Incident incident = createOrUpdateIncident(
                endpoint,
                existingIncident,
                IncidentType.SECURITY_SIGNAL,
                severity,
                "Repeated authentication or authorization failures",
                "At least 3 HTTP 401/403 responses were recorded "
                        + "within the recent monitoring window. "
                        + "This is a security signal, not confirmation of an attack."
        );

        boolean newEvidenceAdded = false;

        for (MonitoringResult result : securityResults) {

            Integer statusCode = result.getHttpStatusCode();

            if (statusCode == 401) {

                boolean added = addEvidence(
                        incident,
                        result,
                        IncidentEvidenceType.UNAUTHORIZED_ACCESS,
                        "The endpoint returned HTTP 401 Unauthorized."
                );

                newEvidenceAdded = newEvidenceAdded || added;

            } else if (statusCode == 403) {

                boolean added = addEvidence(
                        incident,
                        result,
                        IncidentEvidenceType.FORBIDDEN_ACCESS,
                        "The endpoint returned HTTP 403 Forbidden."
                );

                newEvidenceAdded = newEvidenceAdded || added;
            }
        }

        if (newEvidenceAdded) {
            incidentAnalysisService.analyzeIncident(incident.getId());
        }
    }

    // --------------------------------------------------
    // FIND ACTIVE INCIDENT
    // --------------------------------------------------

    private Incident findActiveIncident(
            ApiEndpoint endpoint,
            IncidentType incidentType) {

        return incidentRepository
                .findFirstByEndpoint_IdAndIncidentTypeAndStatusInOrderByDetectedAtDesc(
                        endpoint.getId(),
                        incidentType,
                        List.of(
                                IncidentStatus.OPEN,
                                IncidentStatus.ACKNOWLEDGED
                        )
                )
                .orElse(null);
    }

    // --------------------------------------------------
    // CHECK FOR NEW EVIDENCE
    // --------------------------------------------------

    private boolean hasNewEvidence(
            Incident existingIncident,
            List<MonitoringResult> candidateResults) {

        if (candidateResults == null || candidateResults.isEmpty()) {
            return false;
        }

        // No existing incident means qualifying evidence
        // can create a new incident.
        if (existingIncident == null) {
            return true;
        }

        for (MonitoringResult result : candidateResults) {

            if (result.getId() == null) {
                continue;
            }

            boolean alreadyExists =
                    incidentEvidenceRepository
                            .existsByIncident_IdAndMonitoringResult_Id(
                                    existingIncident.getId(),
                                    result.getId()
                            );

            if (!alreadyExists) {
                return true;
            }
        }

        return false;
    }

    // --------------------------------------------------
    // CREATE OR UPDATE INCIDENT
    // --------------------------------------------------

    private Incident createOrUpdateIncident(
            ApiEndpoint endpoint,
            Incident existingIncident,
            IncidentType incidentType,
            IncidentSeverity severity,
            String title,
            String description) {

        boolean isNewIncident = existingIncident == null;

        Incident incident;

        if (isNewIncident) {

            incident = new Incident(
                    endpoint.getApplication(),
                    endpoint,
                    incidentType,
                    severity,
                    title,
                    description
            );

        } else {

            incident = existingIncident;

            incident.recordOccurrence(
                    severity,
                    description,
                    LocalDateTime.now()
            );
        }

        // Calculate and update business impact.
        BusinessImpactCalculator.BusinessImpactAssessment assessment =
                businessImpactCalculator.calculate(
                        endpoint.getBusinessPriority(),
                        incident.getSeverity()
                );

        incident.updateBusinessImpact(
                assessment.score(),
                assessment.level(),
                assessment.explanation()
        );

        Incident savedIncident = incidentRepository.save(incident);

        // Notify the application owner only for a newly created incident.
        if (isNewIncident) {

            alertService.createAlertForIncident(
                    savedIncident,
                    title,
                    description
            );
        }

        return savedIncident;
    }

    // --------------------------------------------------
    // SAVE EVIDENCE
    // --------------------------------------------------

    /**
     * Saves new evidence only once.
     *
     * @return true when new evidence was saved, false when it already existed.
     */
    private boolean addEvidence(
            Incident incident,
            MonitoringResult result,
            IncidentEvidenceType evidenceType,
            String explanation) {

        boolean alreadyExists =
                incidentEvidenceRepository.existsByIncident_IdAndMonitoringResult_Id(
                        incident.getId(),
                        result.getId()
                );

        if (alreadyExists) {
            return false;
        }

        IncidentEvidence evidence = IncidentEvidence.create(
                incident,
                result,
                evidenceType,
                explanation
        );

        incidentEvidenceRepository.save(evidence);

        return true;
    }

    // --------------------------------------------------
    // AVAILABILITY FAILURE CLASSIFICATION
    // --------------------------------------------------

    private boolean isAvailabilityFailure(MonitoringResult result) {

        if (result.getStatus() == MonitoringStatus.TIMEOUT
                || result.getStatus() == MonitoringStatus.CONNECTION_ERROR) {
            return true;
        }

        return result.getStatus() == MonitoringStatus.HTTP_ERROR
                && result.getHttpStatusCode() != null
                && result.getHttpStatusCode() >= 500;
    }

    // --------------------------------------------------
    // SLOW RESPONSE CLASSIFICATION
    // --------------------------------------------------

    private boolean isSlowResponse(MonitoringResult result) {

        return result.getResponseTimeMs() != null
                && result.getResponseTimeMs() > SLOW_RESPONSE_THRESHOLD_MS;
    }
}
