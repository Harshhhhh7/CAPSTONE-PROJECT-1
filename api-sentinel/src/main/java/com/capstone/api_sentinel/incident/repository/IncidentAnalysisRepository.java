
package com.capstone.api_sentinel.incident.repository;

import com.capstone.api_sentinel.incident.entity.IncidentAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IncidentAnalysisRepository
        extends JpaRepository<IncidentAnalysis, Long> {

    Optional<IncidentAnalysis> findByIncident_Id(Long incidentId);
}
