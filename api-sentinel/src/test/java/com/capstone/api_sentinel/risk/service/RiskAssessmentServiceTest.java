
package com.capstone.api_sentinel.risk.service;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.risk.dto.MonitoringStatistics;
import com.capstone.api_sentinel.risk.entity.RiskAssessment;
import com.capstone.api_sentinel.risk.entity.RiskAssessmentStatus;
import com.capstone.api_sentinel.risk.entity.RiskLevel;
import com.capstone.api_sentinel.risk.repository.RiskAssessmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RiskAssessmentServiceTest {

    private RiskAssessmentRepository repository;
    private RiskAssessmentService service;
    private ApiEndpoint endpoint;

    @BeforeEach
    void setUp() {
        repository = mock(RiskAssessmentRepository.class);
        ReliabilityRiskCalculator reliabilityCalculator =
                new ReliabilityRiskCalculator();
        SecurityRiskCalculator securityCalculator =
                new SecurityRiskCalculator();

        service = new RiskAssessmentService(
                repository,
                reliabilityCalculator,
                securityCalculator
        );

        endpoint = mock(ApiEndpoint.class);

        when(repository.save(any(RiskAssessment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldCreateProvisionalAssessmentWhenChecksAreInsufficient() {
        MonitoringStatistics statistics = new MonitoringStatistics(
                3, 1, 500, 1, 0, 0
        );

        RiskAssessment result = service.assess(endpoint, statistics);

        assertNotNull(result);
        assertEquals(RiskAssessmentStatus.PROVISIONAL, result.getStatus());
        assertNull(result.getRiskLevel());
        assertNull(result.getTotalScore());
        assertNull(result.getReliabilityScore());
        assertNull(result.getSecurityScore());
        assertEquals(3, result.getMonitoringChecksConsidered());

        verify(repository).save(any(RiskAssessment.class));
    }

    @Test
    void shouldCreateAssessedResultWhenAtLeastFiveChecksExist() {
        MonitoringStatistics statistics = new MonitoringStatistics(
                10, 3, 2500, 4, 3, 5
        );

        RiskAssessment result = service.assess(endpoint, statistics);

        assertNotNull(result);
        assertEquals(RiskAssessmentStatus.ASSESSED, result.getStatus());

        // Reliability: 30 + 10 + 10 = 50
        assertEquals(50, result.getReliabilityScore());

        // Security: 5 + 10 = 15
        assertEquals(15, result.getSecurityScore());

        // Total: 50 + 15 = 65
        assertEquals(65, result.getTotalScore());
        assertEquals(RiskLevel.HIGH, result.getRiskLevel());

        verify(repository).save(any(RiskAssessment.class));
    }

    @Test
    void shouldIncludeExplanationInAssessedResult() {
        MonitoringStatistics statistics = new MonitoringStatistics(
                10, 3, 2500, 4, 3, 5
        );

        RiskAssessment result = service.assess(endpoint, statistics);

        assertNotNull(result.getExplanation());
        assertTrue(result.getExplanation().contains("65/100"));
        assertTrue(result.getExplanation().contains("HTTP 401"));
        assertTrue(result.getExplanation().contains("HTTP 403"));
        assertTrue(result.getExplanation().contains("do not confirm an attack"));
    }

    @Test
    void shouldRejectNullEndpoint() {
        MonitoringStatistics statistics = new MonitoringStatistics(
                5, 0, 500, 0, 0, 0
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.assess(null, statistics)
        );

        verify(repository, never()).save(any());
    }

    @Test
    void shouldRejectNullStatistics() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.assess(endpoint, null)
        );

        verify(repository, never()).save(any());
    }

    @Test
    void shouldRejectMoreThanTwentyChecks() {
        MonitoringStatistics statistics = new MonitoringStatistics(
                21, 0, 500, 0, 0, 0
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.assess(endpoint, statistics)
        );

        verify(repository, never()).save(any());
    }

    @Test
    void shouldRejectInvalidFailedCheckCount() {
        MonitoringStatistics statistics = new MonitoringStatistics(
                5, 6, 500, 0, 0, 0
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.assess(endpoint, statistics)
        );

        verify(repository, never()).save(any());
    }
}
