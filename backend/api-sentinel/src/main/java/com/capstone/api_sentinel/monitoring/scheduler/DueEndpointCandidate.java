
package com.capstone.api_sentinel.monitoring.scheduler;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;

public record DueEndpointCandidate(
        Application application,
        ApiEndpoint endpoint
) {
}
