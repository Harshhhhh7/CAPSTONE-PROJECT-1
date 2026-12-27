
package com.capstone.api_sentinel.discovery.classification;

import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser.DiscoveredEndpoint;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class BusinessPriorityClassificationService {

    public PriorityClassification classify(DiscoveredEndpoint endpoint) {

        String method = normalize(endpoint.httpMethod());

        String metadata = normalize(
                endpoint.path() + " " +
                        endpoint.summary() + " " +
                        endpoint.operationId() + " " +
                        String.join(" ", endpoint.tags())
        );

        // Rule 1: Authentication, payment and transaction operations.
        if (containsAny(metadata,
                "payment", "checkout", "transaction",
                "authentication", "auth", "login", "token")) {

            return new PriorityClassification(
                    BusinessPriority.CRITICAL,
                    "Authentication or financial operation detected."
            );
        }

        // Rule 2: Important core business operations.
        if (containsAny(metadata,
                "order", "customer", "product",
                "inventory", "booking", "subscription")) {

            return new PriorityClassification(
                    BusinessPriority.HIGH,
                    "Core business operation detected."
            );
        }

        // Rule 3: Reporting and supporting operations.
        if (containsAny(metadata,
                "report", "analytics", "statistics",
                "documentation", "help")) {

            return new PriorityClassification(
                    BusinessPriority.LOW,
                    "Reporting or supporting operation detected."
            );
        }

        // Rule 4: Unrecognized write operations.
        if (List.of("POST", "PUT", "PATCH", "DELETE")
                .contains(method)) {

            return new PriorityClassification(
                    BusinessPriority.MEDIUM,
                    "Data-modifying operation with no recognised business category."
            );
        }

        // Rule 5: Default priority.
        return new PriorityClassification(
                BusinessPriority.MEDIUM,
                "No specific business priority rule matched; using default MEDIUM."
        );
    }

    private String normalize(String value) {

        if (value == null) {
            return "";
        }

        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
    }

    private boolean containsAny(String text, String... keywords) {

        String[] words = text.split("\\s+");

        for (String word : words) {

            for (String keyword : keywords) {

                // Match exact words and their simple plural forms.
                if (word.equals(keyword) ||
                        word.equals(keyword + "s")) {
                    return true;
                }
            }
        }

        return false;
    }

    public record PriorityClassification(
            BusinessPriority priority,
            String explanation
    ) {
    }
}
