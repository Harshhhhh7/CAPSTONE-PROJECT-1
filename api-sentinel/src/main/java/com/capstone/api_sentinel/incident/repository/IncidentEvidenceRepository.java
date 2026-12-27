package com.capstone.api_sentinel.incident.repository;

import com.capstone.api_sentinel.incident.entity.IncidentEvidence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentEvidenceRepository
        extends JpaRepository<IncidentEvidence, Long> {

    List<IncidentEvidence>
    findByIncident_IdOrderByRecordedAtAsc(Long incidentId);

    boolean existsByIncident_IdAndMonitoringResult_Id(
            Long incidentId,
            Long monitoringResultId
    );
}