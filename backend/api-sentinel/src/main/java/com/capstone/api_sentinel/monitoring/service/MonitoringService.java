
package com.capstone.api_sentinel.monitoring.service;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import com.capstone.api_sentinel.application.service.ApplicationService;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;

import com.capstone.api_sentinel.incident.service.IncidentDetectionService;
import com.capstone.api_sentinel.incident.service.IncidentRecoveryService;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.network.EndpointHealthChecker;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;

import com.capstone.api_sentinel.risk.dto.MonitoringStatistics;
import com.capstone.api_sentinel.risk.service.RiskAssessmentService;

import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MonitoringService {

    private static final Pattern PLACEHOLDER_PATTERN =
            Pattern.compile("\\{([A-Za-z][A-Za-z0-9_]*)}");

    private final ApplicationService applicationService;
    private final ApiEndpointRepository apiEndpointRepository;
    private final EndpointHealthChecker healthChecker;
    private final MonitoringResultRepository monitoringResultRepository;
    private final MonitoringStatisticsService monitoringStatisticsService;
    private final RiskAssessmentService riskAssessmentService;
    private final IncidentDetectionService incidentDetectionService;
    private final IncidentRecoveryService incidentRecoveryService;
    private final MonitoringEligibilityPolicy eligibilityPolicy;

    public MonitoringService(
            ApplicationService applicationService,
            ApiEndpointRepository apiEndpointRepository,
            EndpointHealthChecker healthChecker,
            MonitoringResultRepository monitoringResultRepository,
            MonitoringStatisticsService monitoringStatisticsService,
            RiskAssessmentService riskAssessmentService,
            IncidentDetectionService incidentDetectionService,
            IncidentRecoveryService incidentRecoveryService,
            MonitoringEligibilityPolicy eligibilityPolicy) {

        this.applicationService = applicationService;
        this.apiEndpointRepository = apiEndpointRepository;
        this.healthChecker = healthChecker;
        this.monitoringResultRepository = monitoringResultRepository;
        this.monitoringStatisticsService = monitoringStatisticsService;
        this.riskAssessmentService = riskAssessmentService;
        this.incidentDetectionService = incidentDetectionService;
        this.incidentRecoveryService = incidentRecoveryService;
        this.eligibilityPolicy = eligibilityPolicy;
    }

    public List<MonitoringResult> monitorApplication(Long applicationId) {

        if (applicationId == null || applicationId <= 0) {
            throw new IllegalArgumentException(
                    "A valid application ID is required.");
        }

        Application application =
                applicationService.getApplicationById(applicationId);

        return monitorAuthorizedApplication(application);
    }

    public List<MonitoringResult> monitorApplicationForScheduler(
            Application application) {

        return monitorAuthorizedApplication(application);
    }

    public MonitoringResult monitorEndpointForScheduler(
            Application application,
            ApiEndpoint endpoint) {

        validateApplicationForMonitoring(application);

        if (endpoint == null || endpoint.getId() == null) {
            throw new IllegalArgumentException(
                    "A valid API endpoint is required.");
        }

        if (endpoint.getStatus() != ApiEndpointStatus.ACTIVE) {
            return null;
        }

        return executeMonitoringCheck(application, endpoint);
    }

    private List<MonitoringResult> monitorAuthorizedApplication(
            Application application) {

        validateApplicationForMonitoring(application);

        List<ApiEndpoint> endpoints =
                apiEndpointRepository.findByApplication_IdAndStatus(
                        application.getId(),
                        ApiEndpointStatus.ACTIVE);

        List<MonitoringResult> savedResults = new ArrayList<>();

        for (ApiEndpoint endpoint : endpoints) {

            MonitoringResult result =
                    executeMonitoringCheck(application, endpoint);

            if (result != null) {
                savedResults.add(result);
            }
        }

        return savedResults;
    }

    private void validateApplicationForMonitoring(
            Application application) {

        if (application == null
                || application.getId() == null
                || application.getId() <= 0) {

            throw new IllegalArgumentException(
                    "A valid application is required.");
        }

        if (application.getStatus() != ApplicationStatus.ACTIVE
                || application.getAuthorizationConfirmedAt() == null) {

            throw new IllegalStateException(
                    "Only active, authorized applications can be monitored.");
        }
    }

    private MonitoringResult executeMonitoringCheck(
            Application application,
            ApiEndpoint endpoint) {

        if (!eligibilityPolicy.isEligible(endpoint)) {
            return null;
        }

        String resolvedPath = resolveEndpointPath(endpoint);

        if (resolvedPath == null) {
            return null;
        }

        URI targetUri =
                buildTargetUri(application.getBaseUrl(), resolvedPath);

        if (targetUri == null) {
            return null;
        }

        EndpointHealthChecker.HealthCheckOutcome outcome =
                healthChecker.check(targetUri, endpoint.getHttpMethod());

        MonitoringResult result = MonitoringResult.create(
                endpoint,
                outcome.status(),
                outcome.httpStatusCode(),
                outcome.responseTimeMs(),
                outcome.errorMessage());

        MonitoringResult savedResult =
                monitoringResultRepository.save(result);

        MonitoringStatistics statistics =
                monitoringStatisticsService.calculateForEndpoint(
                        endpoint.getId());

        riskAssessmentService.assess(endpoint, statistics);

        incidentDetectionService.analyzeMonitoringResult(
                savedResult.getId());

        incidentRecoveryService.analyzeRecoveryForEndpoint(
                endpoint.getId());

        return savedResult;
    }

    private String resolveEndpointPath(ApiEndpoint endpoint) {

        String path = endpoint.getPath();

        if (path == null || path.isBlank()) {
            return null;
        }

        Map<String, String> parameters =
                endpoint.getTestParameters();

        Matcher matcher = PLACEHOLDER_PATTERN.matcher(path);
        StringBuffer resolvedPath = new StringBuffer();

        while (matcher.find()) {

            String parameterName = matcher.group(1);
            String value = parameters.get(parameterName);

            if (value == null || value.isBlank()) {
                return null;
            }

            matcher.appendReplacement(
                    resolvedPath,
                    Matcher.quoteReplacement(value));
        }

        matcher.appendTail(resolvedPath);

        String finalPath = resolvedPath.toString();

        if (finalPath.contains("{") || finalPath.contains("}")) {
            return null;
        }

        return finalPath;
    }

    private URI buildTargetUri(
            String baseUrl,
            String endpointPath) {

        try {

            URI baseUri = URI.create(baseUrl);

            if (baseUri.getScheme() == null
                    || baseUri.getHost() == null
                    || !(baseUri.getScheme().equalsIgnoreCase("http")
                    || baseUri.getScheme().equalsIgnoreCase("https"))
                    || baseUri.getUserInfo() != null
                    || baseUri.getQuery() != null
                    || baseUri.getFragment() != null) {

                return null;
            }

            if (endpointPath == null
                    || !endpointPath.startsWith("/")
                    || endpointPath.startsWith("//")) {

                return null;
            }

            URI targetUri = baseUri.resolve(endpointPath);

            boolean sameScheme =
                    baseUri.getScheme().equalsIgnoreCase(
                            targetUri.getScheme());

            boolean sameHost =
                    targetUri.getHost() != null
                            && baseUri.getHost().equalsIgnoreCase(
                            targetUri.getHost());

            boolean samePort =
                    baseUri.getPort() == targetUri.getPort();

            if (!sameScheme || !sameHost || !samePort) {
                return null;
            }

            if (targetUri.getUserInfo() != null
                    || targetUri.getFragment() != null) {

                return null;
            }

            return targetUri;

        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
