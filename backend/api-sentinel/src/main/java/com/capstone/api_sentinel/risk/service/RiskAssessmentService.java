
package com.capstone.api_sentinel.risk.service;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.risk.dto.MonitoringStatistics;
import com.capstone.api_sentinel.risk.entity.RiskAssessment;
import com.capstone.api_sentinel.risk.repository.RiskAssessmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RiskAssessmentService {

    private static final int MINIMUM_CHECKS_FOR_ASSESSMENT = 5;
    private static final int MAXIMUM_CHECKS_CONSIDERED = 20;

    private final RiskAssessmentRepository riskAssessmentRepository;
    private final ReliabilityRiskCalculator reliabilityRiskCalculator;
    private final SecurityRiskCalculator securityRiskCalculator;

    public RiskAssessmentService(
            RiskAssessmentRepository riskAssessmentRepository,
            ReliabilityRiskCalculator reliabilityRiskCalculator,
            SecurityRiskCalculator securityRiskCalculator
    ) {
        this.riskAssessmentRepository = riskAssessmentRepository;
        this.reliabilityRiskCalculator = reliabilityRiskCalculator;
        this.securityRiskCalculator = securityRiskCalculator;
    }

    @Transactional
    public RiskAssessment assess(
            ApiEndpoint endpoint,
            MonitoringStatistics statistics
    ) {
        validateInput(endpoint, statistics);

        int totalChecks = statistics.totalChecks();

        if (totalChecks < MINIMUM_CHECKS_FOR_ASSESSMENT) {
            String explanation = String.format(
                    "Risk assessment is provisional because only %d valid " +
                            "monitoring checks are available. At least %d checks " +
                            "are required. No risk score has been assigned yet.",
                    totalChecks,
                    MINIMUM_CHECKS_FOR_ASSESSMENT
            );

            RiskAssessment assessment = RiskAssessment.provisional(
                    endpoint,
                    explanation,
                    totalChecks
            );

            return riskAssessmentRepository.save(assessment);
        }

        ReliabilityRiskCalculator.ReliabilityScore reliabilityScore =
                reliabilityRiskCalculator.calculate(
                        totalChecks,
                        statistics.failedChecks(),
                        statistics.averageResponseTimeMs(),
                        statistics.consecutiveFailures()
                );

        SecurityRiskCalculator.SecurityScore securityScore =
                securityRiskCalculator.calculate(
                        statistics.unauthorized401Count(),
                        statistics.forbidden403Count()
                );

        int totalRiskScore =
                reliabilityScore.totalScore() + securityScore.totalScore();

        String explanation = buildExplanation(
                statistics,
                reliabilityScore,
                securityScore,
                totalRiskScore
        );

        RiskAssessment assessment = RiskAssessment.assessed(
                endpoint,
                reliabilityScore.totalScore(),
                securityScore.totalScore(),
                totalChecks,
                explanation
        );

        return riskAssessmentRepository.save(assessment);
    }

    private void validateInput(
            ApiEndpoint endpoint,
            MonitoringStatistics statistics
    ) {
        if (endpoint == null) {
            throw new IllegalArgumentException("API endpoint cannot be null.");
        }

        if (statistics == null) {
            throw new IllegalArgumentException(
                    "Monitoring statistics cannot be null."
            );
        }

        if (statistics.totalChecks() < 0
                || statistics.totalChecks() > MAXIMUM_CHECKS_CONSIDERED) {
            throw new IllegalArgumentException(
                    "Total checks must be between 0 and 20."
            );
        }

        if (statistics.failedChecks() < 0
                || statistics.failedChecks() > statistics.totalChecks()) {
            throw new IllegalArgumentException(
                    "Failed checks must be between 0 and total checks."
            );
        }

        if (statistics.averageResponseTimeMs() < 0) {
            throw new IllegalArgumentException(
                    "Average response time cannot be negative."
            );
        }

        if (statistics.consecutiveFailures() < 0
                || statistics.consecutiveFailures() > statistics.totalChecks()) {
            throw new IllegalArgumentException(
                    "Consecutive failures must be between 0 and total checks."
            );
        }

        if (statistics.unauthorized401Count() < 0
                || statistics.unauthorized401Count() > MAXIMUM_CHECKS_CONSIDERED) {
            throw new IllegalArgumentException(
                    "HTTP 401 count must be between 0 and 20."
            );
        }

        if (statistics.forbidden403Count() < 0
                || statistics.forbidden403Count() > MAXIMUM_CHECKS_CONSIDERED) {
            throw new IllegalArgumentException(
                    "HTTP 403 count must be between 0 and 20."
            );
        }
    }

    private String buildExplanation(
            MonitoringStatistics statistics,
            ReliabilityRiskCalculator.ReliabilityScore reliability,
            SecurityRiskCalculator.SecurityScore security,
            int totalRiskScore
    ) {
        double failureRate = statistics.totalChecks() == 0
                ? 0
                : statistics.failedChecks() * 100.0 / statistics.totalChecks();

        return String.format(
                "Operational risk score: %d/100. " +
                        "Reliability risk: %d/70 " +
                        "(failure rate: %.2f%%, score: %d/40; " +
                        "average response time: %d ms, score: %d/20; " +
                        "consecutive failures: %d, score: %d/10). " +
                        "Security signals: HTTP 401 count %d, score %d/15; " +
                        "HTTP 403 count %d, score %d/15. " +
                        "Security signals indicate suspicious activity only " +
                        "and do not confirm an attack.",
                totalRiskScore,
                reliability.totalScore(),
                failureRate,
                reliability.failureRateScore(),
                statistics.averageResponseTimeMs(),
                reliability.responseTimeScore(),
                statistics.consecutiveFailures(),
                reliability.consecutiveFailureScore(),
                statistics.unauthorized401Count(),
                security.unauthorized401Score(),
                statistics.forbidden403Count(),
                security.forbidden403Score()
        );
    }
}
