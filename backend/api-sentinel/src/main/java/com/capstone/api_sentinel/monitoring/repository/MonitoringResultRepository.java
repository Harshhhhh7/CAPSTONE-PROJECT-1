
package com.capstone.api_sentinel.monitoring.repository;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.time.LocalDateTime;

public interface MonitoringResultRepository
        extends JpaRepository<MonitoringResult, Long> {

    // Retrieve the latest 20 monitoring attempts for an endpoint.
    List<MonitoringResult> findTop20ByEndpoint_IdOrderByCheckedAtDesc(
            Long endpointId
    );

    // Retrieve complete monitoring history for an endpoint.
    List<MonitoringResult> findByEndpoint_IdOrderByCheckedAtDesc(
            Long endpointId
    );

    List<MonitoringResult>
    findByEndpoint_Application_Owner_IdAndCheckedAtGreaterThanEqualOrderByCheckedAtAsc(
            Long ownerId,
            LocalDateTime startTime
    );

    List<MonitoringResult>
    findTop50ByEndpoint_Application_IdAndEndpoint_Application_Owner_IdOrderByCheckedAtDesc(
            Long applicationId,
            Long ownerId
    );


}
