
package com.capstone.api_sentinel.incident.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "incident_analyses",
        indexes = {
                @Index(
                        name = "idx_incident_analysis_incident",
                        columnList = "incident_id",
                        unique = true
                )
        }
)
public class IncidentAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "incident_id",
            nullable = false,
            unique = true,
            foreignKey = @ForeignKey(
                    name = "fk_incident_analysis_incident"
            )
    )
    private Incident incident;

    @NotBlank
    @Size(max = 1000)
    @Column(nullable = false, length = 1000)
    private String summary;

    @NotBlank
    @Size(max = 1000)
    @Column(name = "possible_cause", nullable = false, length = 1000)
    private String possibleCause;

    @NotBlank
    @Size(max = 1000)
    @Column(name = "recommended_action", nullable = false, length = 1000)
    private String recommendedAction;

    @NotBlank
    @Size(max = 1000)
    @Column(name = "evidence_summary", nullable = false, length = 1000)
    private String evidenceSummary;

    @NotNull
    @Column(name = "analyzed_at", nullable = false)
    private LocalDateTime analyzedAt;

    protected IncidentAnalysis() {
        // Required by JPA
    }

    public IncidentAnalysis(
            Incident incident,
            String summary,
            String possibleCause,
            String recommendedAction,
            String evidenceSummary
    ) {
        if (incident == null) {
            throw new IllegalArgumentException(
                    "Incident cannot be null."
            );
        }

        this.incident = incident;
        updateAnalysis(
                summary,
                possibleCause,
                recommendedAction,
                evidenceSummary
        );
    }

    public void updateAnalysis(
            String summary,
            String possibleCause,
            String recommendedAction,
            String evidenceSummary
    ) {
        this.summary = validateText(summary, "Summary");
        this.possibleCause = validateText(possibleCause, "Possible cause");
        this.recommendedAction = validateText(
                recommendedAction,
                "Recommended action"
        );
        this.evidenceSummary = validateText(
                evidenceSummary,
                "Evidence summary"
        );

        this.analyzedAt = LocalDateTime.now();
    }

    private String validateText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required."
            );
        }

        String trimmedValue = value.trim();

        if (trimmedValue.length() > 1000) {
            throw new IllegalArgumentException(
                    fieldName + " cannot exceed 1000 characters."
            );
        }

        return trimmedValue;
    }

    public Long getId() {
        return id;
    }

    public Incident getIncident() {
        return incident;
    }

    public String getSummary() {
        return summary;
    }

    public String getPossibleCause() {
        return possibleCause;
    }

    public String getRecommendedAction() {
        return recommendedAction;
    }

    public String getEvidenceSummary() {
        return evidenceSummary;
    }

    public LocalDateTime getAnalyzedAt() {
        return analyzedAt;
    }
}
