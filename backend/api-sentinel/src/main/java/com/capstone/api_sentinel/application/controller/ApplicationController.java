
package com.capstone.api_sentinel.application.controller;

import com.capstone.api_sentinel.common.dto.ApplicationResponse;
import com.capstone.api_sentinel.application.service.ApplicationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.capstone.api_sentinel.application.dto.ApplicationRegistrationRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import com.capstone.api_sentinel.application.entity.Application;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(
            ApplicationService applicationService) {

        this.applicationService = applicationService;
    }

    @GetMapping("/applications/{id}")
    public ResponseEntity<ApplicationResponse> getApplicationById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                applicationService.getApplicationResponse(id)
        );
    }

    @GetMapping("/users/{userId}/applications")
    public ResponseEntity<List<ApplicationResponse>>
    getApplicationsByOwner(@PathVariable Long userId) {

        return ResponseEntity.ok(
                applicationService
                        .getApplicationResponsesByOwner(userId)
        );
    }

    @GetMapping("/applications")
    public ResponseEntity<List<ApplicationResponse>> getAllApplications() {

        List<ApplicationResponse> applications =
                applicationService.getAllApplications()
                        .stream()
                        .map(ApplicationResponse::from)
                        .toList();

        return ResponseEntity.ok(applications);
    }


    @PostMapping("/applications")
    public ResponseEntity<ApplicationResponse> registerApplication(
            @Valid @RequestBody ApplicationRegistrationRequest request) {

        Application application = applicationService.registerApplication(
                request.name(),
                request.baseUrl(),
                request.description(),
                request.authorizationConfirmed()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApplicationResponse.from(application));
    }

}
