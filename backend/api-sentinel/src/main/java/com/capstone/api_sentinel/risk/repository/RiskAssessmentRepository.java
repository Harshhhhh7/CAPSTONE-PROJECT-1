package com.capstone.api_sentinel.risk.repository;

import com.capstone.api_sentinel.risk.entity.RiskAssessment;
import com.capstone.api_sentinel.risk.entity.RiskAssessmentStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RiskAssessmentRepository
        extends JpaRepository<RiskAssessment, Long> {

    // Retrieve the latest risk assessment for an endpoint.
    Optional<RiskAssessment> findTopByEndpoint_IdOrderByAssessedAtDesc(
            Long endpointId
    );

    // Retrieve complete risk assessment history.
    List<RiskAssessment> findByEndpoint_IdOrderByAssessedAtDesc(
            Long endpointId
    );

    // Count the latest assessed risk level for each endpoint owned by a user.
    @Query("""
            SELECT assessment.riskLevel, COUNT(assessment)
            FROM RiskAssessment assessment
            WHERE assessment.endpoint.application.owner.id = :ownerId
              AND assessment.status = :assessedStatus
              AND assessment.id = (
                  SELECT MAX(latest.id)
                  FROM RiskAssessment latest
                  WHERE latest.endpoint.id = assessment.endpoint.id
              )
              AND assessment.riskLevel IS NOT NULL
            GROUP BY assessment.riskLevel
            """)
    List<Object[]> countLatestRiskLevelsByOwner(
            @Param("ownerId") Long ownerId,
            @Param("assessedStatus") RiskAssessmentStatus assessedStatus
    );
}