
package com.capstone.api_sentinel.alert.service;

import com.capstone.api_sentinel.alert.entity.Alert;
import com.capstone.api_sentinel.alert.entity.AlertType;
import com.capstone.api_sentinel.alert.repository.AlertRepository;
import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.auth.service.CurrentUserService;
import com.capstone.api_sentinel.common.exception.ResourceNotFoundException;
import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.user.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private CurrentUserService currentUserService;

    private AlertService alertService;

    private static final Long USER_ID = 10L;
    private static final Long ALERT_ID = 20L;
    private static final Long INCIDENT_ID = 30L;

    @BeforeEach
    void setUp() {
        alertService = new AlertService(
                alertRepository,
                currentUserService
        );
    }

    @Test
    void shouldReturnAlertsForAuthenticatedUser() {

        when(currentUserService.getCurrentUserId())
                .thenReturn(USER_ID);

        List<Alert> alerts = List.of(mock(Alert.class));

        when(alertRepository.findByRecipient_IdOrderByCreatedAtDesc(USER_ID))
                .thenReturn(alerts);

        List<Alert> result = alertService.getMyAlerts();

        assertEquals(alerts, result);

        verify(alertRepository)
                .findByRecipient_IdOrderByCreatedAtDesc(USER_ID);
    }

    @Test
    void shouldReturnUnreadAlertsForAuthenticatedUser() {

        when(currentUserService.getCurrentUserId())
                .thenReturn(USER_ID);

        List<Alert> alerts = List.of(mock(Alert.class));

        when(alertRepository.findByRecipient_IdAndReadAtIsNullOrderByCreatedAtDesc(USER_ID))
                .thenReturn(alerts);

        List<Alert> result = alertService.getMyUnreadAlerts();

        assertEquals(alerts, result);

        verify(alertRepository)
                .findByRecipient_IdAndReadAtIsNullOrderByCreatedAtDesc(USER_ID);
    }

    @Test
    void shouldReturnUnreadAlertCountForAuthenticatedUser() {

        when(currentUserService.getCurrentUserId())
                .thenReturn(USER_ID);

        when(alertRepository.countByRecipient_IdAndReadAtIsNull(USER_ID))
                .thenReturn(5L);

        long result = alertService.getMyUnreadAlertCount();

        assertEquals(5L, result);

        verify(alertRepository)
                .countByRecipient_IdAndReadAtIsNull(USER_ID);
    }

    @Test
    void shouldMarkOwnAlertAsRead() {

        when(currentUserService.getCurrentUserId())
                .thenReturn(USER_ID);

        User recipient = mock(User.class);
        Incident incident = mock(Incident.class);

        Alert alert = new Alert(
                recipient,
                incident,
                AlertType.INCIDENT_DETECTED,
                "API unavailable",
                "The monitored API is experiencing failures."
        );

        when(alertRepository.findByIdAndRecipient_Id(ALERT_ID, USER_ID))
                .thenReturn(Optional.of(alert));

        alertService.markAsRead(ALERT_ID);

        assertTrue(alert.isRead());
        assertNotNull(alert.getReadAt());

        verify(alertRepository)
                .findByIdAndRecipient_Id(ALERT_ID, USER_ID);
    }

    @Test
    void shouldRejectMarkingAlertThatDoesNotBelongToUser() {

        when(currentUserService.getCurrentUserId())
                .thenReturn(USER_ID);

        when(alertRepository.findByIdAndRecipient_Id(ALERT_ID, USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> alertService.markAsRead(ALERT_ID)
        );
    }

    @Test
    void shouldRejectInvalidAlertId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> alertService.markAsRead(null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> alertService.markAsRead(0L)
        );

        verifyNoInteractions(alertRepository);
        verifyNoInteractions(currentUserService);
    }

    @Test
    void shouldNotCreateDuplicateDetectionAlert() {

        User recipient = mock(User.class);
        Application application = mock(Application.class);
        Incident incident = mock(Incident.class);

        when(incident.getId()).thenReturn(INCIDENT_ID);
        when(incident.getApplication()).thenReturn(application);
        when(application.getOwner()).thenReturn(recipient);
        when(recipient.getId()).thenReturn(USER_ID);

        when(alertRepository
                .existsByRecipient_IdAndIncident_IdAndAlertType(
                        USER_ID,
                        INCIDENT_ID,
                        AlertType.INCIDENT_DETECTED
                ))
                .thenReturn(true);

        Alert result = alertService.createAlertForIncident(
                incident,
                AlertType.INCIDENT_DETECTED,
                "API unavailable",
                "The monitored API is experiencing failures."
        );

        assertNull(result);

        verify(alertRepository)
                .existsByRecipient_IdAndIncident_IdAndAlertType(
                        USER_ID,
                        INCIDENT_ID,
                        AlertType.INCIDENT_DETECTED
                );

        verify(alertRepository, never()).save(any(Alert.class));
    }

    @Test
    void shouldCreateDetectionAlertForIncidentOwner() {

        User recipient = mock(User.class);
        Application application = mock(Application.class);
        Incident incident = mock(Incident.class);

        when(incident.getId()).thenReturn(INCIDENT_ID);
        when(incident.getApplication()).thenReturn(application);
        when(application.getOwner()).thenReturn(recipient);
        when(recipient.getId()).thenReturn(USER_ID);

        when(alertRepository
                .existsByRecipient_IdAndIncident_IdAndAlertType(
                        USER_ID,
                        INCIDENT_ID,
                        AlertType.INCIDENT_DETECTED
                ))
                .thenReturn(false);

        when(alertRepository.save(any(Alert.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Alert result = alertService.createAlertForIncident(
                incident,
                AlertType.INCIDENT_DETECTED,
                "API unavailable",
                "The monitored API is experiencing failures."
        );

        assertNotNull(result);
        assertEquals(AlertType.INCIDENT_DETECTED, result.getAlertType());
        assertEquals("API unavailable", result.getTitle());
        assertSame(recipient, result.getRecipient());
        assertSame(incident, result.getIncident());

        ArgumentCaptor<Alert> captor =
                ArgumentCaptor.forClass(Alert.class);

        verify(alertRepository).save(captor.capture());

        assertEquals(
                AlertType.INCIDENT_DETECTED,
                captor.getValue().getAlertType()
        );
    }

    @Test
    void shouldCreateRecoveryAlertForSameIncident() {

        User recipient = mock(User.class);
        Application application = mock(Application.class);
        Incident incident = mock(Incident.class);

        when(incident.getId()).thenReturn(INCIDENT_ID);
        when(incident.getApplication()).thenReturn(application);
        when(application.getOwner()).thenReturn(recipient);
        when(recipient.getId()).thenReturn(USER_ID);

        when(alertRepository
                .existsByRecipient_IdAndIncident_IdAndAlertType(
                        USER_ID,
                        INCIDENT_ID,
                        AlertType.INCIDENT_RECOVERED
                ))
                .thenReturn(false);

        when(alertRepository.save(any(Alert.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Alert result = alertService.createAlertForIncident(
                incident,
                AlertType.INCIDENT_RECOVERED,
                "API recovered",
                "The monitored API has recovered."
        );

        assertNotNull(result);
        assertEquals(AlertType.INCIDENT_RECOVERED, result.getAlertType());
        assertEquals("API recovered", result.getTitle());
        assertSame(recipient, result.getRecipient());
        assertSame(incident, result.getIncident());

        verify(alertRepository)
                .existsByRecipient_IdAndIncident_IdAndAlertType(
                        USER_ID,
                        INCIDENT_ID,
                        AlertType.INCIDENT_RECOVERED
                );

        verify(alertRepository).save(any(Alert.class));
    }

    @Test
    void shouldAllowDetectionAndRecoveryAlertsForSameIncident() {

        User recipient = mock(User.class);
        Application application = mock(Application.class);
        Incident incident = mock(Incident.class);

        when(incident.getId()).thenReturn(INCIDENT_ID);
        when(incident.getApplication()).thenReturn(application);
        when(application.getOwner()).thenReturn(recipient);
        when(recipient.getId()).thenReturn(USER_ID);

        when(alertRepository
                .existsByRecipient_IdAndIncident_IdAndAlertType(
                        USER_ID,
                        INCIDENT_ID,
                        AlertType.INCIDENT_DETECTED
                ))
                .thenReturn(false);

        when(alertRepository
                .existsByRecipient_IdAndIncident_IdAndAlertType(
                        USER_ID,
                        INCIDENT_ID,
                        AlertType.INCIDENT_RECOVERED
                ))
                .thenReturn(false);

        when(alertRepository.save(any(Alert.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Alert detectionAlert = alertService.createAlertForIncident(
                incident,
                AlertType.INCIDENT_DETECTED,
                "API unavailable",
                "The monitored API is experiencing failures."
        );

        Alert recoveryAlert = alertService.createAlertForIncident(
                incident,
                AlertType.INCIDENT_RECOVERED,
                "API recovered",
                "The monitored API has recovered."
        );

        assertNotNull(detectionAlert);
        assertNotNull(recoveryAlert);

        assertEquals(
                AlertType.INCIDENT_DETECTED,
                detectionAlert.getAlertType()
        );

        assertEquals(
                AlertType.INCIDENT_RECOVERED,
                recoveryAlert.getAlertType()
        );

        assertSame(
                detectionAlert.getIncident(),
                recoveryAlert.getIncident()
        );

        verify(alertRepository, times(2)).save(any(Alert.class));
    }

    @Test
    void shouldRejectIncidentWithoutPersistedId() {

        Incident incident = mock(Incident.class);

        when(incident.getId()).thenReturn(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> alertService.createAlertForIncident(
                        incident,
                        AlertType.INCIDENT_DETECTED,
                        "Test alert",
                        "Test message"
                )
        );

        verifyNoInteractions(alertRepository);
    }
}
