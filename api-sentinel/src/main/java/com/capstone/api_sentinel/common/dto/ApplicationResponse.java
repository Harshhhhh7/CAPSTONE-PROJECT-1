
package com.capstone.api_sentinel.common.dto;

import com.capstone.api_sentinel.application.entity.Application;

import java.time.LocalDateTime;

public record ApplicationResponse(
        Long id,
        String name,
        String baseUrl,
        String description,
        String status,
        Long ownerId,
        String ownerName,
        LocalDateTime authorizationConfirmedAt,
        LocalDateTime createdAt
) {

    public static ApplicationResponse from(Application application) {
        return new ApplicationResponse(
                application.getId(),
                application.getName(),
                application.getBaseUrl(),
                application.getDescription(),
                application.getStatus().name(),
                application.getOwner().getId(),
                application.getOwner().getFullName(),
                application.getAuthorizationConfirmedAt(),
                application.getCreatedAt()
        );
    }
}
