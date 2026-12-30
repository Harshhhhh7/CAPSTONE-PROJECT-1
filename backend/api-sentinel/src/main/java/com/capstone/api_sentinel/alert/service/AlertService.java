
package com.capstone.api_sentinel.alert.service;

import com.capstone.api_sentinel.alert.entity.Alert;
import com.capstone.api_sentinel.alert.entity.AlertType;
import com.capstone.api_sentinel.alert.repository.AlertRepository;
import com.capstone.api_sentinel.auth.service.CurrentUserService;
import com.capstone.api_sentinel.common.exception.ResourceNotFoundException;
import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.user.entity.User;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class AlertService {

    private final AlertRepository alertRepository;
    private final CurrentUserService currentUserService;

    public AlertService(
            AlertRepository alertRepository,
            CurrentUserService currentUserService
    ) {
        this.alertRepository = alertRepository;
        this.currentUserService = currentUserService;
    }

    /**
     * Returns all alerts belonging to the authenticated user.
     */
    public List<Alert> getMyAlerts() {

        Long userId = currentUserService.getCurrentUserId();

        return alertRepository
                .findByRecipient_IdOrderByCreatedAtDesc(userId);
    }

    /**
     * Returns unread alerts belonging to the authenticated user.
     */
    public List<Alert> getMyUnreadAlerts() {

        Long userId = currentUserService.getCurrentUserId();

        return alertRepository
                .findByRecipient_IdAndReadAtIsNullOrderByCreatedAtDesc(
                        userId
                );
    }

    /**
     * Returns the unread alert count for the authenticated user.
     */
    public long getMyUnreadAlertCount() {

        Long userId = currentUserService.getCurrentUserId();

        return alertRepository
                .countByRecipient_IdAndReadAtIsNull(userId);
    }

    /**
     * Marks an alert as read only if it belongs to the authenticated user.
     */
    @Transactional
    public void markAsRead(Long alertId) {

        if (alertId == null || alertId <= 0) {
            throw new IllegalArgumentException(
                    "A valid alert ID is required."
            );
        }

        Long userId = currentUserService.getCurrentUserId();

        Alert alert = alertRepository
                .findByIdAndRecipient_Id(alertId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Alert not found."
                        )
                );

        alert.markAsRead();
    }

    /**
     * Backward-compatible method.
     * Existing calls create INCIDENT_DETECTED alerts.
     */
    @Transactional
    public Alert createAlertForIncident(
            Incident incident,
            String title,
            String message
    ) {
        return createAlertForIncident(
                incident,
                AlertType.INCIDENT_DETECTED,
                title,
                message
        );
    }

    /**
     * Creates one alert of the specified type for the application's owner.
     * Duplicate alerts of the same type are ignored.
     */
    @Transactional
    public Alert createAlertForIncident(
            Incident incident,
            AlertType alertType,
            String title,
            String message
    ) {

        if (incident == null || incident.getId() == null) {
            throw new IllegalArgumentException(
                    "A persisted incident is required."
            );
        }

        if (alertType == null) {
            throw new IllegalArgumentException(
                    "Alert type is required."
            );
        }

        if (incident.getApplication() == null
                || incident.getApplication().getOwner() == null) {
            throw new IllegalStateException(
                    "Incident application owner could not be determined."
            );
        }

        User recipient = incident.getApplication().getOwner();

        boolean alreadyExists =
                alertRepository.existsByRecipient_IdAndIncident_IdAndAlertType(
                        recipient.getId(),
                        incident.getId(),
                        alertType
                );

        if (alreadyExists) {
            return null;
        }

        Alert alert = new Alert(
                recipient,
                incident,
                alertType,
                title,
                message
        );

        return alertRepository.save(alert);
    }
}
