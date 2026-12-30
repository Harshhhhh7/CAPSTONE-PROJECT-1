package com.capstone.api_sentinel.web.dto;

public record DashboardIncident(
        String title,
        String incidentType,
        String severity,
        String status,
        String detectedAt
) {
}