
package com.capstone.api_sentinel.application.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.capstone.api_sentinel.common.validation.ValidHttpUrl;

public record ApplicationRegistrationRequest(

        @NotBlank(message = "Application name is required.")
        @Size(max = 120, message = "Application name cannot exceed 120 characters.")
        String name,

        @NotBlank(message = "Application base URL is required.")
        @Size(max = 500, message = "Application base URL cannot exceed 500 characters.")
        @ValidHttpUrl
        String baseUrl,

        @Size(max = 500, message = "Description cannot exceed 500 characters.")
        String description,

        @AssertTrue(message = "You must confirm that you are authorized to monitor this application.")
        boolean authorizationConfirmed

) {
}
