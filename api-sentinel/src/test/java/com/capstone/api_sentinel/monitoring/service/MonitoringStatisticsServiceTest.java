
package com.capstone.api_sentinel.monitoring.service;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;
import com.capstone.api_sentinel.risk.dto.MonitoringStatistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MonitoringStatisticsServiceTest {

    private MonitoringResultRepository repository;
    private MonitoringStatisticsService service;

    @BeforeEach
    void setUp() {
        repository = mock(MonitoringResultRepository.class);
        service = new MonitoringStatisticsService(repository);
    }

    @Test
    void shouldReturnZeroStatisticsWhenNoHistoryExists() {

        when(repository.findTop20ByEndpoint_IdOrderByCheckedAtDesc(1L))
                .thenReturn(List.of());

        MonitoringStatistics statistics =
                service.calculateForEndpoint(1L);

        assertEquals(0, statistics.totalChecks());
        assertEquals(0, statistics.failedChecks());
        assertEquals(0, statistics.averageResponseTimeMs());
        assertEquals(0, statistics.consecutiveFailures());
        assertEquals(0, statistics.unauthorized401Count());
        assertEquals(0, statistics.forbidden403Count());
    }

    @Test
    void shouldCountOnlyServerAndNetworkFailuresAsAvailabilityFailures() {

        List<MonitoringResult> results = List.of(
                result(MonitoringStatus.HTTP_ERROR, 500, 200L, 2),
                result(MonitoringStatus.TIMEOUT, null, null, 3),
                result(MonitoringStatus.CONNECTION_ERROR, null, null, 4),
                result(MonitoringStatus.HTTP_ERROR, 401, 100L, 5),
                result(MonitoringStatus.HTTP_ERROR, 403, 100L, 6),
                result(MonitoringStatus.HTTP_ERROR, 404, 100L, 7),
                result(MonitoringStatus.SUCCESS, 200, 100L, 8)
        );

        when(repository.findTop20ByEndpoint_IdOrderByCheckedAtDesc(1L))
                .thenReturn(results);

        MonitoringStatistics statistics =
                service.calculateForEndpoint(1L);

        assertEquals(7, statistics.totalChecks());
        assertEquals(3, statistics.failedChecks());
    }

    @Test
    void shouldCountOnlyFailuresConsecutiveFromTheLatestResult() {

        List<MonitoringResult> results = List.of(
                result(MonitoringStatus.TIMEOUT, null, null, 2),
                result(MonitoringStatus.HTTP_ERROR, 500, 200L, 3),
                result(MonitoringStatus.SUCCESS, 200, 100L, 4),
                result(MonitoringStatus.HTTP_ERROR, 500, 300L, 5)
        );

        when(repository.findTop20ByEndpoint_IdOrderByCheckedAtDesc(1L))
                .thenReturn(results);

        MonitoringStatistics statistics =
                service.calculateForEndpoint(1L);

        assertEquals(2, statistics.consecutiveFailures());
    }

    @Test
    void shouldCalculateAverageResponseTime() {

        List<MonitoringResult> results = List.of(
                result(MonitoringStatus.SUCCESS, 200, 100L, 2),
                result(MonitoringStatus.SUCCESS, 200, 200L, 3),
                result(MonitoringStatus.HTTP_ERROR, 500, 300L, 4),
                result(MonitoringStatus.TIMEOUT, null, null, 5)
        );

        when(repository.findTop20ByEndpoint_IdOrderByCheckedAtDesc(1L))
                .thenReturn(results);

        MonitoringStatistics statistics =
                service.calculateForEndpoint(1L);

        assertEquals(200, statistics.averageResponseTimeMs());
    }

    @Test
    void shouldCount401And403OnlyWithinLast30Minutes() {

        List<MonitoringResult> results = List.of(
                result(MonitoringStatus.HTTP_ERROR, 401, 100L, 2),
                result(MonitoringStatus.HTTP_ERROR, 403, 100L, 3),
                result(MonitoringStatus.HTTP_ERROR, 401, 100L, 4),
                result(MonitoringStatus.HTTP_ERROR, 403, 100L, 35)
        );

        when(repository.findTop20ByEndpoint_IdOrderByCheckedAtDesc(1L))
                .thenReturn(results);

        MonitoringStatistics statistics =
                service.calculateForEndpoint(1L);

        assertEquals(2, statistics.unauthorized401Count());
        assertEquals(1, statistics.forbidden403Count());
    }

    @Test
    void shouldRejectInvalidEndpointId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.calculateForEndpoint(0L)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.calculateForEndpoint(null)
        );
    }

    private MonitoringResult result(
            MonitoringStatus status,
            Integer httpStatusCode,
            Long responseTimeMs,
            int minutesAgo) {

        MonitoringResult result = mock(MonitoringResult.class);

        when(result.getStatus()).thenReturn(status);
        when(result.getHttpStatusCode()).thenReturn(httpStatusCode);
        when(result.getResponseTimeMs()).thenReturn(responseTimeMs);
        when(result.getCheckedAt())
                .thenReturn(LocalDateTime.now().minusMinutes(minutesAgo));

        return result;
    }
}
