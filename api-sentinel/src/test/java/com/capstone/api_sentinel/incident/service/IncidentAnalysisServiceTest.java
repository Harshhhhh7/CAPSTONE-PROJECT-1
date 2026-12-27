
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.incident.entity.*;
import com.capstone.api_sentinel.incident.repository.IncidentAnalysisRepository;
import com.capstone.api_sentinel.incident.repository.IncidentEvidenceRepository;
import com.capstone.api_sentinel.incident.repository.IncidentRepository;
import jakarta.persistence.EntityNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IncidentAnalysisServiceTest {

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private IncidentEvidenceRepository evidenceRepository;

    @Mock
    private IncidentAnalysisRepository analysisRepository;

    @Mock
    private IncidentCauseAnalyzer causeAnalyzer;

    @Mock
    private Incident incident;

    @Mock
    private IncidentEvidence evidence;

    private IncidentAnalysisService analysisService;

    private static final Long INCIDENT_ID = 10L;

    private IncidentCauseAnalyzer.AnalysisContent analysisContent() {
        return new IncidentCauseAnalyzer.AnalysisContent(
                "Repeated API availability failures were detected.",
                "The application may be unavailable.",
                "Check application health and server logs.",
                "3 availability failures were recorded."
        );
    }

    @BeforeEach
    void setUp() {
        analysisService = new IncidentAnalysisService(
                incidentRepository,
                evidenceRepository,
                analysisRepository,
                causeAnalyzer
        );
    }

    private void configureIncidentAndEvidence() {

        when(incidentRepository.findById(INCIDENT_ID))
                .thenReturn(Optional.of(incident));

        when(evidenceRepository
                .findByIncident_IdOrderByRecordedAtAsc(INCIDENT_ID))
                .thenReturn(List.of(evidence));

        when(causeAnalyzer.analyze(incident, List.of(evidence)))
                .thenReturn(analysisContent());
    }

    @Test
    void shouldCreateNewIncidentAnalysis() {

        configureIncidentAndEvidence();

        when(analysisRepository.findByIncident_Id(INCIDENT_ID))
                .thenReturn(Optional.empty());

        when(analysisRepository.save(any(IncidentAnalysis.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        IncidentAnalysis result =
                analysisService.analyzeIncident(INCIDENT_ID);

        assertNotNull(result);
        assertEquals(incident, result.getIncident());
        assertEquals(
                "Repeated API availability failures were detected.",
                result.getSummary()
        );

        verify(analysisRepository).save(any(IncidentAnalysis.class));
    }

    @Test
    void shouldUpdateExistingIncidentAnalysis() {

        configureIncidentAndEvidence();

        IncidentAnalysis existingAnalysis = new IncidentAnalysis(
                incident,
                "Old summary",
                "Old possible cause",
                "Old recommended action",
                "Old evidence summary"
        );

        when(analysisRepository.findByIncident_Id(INCIDENT_ID))
                .thenReturn(Optional.of(existingAnalysis));

        when(analysisRepository.save(existingAnalysis))
                .thenReturn(existingAnalysis);

        IncidentAnalysis result =
                analysisService.analyzeIncident(INCIDENT_ID);

        assertSame(existingAnalysis, result);

        assertEquals(
                "Repeated API availability failures were detected.",
                result.getSummary()
        );

        assertEquals(
                "The application may be unavailable.",
                result.getPossibleCause()
        );

        verify(analysisRepository).save(existingAnalysis);
    }

    @Test
    void shouldRejectInvalidIncidentId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisService.analyzeIncident(null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisService.analyzeIncident(0L)
        );

        verifyNoInteractions(incidentRepository);
        verifyNoInteractions(evidenceRepository);
        verifyNoInteractions(analysisRepository);
        verifyNoInteractions(causeAnalyzer);
    }

    @Test
    void shouldThrowWhenIncidentDoesNotExist() {

        when(incidentRepository.findById(INCIDENT_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                EntityNotFoundException.class,
                () -> analysisService.analyzeIncident(INCIDENT_ID)
        );

        verifyNoInteractions(evidenceRepository);
        verifyNoInteractions(analysisRepository);
        verifyNoInteractions(causeAnalyzer);
    }

    @Test
    void shouldRejectIncidentWithoutEvidence() {

        when(incidentRepository.findById(INCIDENT_ID))
                .thenReturn(Optional.of(incident));

        when(evidenceRepository
                .findByIncident_IdOrderByRecordedAtAsc(INCIDENT_ID))
                .thenReturn(List.of());

        when(causeAnalyzer.analyze(incident, List.of()))
                .thenThrow(new IllegalArgumentException(
                        "Incident evidence is required for analysis."
                ));

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisService.analyzeIncident(INCIDENT_ID)
        );

        verify(analysisRepository, never())
                .save(any(IncidentAnalysis.class));
    }
}
