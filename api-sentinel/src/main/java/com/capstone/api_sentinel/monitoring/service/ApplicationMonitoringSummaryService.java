
package com.capstone.api_sentinel.monitoring.service;

import com.capstone.api_sentinel.application.service.ApplicationService;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;

import com.capstone.api_sentinel.monitoring.dto.ApplicationMonitoringSummary;
import com.capstone.api_sentinel.monitoring.dto.EndpointMonitoringView;
import com.capstone.api_sentinel.monitoring.dto.MonitoringResultView;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;

import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ApplicationMonitoringSummaryService {

    private final ApplicationService applicationService;
    private final MonitoringResultRepository monitoringResultRepository;
    private final ApiEndpointRepository apiEndpointRepository;
    private final MonitoringEligibilityPolicy eligibilityPolicy;

    public ApplicationMonitoringSummaryService(
            ApplicationService applicationService,
            MonitoringResultRepository monitoringResultRepository,
            ApiEndpointRepository apiEndpointRepository,
            MonitoringEligibilityPolicy eligibilityPolicy
    ) {
        this.applicationService = applicationService;
        this.monitoringResultRepository = monitoringResultRepository;
        this.apiEndpointRepository = apiEndpointRepository;
        this.eligibilityPolicy = eligibilityPolicy;
    }

    @Transactional(readOnly = true)
    public ApplicationMonitoringSummary getSummary(Long applicationId) {

        if (applicationId == null || applicationId <= 0) {
            throw new IllegalArgumentException("Invalid application ID");
        }

        // Verify that the current user can access this application.
        var application =
                applicationService.getApplicationById(applicationId);

        Long ownerId = application.getOwner().getId();

        // Retrieve the latest 50 monitoring attempts for statistics
        // and the recent activity table.
        List<MonitoringResult> results =
                monitoringResultRepository
                        .findTop50ByEndpoint_Application_IdAndEndpoint_Application_Owner_IdOrderByCheckedAtDesc(
                                applicationId,
                                ownerId
                        );

        int successfulChecks = 0;
        int failedChecks = 0;

        List<MonitoringResultView> recentResults = new ArrayList<>();

        // Preserve newest-first order.
        Map<Long, MonitoringResultView> latestResultByEndpoint =
                new LinkedHashMap<>();

        for (MonitoringResult result : results) {

            if (result.getStatus() == MonitoringStatus.SUCCESS) {
                successfulChecks++;
            } else {
                failedChecks++;
            }

            MonitoringResultView view = toView(result);

            recentResults.add(view);

            // The first result encountered is the latest for that endpoint.
            latestResultByEndpoint.putIfAbsent(
                    result.getEndpoint().getId(),
                    view
            );
        }

        // Retrieve ALL discovered endpoints, including endpoints
        // that have never been monitored.
        List<ApiEndpoint> endpoints =
                apiEndpointRepository.findByApplication_Id(applicationId);

        List<EndpointMonitoringView> endpointMonitoringOverview =
                new ArrayList<>();

        for (ApiEndpoint endpoint : endpoints) {

            // Retrieve the latest result for this individual endpoint.
            // This avoids relying only on the latest 50 application-wide
            // results when an endpoint has older monitoring history.
            MonitoringResult latestResult =
                    monitoringResultRepository
                            .findTop20ByEndpoint_IdOrderByCheckedAtDesc(
                                    endpoint.getId()
                            )
                            .stream()
                            .findFirst()
                            .orElse(null);

            // Determine whether the endpoint is currently eligible.
            String skipReason =
                    eligibilityPolicy.getIneligibilityReason(endpoint);

            String monitoringStatus;

            if (skipReason != null) {
                monitoringStatus = "SKIPPED";
            } else if (latestResult == null) {
                monitoringStatus = "NOT_MONITORED";
            } else if (latestResult.getStatus() == MonitoringStatus.SUCCESS) {
                monitoringStatus = "SUCCESS";
            } else {
                monitoringStatus = "FAILED";
            }

            // Build the combined endpoint overview.
            endpointMonitoringOverview.add(
                    new EndpointMonitoringView(
                            endpoint.getId(),
                            endpoint.getHttpMethod(),
                            endpoint.getPath(),
                            endpoint.getSafetyLevel(),
                            endpoint.getStatus(),
                            monitoringStatus,
                            skipReason,
                            latestResult != null
                                    ? latestResult.getHttpStatusCode()
                                    : null,
                            latestResult != null
                                    ? latestResult.getResponseTimeMs()
                                    : null,
                            latestResult != null
                                    ? latestResult.getErrorMessage()
                                    : null,
                            latestResult != null
                                    ? latestResult.getCheckedAt()
                                    : null
                    )
            );
        }

        return new ApplicationMonitoringSummary(
                results.size(),
                successfulChecks,
                failedChecks,
                new ArrayList<>(latestResultByEndpoint.values()),
                recentResults,
                endpointMonitoringOverview
        );
    }

    private MonitoringResultView toView(MonitoringResult result) {

        return new MonitoringResultView(
                result.getEndpoint().getId(),
                result.getEndpoint().getHttpMethod(),
                result.getEndpoint().getPath(),
                result.getStatus(),
                result.getHttpStatusCode(),
                result.getResponseTimeMs(),
                result.getErrorMessage(),
                result.getCheckedAt()
        );
    }
}
