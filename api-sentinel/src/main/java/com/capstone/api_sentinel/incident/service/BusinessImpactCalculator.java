
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.incident.entity.BusinessImpactLevel;
import com.capstone.api_sentinel.incident.entity.IncidentSeverity;
import org.springframework.stereotype.Component;

@Component
public class BusinessImpactCalculator {

    public BusinessImpactAssessment calculate(
            BusinessPriority businessPriority,
            IncidentSeverity incidentSeverity
    ) {

        if (businessPriority == null || incidentSeverity == null) {
            throw new IllegalArgumentException(
                    "Business priority and incident severity are required."
            );
        }

        int priorityScore = getPriorityScore(businessPriority);
        int severityScore = getSeverityScore(incidentSeverity);

        int impactScore = priorityScore * severityScore;

        BusinessImpactLevel impactLevel = determineImpactLevel(impactScore);

        String explanation = buildExplanation(
                businessPriority,
                incidentSeverity,
                impactScore,
                impactLevel
        );

        return new BusinessImpactAssessment(
                impactScore,
                impactLevel,
                explanation
        );
    }

    private int getPriorityScore(BusinessPriority priority) {
        return switch (priority) {
            case LOW -> 1;
            case MEDIUM -> 2;
            case HIGH -> 3;
            case CRITICAL -> 4;
        };
    }

    private int getSeverityScore(IncidentSeverity severity) {
        return switch (severity) {
            case LOW -> 1;
            case MEDIUM -> 2;
            case HIGH -> 3;
            case CRITICAL -> 4;
        };
    }

    private BusinessImpactLevel determineImpactLevel(int score) {

        if (score <= 3) {
            return BusinessImpactLevel.LOW;
        }

        if (score <= 7) {
            return BusinessImpactLevel.MEDIUM;
        }

        if (score <= 11) {
            return BusinessImpactLevel.HIGH;
        }

        return BusinessImpactLevel.CRITICAL;
    }

    private String buildExplanation(
            BusinessPriority priority,
            IncidentSeverity severity,
            int score,
            BusinessImpactLevel level
    ) {
        return "Business impact is " + level
                + " because a " + severity
                + "-severity incident affects a "
                + priority + "-priority API. "
                + "Calculated impact score: " + score + " out of 16.";
    }

    public record BusinessImpactAssessment(
            int score,
            BusinessImpactLevel level,
            String explanation
    ) {
    }
}
