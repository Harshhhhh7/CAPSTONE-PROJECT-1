
package com.capstone.api_sentinel.discovery.repository;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApiEndpointRepository
        extends JpaRepository<ApiEndpoint, Long> {

    List<ApiEndpoint> findByApplication_Id(Long applicationId);

    List<ApiEndpoint> findByApplication_IdAndStatus(
            Long applicationId,
            ApiEndpointStatus status
    );

    Optional<ApiEndpoint> findByApplication_IdAndHttpMethodAndPath(
            Long applicationId,
            String httpMethod,
            String path
    );
    long countByApplication_Owner_Id(Long ownerId);
}
