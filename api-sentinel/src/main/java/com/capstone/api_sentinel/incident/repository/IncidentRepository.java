package com.capstone.api_sentinel.incident.repository;

import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.incident.entity.IncidentStatus;
import com.capstone.api_sentinel.incident.entity.IncidentType;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IncidentRepository
        extends JpaRepository<Incident, Long> {

    Optional<Incident>
    findFirstByEndpoint_IdAndIncidentTypeAndStatusInOrderByDetectedAtDesc(
            Long endpointId,
            IncidentType incidentType,
            Collection<IncidentStatus> statuses
    );

    List<Incident> findByEndpoint_IdAndStatusInOrderByDetectedAtDesc(
            Long endpointId,
            Collection<IncidentStatus> statuses
    );

    List<Incident> findByApplication_IdOrderByDetectedAtDesc(
            Long applicationId
    );

    List<Incident> findByEndpoint_IdOrderByDetectedAtDesc(
            Long endpointId
    );

    List<Incident> findByStatusOrderByDetectedAtDesc(
            IncidentStatus status
    );
    long countByApplication_Owner_IdAndStatusIn(
            Long ownerId,
            Collection<IncidentStatus> statuses
    );
    List<Incident> findTop5ByApplication_Owner_IdOrderByDetectedAtDesc(
            Long ownerId
    );
    List<Incident> findByApplication_Owner_IdOrderByDetectedAtDesc(
            Long ownerId
    );
}