
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.incident.entity.IncidentEvidence;
import com.capstone.api_sentinel.incident.entity.IncidentEvidenceType;
import com.capstone.api_sentinel.incident.entity.IncidentType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class IncidentCauseAnalyzer {

    public AnalysisContent analyze(
            Incident incident,
            List<IncidentEvidence> evidence
    ) {
        if (incident == null) {
            throw new IllegalArgumentException(
                    "Incident cannot be null."
            );
        }

        if (evidence == null || evidence.isEmpty()) {
            throw new IllegalArgumentException(
                    "Incident evidence is required for analysis."
            );
        }

        long availabilityFailures = count(
                evidence,
                IncidentEvidenceType.AVAILABILITY_FAILURE
        );

        long serverErrors = count(
                evidence,
                IncidentEvidenceType.SERVER_ERROR
        );

        long slowResponses = count(
                evidence,
                IncidentEvidenceType.SLOW_RESPONSE
        );

        long unauthorizedAccess = count(
                evidence,
                IncidentEvidenceType.UNAUTHORIZED_ACCESS
        );

        long forbiddenAccess = count(
                evidence,
                IncidentEvidenceType.FORBIDDEN_ACCESS
        );

        return switch (incident.getIncidentType()) {

            case AVAILABILITY -> analyzeAvailability(
                    availabilityFailures,
                    serverErrors
            );

            case PERFORMANCE -> analyzePerformance(
                    slowResponses
            );

            case SECURITY_SIGNAL -> analyzeSecurity(
                    unauthorizedAccess,
                    forbiddenAccess
            );
        };
    }

    private AnalysisContent analyzeAvailability(
            long availabilityFailures,
            long serverErrors
    ) {
        String summary =
                "Repeated API availability failures were detected.";

        String possibleCause =
                "The target application may be unavailable, "
                        + "or a network connectivity problem may exist.";

        String recommendedAction =
                "Check application health, server logs, "
                        + "network connectivity and infrastructure status.";

        String evidenceSummary =
                availabilityFailures + " availability failures and "
                        + serverErrors + " server errors were recorded.";

        return new AnalysisContent(
                summary,
                possibleCause,
                recommendedAction,
                evidenceSummary
        );
    }

    private AnalysisContent analyzePerformance(long slowResponses) {

        String summary =
                "Repeated slow API responses were detected.";

        String possibleCause =
                "Application overload, slow database queries "
                        + "or an unavailable downstream dependency "
                        + "may be contributing to response delays.";

        String recommendedAction =
                "Review response-time trends, application resource usage, "
                        + "database performance and downstream dependencies.";

        String evidenceSummary =
                slowResponses + " slow response records were found.";

        return new AnalysisContent(
                summary,
                possibleCause,
                recommendedAction,
                evidenceSummary
        );
    }

    private AnalysisContent analyzeSecurity(
            long unauthorizedAccess,
            long forbiddenAccess
    ) {

        String summary;
        String possibleCause;
        String recommendedAction;

        if (unauthorizedAccess > 0 && forbiddenAccess == 0) {

            summary =
                    "Repeated authentication failures were detected.";

            possibleCause =
                    "Expired credentials, invalid access tokens "
                            + "or unsuccessful login attempts may explain "
                            + "the repeated HTTP 401 responses.";

            recommendedAction =
                    "Review authentication logs, token validity, "
                            + "credential handling and login patterns.";

        } else if (forbiddenAccess > 0 && unauthorizedAccess == 0) {

            summary =
                    "Repeated authorization failures were detected.";

            possibleCause =
                    "Insufficient user permissions, incorrect role "
                            + "configuration or unexpected access attempts "
                            + "may explain the repeated HTTP 403 responses.";

            recommendedAction =
                    "Review user roles, endpoint permissions, "
                            + "access-control configuration and security logs.";

        } else if (unauthorizedAccess > 0) {

            summary =
                    "Repeated authentication and authorization failures "
                            + "were detected.";

            possibleCause =
                    "Expired credentials, invalid access tokens, "
                            + "insufficient permissions or unusual access "
                            + "activity may explain the repeated failures.";

            recommendedAction =
                    "Review authentication logs, token validity, "
                            + "user roles, permissions and access patterns.";

        } else {

            summary =
                    "Security-related incident evidence was recorded.";

            possibleCause =
                    "The available evidence does not identify a specific "
                            + "authentication or authorization problem.";

            recommendedAction =
                    "Review available security logs and collect additional "
                            + "authentication and authorization evidence.";
        }

        String evidenceSummary =
                unauthorizedAccess + " HTTP 401 responses and "
                        + forbiddenAccess + " HTTP 403 responses "
                        + "were recorded.";

        // These monitoring signals do not independently confirm an attack.
        possibleCause +=
                " These signals do not confirm an attack.";

        return new AnalysisContent(
                summary,
                possibleCause,
                recommendedAction,
                evidenceSummary
        );
    }

    private long count(
            List<IncidentEvidence> evidence,
            IncidentEvidenceType type
    ) {
        return evidence.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.getEvidenceType() == type)
                .count();
    }

    public record AnalysisContent(
            String summary,
            String possibleCause,
            String recommendedAction,
            String evidenceSummary
    ) {
    }
}
