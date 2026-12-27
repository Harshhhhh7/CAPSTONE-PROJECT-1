
package com.capstone.api_sentinel.monitoring.scheduler;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;
import com.capstone.api_sentinel.monitoring.service.MonitoringEligibilityPolicy;

import com.capstone.api_sentinel.risk.entity.RiskAssessment;
import com.capstone.api_sentinel.risk.entity.RiskAssessmentStatus;
import com.capstone.api_sentinel.risk.entity.RiskLevel;
import com.capstone.api_sentinel.risk.repository.RiskAssessmentRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class DueEndpointSelector {

    private final ApplicationRepository applicationRepository;
    private final ApiEndpointRepository apiEndpointRepository;
    private final MonitoringResultRepository monitoringResultRepository;
    private final RiskAssessmentRepository riskAssessmentRepository;
    private final MonitoringIntervalPolicy intervalPolicy;
    private final MonitoringEligibilityPolicy eligibilityPolicy;

    public DueEndpointSelector(
            ApplicationRepository applicationRepository,
            ApiEndpointRepository apiEndpointRepository,
            MonitoringResultRepository monitoringResultRepository,
            RiskAssessmentRepository riskAssessmentRepository,
            MonitoringIntervalPolicy intervalPolicy,
            MonitoringEligibilityPolicy eligibilityPolicy
    ) {
        this.applicationRepository = applicationRepository;
        this.apiEndpointRepository = apiEndpointRepository;
        this.monitoringResultRepository = monitoringResultRepository;
        this.riskAssessmentRepository = riskAssessmentRepository;
        this.intervalPolicy = intervalPolicy;
        this.eligibilityPolicy = eligibilityPolicy;
    }

    /**
     * Finds endpoints whose next monitoring check is due.
     *
     * Only active, authorized applications and endpoints
     * eligible for automatic monitoring are considered.
     */
    public List<DueEndpointCandidate> findDueEndpoints(LocalDateTime now) {

        if (now == null) {
            throw new IllegalArgumentException(
                    "Current time is required."
            );
        }

        List<DueEndpointCandidate> dueEndpoints = new ArrayList<>();

        List<Application> applications =
                applicationRepository.findAllByStatus(
                        ApplicationStatus.ACTIVE
                );

        for (Application application : applications) {

            // Only explicitly authorized applications are monitored.
            if (application.getAuthorizationConfirmedAt() == null) {
                continue;
            }

            List<ApiEndpoint> endpoints =
                    apiEndpointRepository.findByApplication_IdAndStatus(
                            application.getId(),
                            ApiEndpointStatus.ACTIVE
                    );

            for (ApiEndpoint endpoint : endpoints) {

                // Apply the shared eligibility rules before querying history.
                if (!eligibilityPolicy.isEligible(endpoint)) {
                    continue;
                }

                Optional<MonitoringResult> latestResult =
                        monitoringResultRepository
                                .findTop20ByEndpoint_IdOrderByCheckedAtDesc(
                                        endpoint.getId()
                                )
                                .stream()
                                .findFirst();

                LocalDateTime lastCheckedAt =
                        latestResult
                                .map(MonitoringResult::getCheckedAt)
                                .orElse(null);

                Optional<RiskAssessment> latestAssessment =
                        riskAssessmentRepository
                                .findTopByEndpoint_IdOrderByAssessedAtDesc(
                                        endpoint.getId()
                                );

                RiskAssessmentStatus assessmentStatus =
                        latestAssessment
                                .map(RiskAssessment::getStatus)
                                .orElse(null);

                RiskLevel riskLevel =
                        latestAssessment
                                .map(RiskAssessment::getRiskLevel)
                                .orElse(null);

                boolean due = intervalPolicy.isDue(
                        endpoint.getSafetyLevel(),
                        lastCheckedAt,
                        assessmentStatus,
                        riskLevel,
                        now
                );

                if (due) {
                    dueEndpoints.add(
                            new DueEndpointCandidate(
                                    application,
                                    endpoint
                            )
                    );
                }
            }
        }

        return dueEndpoints;
    }
}
