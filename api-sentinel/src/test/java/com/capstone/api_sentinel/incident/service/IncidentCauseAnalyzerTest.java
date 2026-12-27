
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.incident.entity.IncidentEvidence;
import com.capstone.api_sentinel.incident.entity.IncidentEvidenceType;
import com.capstone.api_sentinel.incident.entity.IncidentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IncidentCauseAnalyzerTest {

    private IncidentCauseAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        analyzer = new IncidentCauseAnalyzer();
    }

    private Incident mockIncident(IncidentType type) {
        Incident incident = mock(Incident.class);
        when(incident.getIncidentType()).thenReturn(type);
        return incident;
    }

    private IncidentEvidence mockEvidence(IncidentEvidenceType type) {
        IncidentEvidence evidence = mock(IncidentEvidence.class);
        when(evidence.getEvidenceType()).thenReturn(type);
        return evidence;
    }

    @Test
    void shouldAnalyzeAvailabilityIncident() {

        Incident incident = mockIncident(IncidentType.AVAILABILITY);

        List<IncidentEvidence> evidence = List.of(
                mockEvidence(IncidentEvidenceType.AVAILABILITY_FAILURE),
                mockEvidence(IncidentEvidenceType.AVAILABILITY_FAILURE),
                mockEvidence(IncidentEvidenceType.SERVER_ERROR)
        );

        IncidentCauseAnalyzer.AnalysisContent result =
                analyzer.analyze(incident, evidence);

        assertNotNull(result);
        assertTrue(result.summary().contains("availability failures"));
        assertTrue(result.possibleCause().contains("network connectivity"));
        assertTrue(result.recommendedAction().contains("server logs"));
        assertTrue(result.evidenceSummary().contains("2 availability failures"));
        assertTrue(result.evidenceSummary().contains("1 server errors"));
    }

    @Test
    void shouldAnalyzePerformanceIncident() {

        Incident incident = mockIncident(IncidentType.PERFORMANCE);

        List<IncidentEvidence> evidence = List.of(
                mockEvidence(IncidentEvidenceType.SLOW_RESPONSE),
                mockEvidence(IncidentEvidenceType.SLOW_RESPONSE)
        );

        IncidentCauseAnalyzer.AnalysisContent result =
                analyzer.analyze(incident, evidence);

        assertNotNull(result);
        assertTrue(result.summary().contains("slow API responses"));
        assertTrue(result.possibleCause().contains("Application overload"));
        assertTrue(result.recommendedAction().contains("response-time trends"));
        assertTrue(result.evidenceSummary().contains("2 slow response records"));
    }

    @Test
    void shouldAnalyzeAuthenticationFailuresSeparately() {

        Incident incident = mockIncident(IncidentType.SECURITY_SIGNAL);

        List<IncidentEvidence> evidence = List.of(
                mockEvidence(IncidentEvidenceType.UNAUTHORIZED_ACCESS),
                mockEvidence(IncidentEvidenceType.UNAUTHORIZED_ACCESS)
        );

        IncidentCauseAnalyzer.AnalysisContent result =
                analyzer.analyze(incident, evidence);

        assertTrue(result.summary().contains("authentication failures"));
        assertTrue(result.possibleCause().contains("Expired credentials"));
        assertTrue(result.recommendedAction().contains("authentication logs"));
        assertTrue(result.evidenceSummary().contains("2 HTTP 401 responses"));
        assertTrue(result.evidenceSummary().contains("0 HTTP 403 responses"));
    }

    @Test
    void shouldAnalyzeAuthorizationFailuresSeparately() {

        Incident incident = mockIncident(IncidentType.SECURITY_SIGNAL);

        List<IncidentEvidence> evidence = List.of(
                mockEvidence(IncidentEvidenceType.FORBIDDEN_ACCESS),
                mockEvidence(IncidentEvidenceType.FORBIDDEN_ACCESS)
        );

        IncidentCauseAnalyzer.AnalysisContent result =
                analyzer.analyze(incident, evidence);

        assertTrue(result.summary().contains("authorization failures"));
        assertTrue(result.possibleCause().contains("Insufficient user permissions"));
        assertTrue(result.recommendedAction().contains("user roles"));
        assertTrue(result.evidenceSummary().contains("0 HTTP 401 responses"));
        assertTrue(result.evidenceSummary().contains("2 HTTP 403 responses"));
    }

    @Test
    void shouldAnalyzeCombinedAuthenticationAndAuthorizationFailures() {

        Incident incident = mockIncident(IncidentType.SECURITY_SIGNAL);

        List<IncidentEvidence> evidence = List.of(
                mockEvidence(IncidentEvidenceType.UNAUTHORIZED_ACCESS),
                mockEvidence(IncidentEvidenceType.UNAUTHORIZED_ACCESS),
                mockEvidence(IncidentEvidenceType.FORBIDDEN_ACCESS)
        );

        IncidentCauseAnalyzer.AnalysisContent result =
                analyzer.analyze(incident, evidence);

        assertTrue(result.summary().contains("authentication and authorization"));
        assertTrue(result.possibleCause().contains("Expired credentials"));
        assertTrue(result.recommendedAction().contains("authentication logs"));
        assertTrue(result.evidenceSummary().contains("2 HTTP 401 responses"));
        assertTrue(result.evidenceSummary().contains("1 HTTP 403 responses"));
    }

    @Test
    void shouldNotClaimThatSecuritySignalConfirmsAnAttack() {

        Incident incident = mockIncident(IncidentType.SECURITY_SIGNAL);

        List<IncidentEvidence> evidence = List.of(
                mockEvidence(IncidentEvidenceType.UNAUTHORIZED_ACCESS)
        );

        IncidentCauseAnalyzer.AnalysisContent result =
                analyzer.analyze(incident, evidence);

        assertTrue(result.possibleCause().contains(
                "These signals do not confirm an attack."
        ));

        assertFalse(result.summary().contains("confirmed attack"));
    }

    @Test
    void shouldRejectEmptyEvidence() {

        Incident incident = mockIncident(IncidentType.AVAILABILITY);

        assertThrows(
                IllegalArgumentException.class,
                () -> analyzer.analyze(incident, List.of())
        );
    }

    @Test
    void shouldRejectNullIncident() {

        List<IncidentEvidence> evidence = List.of(
                mockEvidence(IncidentEvidenceType.SERVER_ERROR)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> analyzer.analyze(null, evidence)
        );
    }
}
