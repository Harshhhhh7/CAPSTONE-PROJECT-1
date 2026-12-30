
package com.capstone.api_sentinel.risk.service;

import org.springframework.stereotype.Component;

@Component
public class ReliabilityRiskCalculator {

    public ReliabilityScore calculate(
            int totalChecks,
            int failedChecks,
            long averageResponseTimeMs,
            int consecutiveFailures
    ) {

        if (totalChecks < 5) {
            throw new IllegalArgumentException(
                    "At least 5 monitoring checks are required."
            );
        }

        if (failedChecks < 0 || failedChecks > totalChecks) {
            throw new IllegalArgumentException(
                    "Failed checks must be between 0 and total checks."
            );
        }

        if (averageResponseTimeMs < 0) {
            throw new IllegalArgumentException(
                    "Average response time cannot be negative."
            );
        }

        if (consecutiveFailures < 0) {
            throw new IllegalArgumentException(
                    "Consecutive failures cannot be negative."
            );
        }

        int failureRateScore = calculateFailureRateScore(
                totalChecks,
                failedChecks
        );

        int responseTimeScore = calculateResponseTimeScore(
                averageResponseTimeMs
        );

        int consecutiveFailureScore = calculateConsecutiveFailureScore(
                consecutiveFailures
        );

        int totalScore = failureRateScore
                + responseTimeScore
                + consecutiveFailureScore;

        return new ReliabilityScore(
                failureRateScore,
                responseTimeScore,
                consecutiveFailureScore,
                totalScore
        );
    }

    private int calculateFailureRateScore(
            int totalChecks,
            int failedChecks
    ) {

        double failureRate =
                (failedChecks * 100.0) / totalChecks;

        if (failureRate >= 50) {
            return 40;
        }

        if (failureRate >= 25) {
            return 30;
        }

        if (failureRate >= 10) {
            return 20;
        }

        if (failureRate >= 5) {
            return 10;
        }

        return 0;
    }

    private int calculateResponseTimeScore(
            long averageResponseTimeMs
    ) {

        if (averageResponseTimeMs > 5000) {
            return 20;
        }

        if (averageResponseTimeMs > 2000) {
            return 10;
        }

        if (averageResponseTimeMs >= 1000) {
            return 5;
        }

        return 0;
    }

    private int calculateConsecutiveFailureScore(
            int consecutiveFailures
    ) {

        if (consecutiveFailures >= 4) {
            return 10;
        }

        if (consecutiveFailures >= 2) {
            return 5;
        }

        return 0;
    }

    public record ReliabilityScore(
            int failureRateScore,
            int responseTimeScore,
            int consecutiveFailureScore,
            int totalScore
    ) {
    }
}
