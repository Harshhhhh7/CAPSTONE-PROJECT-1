
package com.capstone.api_sentinel.monitoring.entity;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "monitoring_results",
        indexes = {
                @Index(
                        name = "idx_monitoring_endpoint_checked",
                        columnList = "api_endpoint_id, checked_at"
                )
        }
)
public class MonitoringResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "api_endpoint_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_monitoring_result_endpoint")
    )
    private ApiEndpoint endpoint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MonitoringStatus status;

    @Column(name = "http_status_code")
    private Integer httpStatusCode;

    @Column(name = "response_time_ms")
    private Long responseTimeMs;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "checked_at", nullable = false, updatable = false)
    private LocalDateTime checkedAt;

    protected MonitoringResult() {
    }

    private MonitoringResult(
            ApiEndpoint endpoint,
            MonitoringStatus status,
            Integer httpStatusCode,
            Long responseTimeMs,
            String errorMessage
    ) {
        this.endpoint = endpoint;
        this.status = status;
        this.httpStatusCode = httpStatusCode;
        this.responseTimeMs = responseTimeMs;
        this.errorMessage = errorMessage;
        this.checkedAt = LocalDateTime.now();
    }

    public static MonitoringResult create(
            ApiEndpoint endpoint,
            MonitoringStatus status,
            Integer httpStatusCode,
            Long responseTimeMs,
            String errorMessage
    ) {
        if (endpoint == null) {
            throw new IllegalArgumentException("Endpoint cannot be null.");
        }

        if (status == null) {
            throw new IllegalArgumentException("Monitoring status cannot be null.");
        }

        if (responseTimeMs != null && responseTimeMs < 0) {
            throw new IllegalArgumentException(
                    "Response time cannot be negative."
            );
        }

        if (httpStatusCode != null
                && (httpStatusCode < 100 || httpStatusCode > 599)) {
            throw new IllegalArgumentException(
                    "HTTP status code must be between 100 and 599."
            );
        }

        return new MonitoringResult(
                endpoint,
                status,
                httpStatusCode,
                responseTimeMs,
                errorMessage
        );
    }

    @PrePersist
    protected void onCreate() {
        if (checkedAt == null) {
            checkedAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public ApiEndpoint getEndpoint() {
        return endpoint;
    }

    public MonitoringStatus getStatus() {
        return status;
    }

    public Integer getHttpStatusCode() {
        return httpStatusCode;
    }

    public Long getResponseTimeMs() {
        return responseTimeMs;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public LocalDateTime getCheckedAt() {
        return checkedAt;
    }
}
