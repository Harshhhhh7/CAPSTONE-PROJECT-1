
package com.capstone.api_sentinel.alert.entity;

import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.user.entity.User;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "alerts",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_alert_recipient_incident_type",
                        columnNames = {
                                "recipient_user_id",
                                "incident_id",
                                "alert_type"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_alert_recipient_read",
                        columnList = "recipient_user_id, read_at"
                ),
                @Index(
                        name = "idx_alert_created_at",
                        columnList = "created_at"
                )
        }
)
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "recipient_user_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_alert_recipient"
            )
    )
    private User recipient;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "incident_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_alert_incident"
            )
    )
    private Incident incident;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "alert_type",
            nullable = false,
            length = 30
    )
    private AlertType alertType;

    @NotBlank
    @Size(max = 200)
    @Column(nullable = false, length = 200)
    private String title;

    @NotBlank
    @Size(max = 1000)
    @Column(nullable = false, length = 1000)
    private String message;

    @NotNull
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    protected Alert() {
        // Required by JPA
    }

    /**
     * Backward-compatible constructor.
     * Existing alert creation defaults to INCIDENT_DETECTED.
     */
    public Alert(
            User recipient,
            Incident incident,
            String title,
            String message
    ) {
        this(
                recipient,
                incident,
                AlertType.INCIDENT_DETECTED,
                title,
                message
        );
    }

    /**
     * Creates an alert with an explicitly specified type.
     */
    public Alert(
            User recipient,
            Incident incident,
            AlertType alertType,
            String title,
            String message
    ) {

        if (recipient == null || incident == null) {
            throw new IllegalArgumentException(
                    "Alert recipient and incident are required."
            );
        }

        if (alertType == null) {
            throw new IllegalArgumentException(
                    "Alert type is required."
            );
        }

        if (title == null || title.isBlank() || title.length() > 200) {
            throw new IllegalArgumentException(
                    "Alert title must contain between 1 and 200 characters."
            );
        }

        if (message == null || message.isBlank()
                || message.length() > 1000) {
            throw new IllegalArgumentException(
                    "Alert message must contain between 1 and 1000 characters."
            );
        }

        this.recipient = recipient;
        this.incident = incident;
        this.alertType = alertType;
        this.title = title.trim();
        this.message = message.trim();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public void markAsRead() {
        if (this.readAt == null) {
            this.readAt = LocalDateTime.now();
        }
    }

    public boolean isRead() {
        return readAt != null;
    }

    public Long getId() {
        return id;
    }

    public User getRecipient() {
        return recipient;
    }

    public Incident getIncident() {
        return incident;
    }

    public AlertType getAlertType() {
        return alertType;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getReadAt() {
        return readAt;
    }
}
