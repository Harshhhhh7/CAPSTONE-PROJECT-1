
package com.capstone.api_sentinel.monitoring.scheduler;

import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.risk.entity.RiskAssessmentStatus;
import com.capstone.api_sentinel.risk.entity.RiskLevel;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

@Component
public class MonitoringIntervalPolicy {

    private static final Duration PROVISIONAL_INTERVAL =
            Duration.ofMinutes(5);

    public Duration getInterval(
            RiskAssessmentStatus assessmentStatus,
            RiskLevel riskLevel
    ) {

        // Missing or provisional assessment uses conservative frequency.
        if (assessmentStatus != RiskAssessmentStatus.ASSESSED
                || riskLevel == null) {
            return PROVISIONAL_INTERVAL;
        }

        return switch (riskLevel) {
            case LOW -> Duration.ofMinutes(15);
            case MEDIUM -> Duration.ofMinutes(5);
            case HIGH -> Duration.ofMinutes(2);
            case CRITICAL -> Duration.ofMinutes(1);
        };
    }

    public boolean isDue(
            ApiSafetyLevel safetyLevel,
            LocalDateTime lastCheckedAt,
            RiskAssessmentStatus assessmentStatus,
            RiskLevel riskLevel,
            LocalDateTime now
    ) {

        Objects.requireNonNull(now, "Current time is required.");

        // Restricted endpoints must never be automatically monitored.
        if (safetyLevel == ApiSafetyLevel.RESTRICTED) {
            return false;
        }

        // An endpoint with no monitoring history needs its initial check.
        if (lastCheckedAt == null) {
            return true;
        }

        Duration interval = getInterval(
                assessmentStatus,
                riskLevel
        );

        LocalDateTime nextCheckAt = lastCheckedAt.plus(interval);

        return !now.isBefore(nextCheckAt);
    }
}
