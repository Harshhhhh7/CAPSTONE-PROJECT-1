
package com.capstone.api_sentinel.alert.dto;

import com.capstone.api_sentinel.alert.entity.Alert;
import com.capstone.api_sentinel.alert.entity.AlertType;

import java.time.LocalDateTime;

public record AlertResponse(
        Long id,
        Long incidentId,
        AlertType alertType,
        String title,
        String message,
        LocalDateTime createdAt,
        LocalDateTime readAt,
        boolean read
) {

    public static AlertResponse from(Alert alert) {

        return new AlertResponse(
                alert.getId(),
                alert.getIncident().getId(),
                alert.getAlertType(),
                alert.getTitle(),
                alert.getMessage(),
                alert.getCreatedAt(),
                alert.getReadAt(),
                alert.isRead()
        );
    }
}
