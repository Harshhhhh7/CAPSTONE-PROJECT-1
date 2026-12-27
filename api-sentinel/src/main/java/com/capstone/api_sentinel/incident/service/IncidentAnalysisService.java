
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.incident.entity.IncidentAnalysis;
import com.capstone.api_sentinel.incident.entity.IncidentEvidence;
import com.capstone.api_sentinel.incident.repository.IncidentAnalysisRepository;
import com.capstone.api_sentinel.incident.repository.IncidentEvidenceRepository;
import com.capstone.api_sentinel.incident.repository.IncidentRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IncidentAnalysisService {

    private final IncidentRepository incidentRepository;
    private final IncidentEvidenceRepository evidenceRepository;
    private final IncidentAnalysisRepository analysisRepository;
    private final IncidentCauseAnalyzer causeAnalyzer;

    public IncidentAnalysisService(
            IncidentRepository incidentRepository,
            IncidentEvidenceRepository evidenceRepository,
            IncidentAnalysisRepository analysisRepository,
            IncidentCauseAnalyzer causeAnalyzer
    ) {
        this.incidentRepository = incidentRepository;
        this.evidenceRepository = evidenceRepository;
        this.analysisRepository = analysisRepository;
        this.causeAnalyzer = causeAnalyzer;
    }

    @Transactional
    public IncidentAnalysis analyzeIncident(Long incidentId) {

        if (incidentId == null || incidentId <= 0) {
            throw new IllegalArgumentException(
                    "A valid incident ID is required."
            );
        }

        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Incident not found: " + incidentId
                ));

        List<IncidentEvidence> evidence =
                evidenceRepository.findByIncident_IdOrderByRecordedAtAsc(
                        incidentId
                );

        IncidentCauseAnalyzer.AnalysisContent content =
                causeAnalyzer.analyze(incident, evidence);

        IncidentAnalysis analysis = analysisRepository
                .findByIncident_Id(incidentId)
                .orElse(null);

        if (analysis == null) {

            analysis = new IncidentAnalysis(
                    incident,
                    content.summary(),
                    content.possibleCause(),
                    content.recommendedAction(),
                    content.evidenceSummary()
            );

        } else {

            analysis.updateAnalysis(
                    content.summary(),
                    content.possibleCause(),
                    content.recommendedAction(),
                    content.evidenceSummary()
            );
        }

        return analysisRepository.save(analysis);
    }
}
