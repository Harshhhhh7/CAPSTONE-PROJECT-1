
package com.capstone.api_sentinel.incident.entity;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "incidents",
        indexes = {
                @Index(
                        name = "idx_incident_application",
                        columnList = "application_id"
                ),
                @Index(
                        name = "idx_incident_endpoint_status",
                        columnList = "endpoint_id, status"
                ),
                @Index(
                        name = "idx_incident_detected_at",
                        columnList = "detected_at"
                )
        }
)
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "application_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_incident_application"
            )
    )
    private Application application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "endpoint_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_incident_endpoint"
            )
    )
    private ApiEndpoint endpoint;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private IncidentType incidentType;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IncidentSeverity severity;

    // Business impact assessment
    @Column(name = "business_impact_score")
    private Integer businessImpactScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "business_impact_level", length = 20)
    private BusinessImpactLevel businessImpactLevel;

    @Size(max = 500)
    @Column(name = "business_impact_explanation", length = 500)
    private String businessImpactExplanation;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IncidentStatus status = IncidentStatus.OPEN;

    @NotBlank
    @Size(max = 200)
    @Column(nullable = false, length = 200)
    private String title;

    @Size(max = 2000)
    @Column(length = 2000)
    private String description;

    @NotNull
    @Column(name = "detected_at", nullable = false)
    private LocalDateTime detectedAt;

    @NotNull
    @Column(name = "last_observed_at", nullable = false)
    private LocalDateTime lastObservedAt;

    @NotNull
    @Min(1)
    @Column(name = "occurrence_count", nullable = false)
    private Integer occurrenceCount = 1;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    protected Incident() {
        // Required by JPA
    }

    public Incident(
            Application application,
            ApiEndpoint endpoint,
            IncidentType incidentType,
            IncidentSeverity severity,
            String title,
            String description
    ) {
        this.application = application;
        this.endpoint = endpoint;
        this.incidentType = incidentType;
        this.severity = severity;
        this.title = title;
        this.description = description;
        this.status = IncidentStatus.OPEN;
        this.occurrenceCount = 1;

        LocalDateTime now = LocalDateTime.now();
        this.detectedAt = now;
        this.lastObservedAt = now;
    }

    public void recordOccurrence(
            IncidentSeverity updatedSeverity,
            String updatedDescription,
            LocalDateTime observedAt
    ) {
        if (this.status == IncidentStatus.RESOLVED) {
            throw new IllegalStateException(
                    "A resolved incident cannot receive new occurrences."
            );
        }

        if (observedAt == null) {
            throw new IllegalArgumentException(
                    "Observation time is required."
            );
        }

        if (observedAt.isBefore(this.lastObservedAt)) {
            throw new IllegalArgumentException(
                    "Observation time cannot be before the last observation."
            );
        }

        this.occurrenceCount++;

        if (updatedSeverity != null) {
            this.severity = updatedSeverity;
        }

        if (updatedDescription != null && !updatedDescription.isBlank()) {
            this.description = updatedDescription;
        }

        this.lastObservedAt = observedAt;
    }

    public void updateBusinessImpact(
            Integer score,
            BusinessImpactLevel level,
            String explanation
    ) {
        if (score == null || score < 1 || score > 16) {
            throw new IllegalArgumentException(
                    "Business impact score must be between 1 and 16."
            );
        }

        if (level == null) {
            throw new IllegalArgumentException(
                    "Business impact level is required."
            );
        }

        if (explanation == null
                || explanation.isBlank()
                || explanation.length() > 500) {
            throw new IllegalArgumentException(
                    "A valid business impact explanation is required."
            );
        }

        this.businessImpactScore = score;
        this.businessImpactLevel = level;
        this.businessImpactExplanation = explanation.trim();
    }

    public void acknowledge() {
        if (this.status != IncidentStatus.OPEN) {
            throw new IllegalStateException(
                    "Only open incidents can be acknowledged."
            );
        }

        this.status = IncidentStatus.ACKNOWLEDGED;
    }

    public void resolve(LocalDateTime resolvedAt) {
        if (this.status == IncidentStatus.RESOLVED) {
            throw new IllegalStateException(
                    "Incident is already resolved."
            );
        }

        if (resolvedAt == null || resolvedAt.isBefore(this.lastObservedAt)) {
            throw new IllegalArgumentException(
                    "Resolution time must not be before the last observation."
            );
        }

        this.status = IncidentStatus.RESOLVED;
        this.resolvedAt = resolvedAt;
    }

    public Long getId() {
        return id;
    }

    public Application getApplication() {
        return application;
    }

    public ApiEndpoint getEndpoint() {
        return endpoint;
    }

    public IncidentType getIncidentType() {
        return incidentType;
    }

    public IncidentSeverity getSeverity() {
        return severity;
    }

    public Integer getBusinessImpactScore() {
        return businessImpactScore;
    }

    public BusinessImpactLevel getBusinessImpactLevel() {
        return businessImpactLevel;
    }

    public String getBusinessImpactExplanation() {
        return businessImpactExplanation;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getDetectedAt() {
        return detectedAt;
    }

    public LocalDateTime getLastObservedAt() {
        return lastObservedAt;
    }

    public Integer getOccurrenceCount() {
        return occurrenceCount;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }
}
