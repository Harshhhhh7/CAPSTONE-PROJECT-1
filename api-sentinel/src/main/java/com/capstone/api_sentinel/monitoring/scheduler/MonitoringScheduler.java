
package com.capstone.api_sentinel.monitoring.scheduler;

import com.capstone.api_sentinel.monitoring.service.MonitoringService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class MonitoringScheduler {

    private static final Logger logger =
            LoggerFactory.getLogger(MonitoringScheduler.class);

    private final DueEndpointSelector dueEndpointSelector;
    private final MonitoringService monitoringService;

    private final AtomicBoolean running = new AtomicBoolean(false);

    public MonitoringScheduler(
            DueEndpointSelector dueEndpointSelector,
            MonitoringService monitoringService
    ) {
        this.dueEndpointSelector = dueEndpointSelector;
        this.monitoringService = monitoringService;
    }

    @Scheduled(fixedRate = 60_000)
    public void runMonitoringCycle() {

        // Prevent another cycle from starting while this one is running.
        if (!running.compareAndSet(false, true)) {
            logger.warn("Previous monitoring cycle is still running. Skipping this cycle.");
            return;
        }

        try {
            LocalDateTime now = LocalDateTime.now();

            logger.info("Starting scheduled monitoring cycle at {}", now);

            List<DueEndpointCandidate> dueEndpoints =
                    dueEndpointSelector.findDueEndpoints(now);

            if (dueEndpoints.isEmpty()) {
                logger.info("No endpoints are currently due for monitoring.");
                return;
            }

            logger.info(
                    "Found {} endpoint(s) due for monitoring.",
                    dueEndpoints.size()
            );

            int successfulChecks = 0;
            int skippedChecks = 0;
            int failedChecks = 0;

            for (DueEndpointCandidate candidate : dueEndpoints) {

                try {
                    var result =
                            monitoringService.monitorEndpointForScheduler(
                                    candidate.application(),
                                    candidate.endpoint()
                            );

                    if (result != null) {
                        successfulChecks++;
                    } else {
                        skippedChecks++;
                    }

                } catch (Exception exception) {

                    failedChecks++;

                    logger.error(
                            "Scheduled monitoring failed for endpoint ID {}: {}",
                            candidate.endpoint().getId(),
                            exception.getMessage(),
                            exception
                    );
                }
            }

            logger.info(
                    "Monitoring cycle completed. Successful: {}, Skipped: {}, Failed: {}",
                    successfulChecks,
                    skippedChecks,
                    failedChecks
            );

        } catch (Exception exception) {

            logger.error(
                    "Scheduled monitoring cycle failed: {}",
                    exception.getMessage(),
                    exception
            );

        } finally {
            running.set(false);
        }
    }
}
