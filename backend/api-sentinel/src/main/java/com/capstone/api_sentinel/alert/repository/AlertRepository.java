
package com.capstone.api_sentinel.alert.repository;

import com.capstone.api_sentinel.alert.entity.Alert;
import com.capstone.api_sentinel.alert.entity.AlertType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findByRecipient_IdOrderByCreatedAtDesc(Long userId);

    List<Alert> findByRecipient_IdAndReadAtIsNullOrderByCreatedAtDesc(
            Long userId
    );

    long countByRecipient_IdAndReadAtIsNull(Long userId);

    Optional<Alert> findByIdAndRecipient_Id(Long alertId, Long userId);

    boolean existsByRecipient_IdAndIncident_IdAndAlertType(
            Long userId,
            Long incidentId,
            AlertType alertType
    );

}
