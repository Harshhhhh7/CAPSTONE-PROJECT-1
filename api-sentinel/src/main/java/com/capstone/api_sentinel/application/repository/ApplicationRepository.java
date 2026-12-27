
package com.capstone.api_sentinel.application.repository;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ApplicationRepository
        extends JpaRepository<Application, Long> {

    List<Application> findAllByOwner_Id(Long ownerId);

    List<Application> findAllByStatus(ApplicationStatus status);

    long countByOwner_Id(Long ownerId);

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
            FROM Application a
            WHERE a.owner.id = :ownerId
            AND LOWER(TRIM(a.name)) = LOWER(TRIM(:name))
            """)
    boolean existsByOwnerIdAndNameIgnoreCase(
            @Param("ownerId") Long ownerId,
            @Param("name") String name
    );
}
