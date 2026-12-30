
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.incident.entity.IncidentSeverity;
import com.capstone.api_sentinel.incident.entity.IncidentType;
import org.springframework.stereotype.Component;

@Component
public class IncidentSeverityPolicy {

    public IncidentSeverity determineSeverity(
            IncidentType incidentType,
            BusinessPriority businessPriority) {

        if (incidentType == null || businessPriority == null) {
            throw new IllegalArgumentException(
                    "Incident type and business priority cannot be null"
            );
        }

        return switch (incidentType) {

            case AVAILABILITY -> switch (businessPriority) {
                case CRITICAL -> IncidentSeverity.CRITICAL;
                case HIGH -> IncidentSeverity.HIGH;
                case MEDIUM -> IncidentSeverity.MEDIUM;
                case LOW -> IncidentSeverity.LOW;
            };

            case PERFORMANCE, SECURITY_SIGNAL -> switch (businessPriority) {
                case CRITICAL, HIGH -> IncidentSeverity.HIGH;
                case MEDIUM -> IncidentSeverity.MEDIUM;
                case LOW -> IncidentSeverity.LOW;
            };
        };
    }
}
