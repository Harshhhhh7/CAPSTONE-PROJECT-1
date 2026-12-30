
package com.capstone.api_sentinel.discovery.entity;

import com.capstone.api_sentinel.application.entity.Application;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Entity
@Table(
        name = "api_endpoints",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_api_endpoint_application_method_path",
                        columnNames = {
                                "application_id",
                                "http_method",
                                "path"
                        }
                )
        }
)
public class ApiEndpoint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "application_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_api_endpoint_application")
    )
    private Application application;

    @NotBlank
    @Size(max = 1000)
    @Column(nullable = false, length = 1000)
    private String path;

    @NotBlank
    @Size(max = 10)
    @Column(name = "http_method", nullable = false, length = 10)
    private String httpMethod;

    @Size(max = 500)
    @Column(length = 500)
    private String summary;

    @Size(max = 200)
    @Column(length = 200)
    private String operationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApiEndpointStatus status = ApiEndpointStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApiSafetyLevel safetyLevel = ApiSafetyLevel.CAUTION;

    // Business priority assessment

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BusinessPriority businessPriority = BusinessPriority.MEDIUM;

    @Size(max = 500)
    @Column(length = 500)
    private String priorityExplanation =
            "Business priority has not yet been assessed.";

    // OpenAPI metadata

    @Column(nullable = false)
    private boolean deprecated = false;

    @ElementCollection
    @CollectionTable(
            name = "api_endpoint_tags",
            joinColumns = @JoinColumn(name = "api_endpoint_id")
    )
    @OrderColumn(name = "tag_order")
    @Column(name = "tag", nullable = false, length = 100)
    private List<String> tags = new ArrayList<>();

    // Configurable test values for parameterized endpoints

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "api_endpoint_test_parameters",
            joinColumns = @JoinColumn(name = "api_endpoint_id"),
            uniqueConstraints = {
                    @UniqueConstraint(
                            name = "uk_endpoint_test_parameter",
                            columnNames = {
                                    "api_endpoint_id",
                                    "parameter_name"
                            }
                    )
            }
    )
    @MapKeyColumn(
            name = "parameter_name",
            nullable = false,
            length = 100
    )
    @Column(
            name = "parameter_value",
            nullable = false,
            length = 500
    )
    private Map<String, String> testParameters = new LinkedHashMap<>();

    @Column(nullable = false, updatable = false)
    private LocalDateTime firstDiscoveredAt;

    @Column(nullable = false)
    private LocalDateTime lastDiscoveredAt;

    protected ApiEndpoint() {
        // Required by JPA
    }

    // Existing constructor

    public ApiEndpoint(
            Application application,
            String path,
            String httpMethod,
            String summary,
            String operationId
    ) {
        this.application = application;
        this.path = path;
        this.httpMethod = httpMethod;
        this.summary = summary;
        this.operationId = operationId;
        this.status = ApiEndpointStatus.ACTIVE;
    }

    // Constructor including OpenAPI metadata

    public ApiEndpoint(
            Application application,
            String path,
            String httpMethod,
            String summary,
            String operationId,
            boolean deprecated,
            List<String> tags
    ) {
        this(application, path, httpMethod, summary, operationId);

        updateOpenApiMetadata(deprecated, tags);
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();

        firstDiscoveredAt = now;
        lastDiscoveredAt = now;
    }

    public void markDiscovered(LocalDateTime discoveredAt) {
        this.status = ApiEndpointStatus.ACTIVE;
        this.lastDiscoveredAt = discoveredAt;
    }

    // Existing refresh method

    public void refreshFromDiscovery(
            String summary,
            String operationId,
            LocalDateTime discoveredAt
    ) {
        this.summary = summary;
        this.operationId = operationId;
        this.status = ApiEndpointStatus.ACTIVE;
        this.lastDiscoveredAt = discoveredAt;
    }

    // Refresh endpoint details and OpenAPI metadata

    public void refreshFromDiscovery(
            String summary,
            String operationId,
            LocalDateTime discoveredAt,
            boolean deprecated,
            List<String> tags
    ) {
        this.summary = summary;
        this.operationId = operationId;
        this.status = ApiEndpointStatus.ACTIVE;
        this.lastDiscoveredAt = discoveredAt;

        updateOpenApiMetadata(deprecated, tags);
    }

    public void updateOpenApiMetadata(
            boolean deprecated,
            List<String> tags
    ) {
        this.deprecated = deprecated;

        this.tags.clear();

        if (tags != null) {
            this.tags.addAll(tags);
        }
    }

    // Update calculated safety classification

    public void updateSafetyLevel(ApiSafetyLevel safetyLevel) {
        this.safetyLevel = safetyLevel;
    }

    // Update calculated business priority and explanation

    public void updateBusinessPriority(
            BusinessPriority businessPriority,
            String explanation
    ) {
        this.businessPriority = businessPriority;
        this.priorityExplanation = explanation;
    }

    public void markInactive() {
        this.status = ApiEndpointStatus.INACTIVE;
    }

    // Configure test parameters for this endpoint

    public void configureTestParameters(
            Map<String, String> parameters
    ) {
        this.testParameters.clear();

        if (parameters != null) {
            this.testParameters.putAll(parameters);
        }
    }

    // Return configured test parameters

    public Map<String, String> getTestParameters() {
        return Map.copyOf(testParameters);
    }

    // Getters

    public Long getId() {
        return id;
    }

    public Application getApplication() {
        return application;
    }

    public String getPath() {
        return path;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public String getSummary() {
        return summary;
    }

    public String getOperationId() {
        return operationId;
    }

    public ApiEndpointStatus getStatus() {
        return status;
    }

    public ApiSafetyLevel getSafetyLevel() {
        return safetyLevel;
    }

    public BusinessPriority getBusinessPriority() {
        return businessPriority;
    }

    public String getPriorityExplanation() {
        return priorityExplanation;
    }

    public boolean isDeprecated() {
        return deprecated;
    }

    public List<String> getTags() {
        return List.copyOf(tags);
    }

    public LocalDateTime getFirstDiscoveredAt() {
        return firstDiscoveredAt;
    }

    public LocalDateTime getLastDiscoveredAt() {
        return lastDiscoveredAt;
    }
}
