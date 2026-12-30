
package com.capstone.api_sentinel.web.service;

import com.capstone.api_sentinel.alert.repository.AlertRepository;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;
import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.incident.entity.IncidentStatus;
import com.capstone.api_sentinel.incident.repository.IncidentRepository;
import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;
import com.capstone.api_sentinel.risk.entity.RiskAssessmentStatus;
import com.capstone.api_sentinel.risk.entity.RiskLevel;
import com.capstone.api_sentinel.risk.repository.RiskAssessmentRepository;
import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.service.UserService;
import com.capstone.api_sentinel.web.dto.DashboardIncident;
import com.capstone.api_sentinel.web.dto.DashboardStats;
import com.capstone.api_sentinel.web.dto.MonitoringChartData;
import com.capstone.api_sentinel.web.dto.RiskChartData;

import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private static final DateTimeFormatter CHART_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("EEE");

    private final ApplicationRepository applicationRepository;
    private final ApiEndpointRepository apiEndpointRepository;
    private final IncidentRepository incidentRepository;
    private final AlertRepository alertRepository;
    private final MonitoringResultRepository monitoringResultRepository;
    private final RiskAssessmentRepository riskAssessmentRepository;
    private final UserService userService;

    public DashboardService(
            ApplicationRepository applicationRepository,
            ApiEndpointRepository apiEndpointRepository,
            IncidentRepository incidentRepository,
            AlertRepository alertRepository,
            MonitoringResultRepository monitoringResultRepository,
            RiskAssessmentRepository riskAssessmentRepository,
            UserService userService
    ) {
        this.applicationRepository = applicationRepository;
        this.apiEndpointRepository = apiEndpointRepository;
        this.incidentRepository = incidentRepository;
        this.alertRepository = alertRepository;
        this.monitoringResultRepository = monitoringResultRepository;
        this.riskAssessmentRepository = riskAssessmentRepository;
        this.userService = userService;
    }

    public DashboardStats getDashboardStats(String email) {

        User user = userService.findByEmail(email)
                .filter(User::isEnabled)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Authenticated user was not found or is disabled."
                        )
                );

        Long userId = user.getId();

        long applicationCount =
                applicationRepository.countByOwner_Id(userId);

        long apiCount =
                apiEndpointRepository.countByApplication_Owner_Id(userId);

        long openIncidentCount =
                incidentRepository.countByApplication_Owner_IdAndStatusIn(
                        userId,
                        List.of(
                                IncidentStatus.OPEN,
                                IncidentStatus.ACKNOWLEDGED
                        )
                );

        long unreadAlertCount =
                alertRepository.countByRecipient_IdAndReadAtIsNull(userId);

        List<DashboardIncident> recentIncidents =
                incidentRepository
                        .findTop5ByApplication_Owner_IdOrderByDetectedAtDesc(userId)
                        .stream()
                        .map(this::toDashboardIncident)
                        .toList();

        MonitoringChartData monitoringChart =
                getMonitoringChartData(userId);

        RiskChartData riskChart =
                getRiskChartData(userId);

        return new DashboardStats(
                applicationCount,
                apiCount,
                openIncidentCount,
                unreadAlertCount,
                recentIncidents,
                monitoringChart,
                riskChart
        );
    }

    private DashboardIncident toDashboardIncident(Incident incident) {

        return new DashboardIncident(
                incident.getTitle(),
                incident.getIncidentType().name(),
                incident.getSeverity().name(),
                incident.getStatus().name(),
                incident.getDetectedAt().format(DATE_FORMATTER)
        );
    }

    private MonitoringChartData getMonitoringChartData(Long userId) {

        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(6);

        LocalDateTime startTime = startDate.atStartOfDay();

        List<MonitoringResult> results =
                monitoringResultRepository
                        .findByEndpoint_Application_Owner_IdAndCheckedAtGreaterThanEqualOrderByCheckedAtAsc(
                                userId,
                                startTime
                        );

        List<String> labels = new ArrayList<>();
        List<Long> successfulChecks = new ArrayList<>();
        List<Long> failedChecks = new ArrayList<>();

        for (int i = 0; i < 7; i++) {

            LocalDate date = startDate.plusDays(i);

            labels.add(date.format(CHART_DATE_FORMATTER));

            long successfulCount = results.stream()
                    .filter(result ->
                            result.getCheckedAt().toLocalDate().equals(date)
                                    && result.getStatus() == MonitoringStatus.SUCCESS
                    )
                    .count();

            long failedCount = results.stream()
                    .filter(result ->
                            result.getCheckedAt().toLocalDate().equals(date)
                                    && result.getStatus() != MonitoringStatus.SUCCESS
                    )
                    .count();

            successfulChecks.add(successfulCount);
            failedChecks.add(failedCount);
        }

        return new MonitoringChartData(
                labels,
                successfulChecks,
                failedChecks
        );
    }

    private RiskChartData getRiskChartData(Long userId) {

        Map<RiskLevel, Long> riskCounts =
                new EnumMap<>(RiskLevel.class);

        // Initialize every risk category with zero.
        for (RiskLevel level : RiskLevel.values()) {
            riskCounts.put(level, 0L);
        }

        // Retrieve the latest assessed risk level for each endpoint.
        List<Object[]> results =
                riskAssessmentRepository.countLatestRiskLevelsByOwner(
                        userId,
                        RiskAssessmentStatus.ASSESSED
                );

        // Populate the actual database counts.
        for (Object[] result : results) {

            RiskLevel level = (RiskLevel) result[0];
            Long count = (Long) result[1];

            riskCounts.put(level, count);
        }

        return new RiskChartData(
                List.of("LOW", "MEDIUM", "HIGH", "CRITICAL"),
                List.of(
                        riskCounts.get(RiskLevel.LOW),
                        riskCounts.get(RiskLevel.MEDIUM),
                        riskCounts.get(RiskLevel.HIGH),
                        riskCounts.get(RiskLevel.CRITICAL)
                )
        );
    }
}
