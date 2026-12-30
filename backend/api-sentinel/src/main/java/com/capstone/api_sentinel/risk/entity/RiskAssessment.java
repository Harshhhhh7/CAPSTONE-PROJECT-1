
package com.capstone.api_sentinel.risk.entity;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "risk_assessments")
public class RiskAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "api_endpoint_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_risk_assessment_endpoint")
    )
    private ApiEndpoint endpoint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RiskAssessmentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private RiskLevel riskLevel;

    private Integer reliabilityScore;

    private Integer securityScore;

    private Integer totalScore;

    @Column(nullable = false)
    private int monitoringChecksConsidered;

    @Column(nullable = false, length = 1000)
    private String explanation;

    @Column(nullable = false, updatable = false)
    private LocalDateTime assessedAt;

    protected RiskAssessment() {
        // Required by JPA
    }

    private RiskAssessment(
            ApiEndpoint endpoint,
            RiskAssessmentStatus status,
            RiskLevel riskLevel,
            Integer reliabilityScore,
            Integer securityScore,
            Integer totalScore,
            int monitoringChecksConsidered,
            String explanation
    ) {
        this.endpoint = Objects.requireNonNull(endpoint);
        this.status = Objects.requireNonNull(status);
        this.riskLevel = riskLevel;
        this.reliabilityScore = reliabilityScore;
        this.securityScore = securityScore;
        this.totalScore = totalScore;
        this.monitoringChecksConsidered = monitoringChecksConsidered;
        this.explanation = Objects.requireNonNull(explanation);
        this.assessedAt = LocalDateTime.now();
    }

    public static RiskAssessment provisional(
            ApiEndpoint endpoint,
            String explanation,
            int monitoringChecksConsidered
    ) {
        if (monitoringChecksConsidered < 0) {
            throw new IllegalArgumentException(
                    "Monitoring check count cannot be negative."
            );
        }

        return new RiskAssessment(
                endpoint,
                RiskAssessmentStatus.PROVISIONAL,
                null,
                null,
                null,
                null,
                monitoringChecksConsidered,
                explanation
        );
    }

    public static RiskAssessment assessed(
            ApiEndpoint endpoint,
            int reliabilityScore,
            int securityScore,
            int monitoringChecksConsidered,
            String explanation
    ) {
        if (reliabilityScore < 0 || reliabilityScore > 70) {
            throw new IllegalArgumentException(
                    "Reliability score must be between 0 and 70."
            );
        }

        if (securityScore < 0 || securityScore > 30) {
            throw new IllegalArgumentException(
                    "Security score must be between 0 and 30."
            );
        }

        if (monitoringChecksConsidered < 5) {
            throw new IllegalArgumentException(
                    "At least 5 monitoring checks are required."
            );
        }

        int totalScore = reliabilityScore + securityScore;

        return new RiskAssessment(
                endpoint,
                RiskAssessmentStatus.ASSESSED,
                determineRiskLevel(totalScore),
                reliabilityScore,
                securityScore,
                totalScore,
                monitoringChecksConsidered,
                explanation
        );
    }

    private static RiskLevel determineRiskLevel(int score) {

        if (score >= 75) {
            return RiskLevel.CRITICAL;
        }

        if (score >= 50) {
            return RiskLevel.HIGH;
        }

        if (score >= 25) {
            return RiskLevel.MEDIUM;
        }

        return RiskLevel.LOW;
    }

    @PrePersist
    protected void onCreate() {
        if (assessedAt == null) {
            assessedAt = LocalDateTime.now();
        }
    }

    // Getters

    public Long getId() {
        return id;
    }

    public ApiEndpoint getEndpoint() {
        return endpoint;
    }

    public RiskAssessmentStatus getStatus() {
        return status;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public Integer getReliabilityScore() {
        return reliabilityScore;
    }

    public Integer getSecurityScore() {
        return securityScore;
    }

    public Integer getTotalScore() {
        return totalScore;
    }

    public int getMonitoringChecksConsidered() {
        return monitoringChecksConsidered;
    }

    public String getExplanation() {
        return explanation;
    }

    public LocalDateTime getAssessedAt() {
        return assessedAt;
    }
}
