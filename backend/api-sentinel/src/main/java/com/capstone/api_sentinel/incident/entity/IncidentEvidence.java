
package com.capstone.api_sentinel.incident.entity;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "incident_evidence",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_incident_evidence_result",
                        columnNames = {
                                "incident_id",
                                "monitoring_result_id"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_incident_evidence_incident",
                        columnList = "incident_id"
                )
        }
)
public class IncidentEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "incident_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_incident_evidence_incident"
            )
    )
    private Incident incident;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "monitoring_result_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_incident_evidence_monitoring_result"
            )
    )
    private MonitoringResult monitoringResult;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_type", nullable = false, length = 40)
    private IncidentEvidenceType evidenceType;

    @NotBlank
    @Size(max = 1000)
    @Column(nullable = false, length = 1000)
    private String explanation;

    @NotNull
    @Column(name = "recorded_at", nullable = false, updatable = false)
    private LocalDateTime recordedAt;

    protected IncidentEvidence() {
        // Required by JPA
    }

    private IncidentEvidence(
            Incident incident,
            MonitoringResult monitoringResult,
            IncidentEvidenceType evidenceType,
            String explanation
    ) {
        this.incident = incident;
        this.monitoringResult = monitoringResult;
        this.evidenceType = evidenceType;
        this.explanation = explanation;
        this.recordedAt = LocalDateTime.now();
    }

    public static IncidentEvidence create(
            Incident incident,
            MonitoringResult monitoringResult,
            IncidentEvidenceType evidenceType,
            String explanation
    ) {

        if (incident == null) {
            throw new IllegalArgumentException(
                    "Incident cannot be null."
            );
        }

        if (monitoringResult == null) {
            throw new IllegalArgumentException(
                    "Monitoring result cannot be null."
            );
        }

        if (evidenceType == null) {
            throw new IllegalArgumentException(
                    "Evidence type cannot be null."
            );
        }

        if (explanation == null || explanation.isBlank()) {
            throw new IllegalArgumentException(
                    "Evidence explanation is required."
            );
        }

        if (explanation.length() > 1000) {
            throw new IllegalArgumentException(
                    "Evidence explanation cannot exceed 1000 characters."
            );
        }

        if (incident.getEndpoint().getId() == null
                || monitoringResult.getEndpoint().getId() == null
                || !incident.getEndpoint().getId().equals(
                monitoringResult.getEndpoint().getId()
        )) {
            throw new IllegalArgumentException(
                    "Monitoring result must belong to the incident endpoint."
            );
        }

        return new IncidentEvidence(
                incident,
                monitoringResult,
                evidenceType,
                explanation.trim()
        );
    }

    public Long getId() {
        return id;
    }

    public Incident getIncident() {
        return incident;
    }

    public MonitoringResult getMonitoringResult() {
        return monitoringResult;
    }

    public IncidentEvidenceType getEvidenceType() {
        return evidenceType;
    }

    public String getExplanation() {
        return explanation;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }
}
