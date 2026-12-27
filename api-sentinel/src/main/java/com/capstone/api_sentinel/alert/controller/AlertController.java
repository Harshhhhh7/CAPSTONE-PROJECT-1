
package com.capstone.api_sentinel.alert.controller;

import com.capstone.api_sentinel.alert.dto.AlertResponse;
import com.capstone.api_sentinel.alert.dto.UnreadAlertCountResponse;
import com.capstone.api_sentinel.alert.entity.Alert;
import com.capstone.api_sentinel.alert.service.AlertService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    /**
     * Returns all alerts belonging to the authenticated user.
     */
    @GetMapping
    public ResponseEntity<List<AlertResponse>> getMyAlerts() {

        List<AlertResponse> alerts =
                alertService.getMyAlerts()
                        .stream()
                        .map(AlertResponse::from)
                        .toList();

        return ResponseEntity.ok(alerts);
    }

    /**
     * Returns only unread alerts belonging to the authenticated user.
     */
    @GetMapping("/unread")
    public ResponseEntity<List<AlertResponse>> getMyUnreadAlerts() {

        List<AlertResponse> alerts =
                alertService.getMyUnreadAlerts()
                        .stream()
                        .map(AlertResponse::from)
                        .toList();

        return ResponseEntity.ok(alerts);
    }

    /**
     * Returns the unread alert count for the authenticated user.
     */
    @GetMapping("/unread/count")
    public ResponseEntity<UnreadAlertCountResponse> getUnreadAlertCount() {

        long unreadCount = alertService.getMyUnreadAlertCount();

        return ResponseEntity.ok(
                new UnreadAlertCountResponse(unreadCount)
        );
    }

    /**
     * Marks an alert as read if it belongs to the authenticated user.
     */
    @PatchMapping("/{alertId}/read")
    public ResponseEntity<Void> markAsRead(
            @PathVariable Long alertId) {

        alertService.markAsRead(alertId);

        return ResponseEntity.noContent().build();
    }
}
