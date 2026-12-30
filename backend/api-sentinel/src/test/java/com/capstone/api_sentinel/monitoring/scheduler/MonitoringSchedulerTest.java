
package com.capstone.api_sentinel.monitoring.scheduler;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.service.MonitoringService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

class MonitoringSchedulerTest {

    private DueEndpointSelector dueEndpointSelector;
    private MonitoringService monitoringService;
    private MonitoringScheduler scheduler;

    @BeforeEach
    void setUp() {

        dueEndpointSelector = mock(DueEndpointSelector.class);
        monitoringService = mock(MonitoringService.class);

        scheduler = new MonitoringScheduler(
                dueEndpointSelector,
                monitoringService
        );
    }

    @Test
    void shouldDoNothingWhenNoEndpointsAreDue() {

        when(dueEndpointSelector.findDueEndpoints(any()))
                .thenReturn(List.of());

        assertDoesNotThrow(scheduler::runMonitoringCycle);

        verify(dueEndpointSelector).findDueEndpoints(any());

        verifyNoInteractions(monitoringService);
    }

    @Test
    void shouldMonitorDueEndpoint() {

        Application application = mock(Application.class);
        ApiEndpoint endpoint = mock(ApiEndpoint.class);
        MonitoringResult result = mock(MonitoringResult.class);

        DueEndpointCandidate candidate =
                new DueEndpointCandidate(application, endpoint);

        when(dueEndpointSelector.findDueEndpoints(any()))
                .thenReturn(List.of(candidate));

        when(monitoringService.monitorEndpointForScheduler(
                application,
                endpoint
        )).thenReturn(result);

        assertDoesNotThrow(scheduler::runMonitoringCycle);

        verify(monitoringService, times(1))
                .monitorEndpointForScheduler(application, endpoint);
    }

    @Test
    void shouldContinueMonitoringAfterOneEndpointFails() {

        Application application1 = mock(Application.class);
        ApiEndpoint endpoint1 = mock(ApiEndpoint.class);

        Application application2 = mock(Application.class);
        ApiEndpoint endpoint2 = mock(ApiEndpoint.class);

        DueEndpointCandidate candidate1 =
                new DueEndpointCandidate(application1, endpoint1);

        DueEndpointCandidate candidate2 =
                new DueEndpointCandidate(application2, endpoint2);

        when(dueEndpointSelector.findDueEndpoints(any()))
                .thenReturn(List.of(candidate1, candidate2));

        when(endpoint1.getId()).thenReturn(101L);
        when(endpoint2.getId()).thenReturn(102L);

        when(monitoringService.monitorEndpointForScheduler(
                application1,
                endpoint1
        )).thenThrow(new RuntimeException("Test monitoring failure"));

        when(monitoringService.monitorEndpointForScheduler(
                application2,
                endpoint2
        )).thenReturn(mock(MonitoringResult.class));

        assertDoesNotThrow(scheduler::runMonitoringCycle);

        verify(monitoringService).monitorEndpointForScheduler(
                application1,
                endpoint1
        );

        verify(monitoringService).monitorEndpointForScheduler(
                application2,
                endpoint2
        );
    }

    @Test
    void shouldHandleSelectorFailureWithoutCrashing() {

        when(dueEndpointSelector.findDueEndpoints(any()))
                .thenThrow(new RuntimeException("Test selector failure"));

        assertDoesNotThrow(scheduler::runMonitoringCycle);

        verifyNoInteractions(monitoringService);
    }
}
