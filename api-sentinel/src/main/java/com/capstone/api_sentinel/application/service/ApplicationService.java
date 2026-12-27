
package com.capstone.api_sentinel.application.service;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;
import com.capstone.api_sentinel.auth.service.CurrentUserService;
import com.capstone.api_sentinel.common.dto.ApplicationResponse;
import com.capstone.api_sentinel.common.exception.ResourceNotFoundException;
import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import com.capstone.api_sentinel.common.exception.DuplicateApplicationNameException;

@Service
@Transactional(readOnly = true)
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            UserRepository userRepository,
            CurrentUserService currentUserService) {

        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }



    @Transactional
    public Application registerApplication(
            String name,
            String baseUrl,
            String description,
            boolean authorizationConfirmed) {

        if (!authorizationConfirmed) {
            throw new IllegalArgumentException(
                    "Application ownership authorization must be confirmed."
            );
        }

        // Validate and normalize application name
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Application name is required."
            );
        }

        String normalizedName = name.trim();

        // Get the currently authenticated user's ID
        Long ownerId = currentUserService.getCurrentUserId();

        // Check whether this user already registered this name
        boolean duplicateExists =
                applicationRepository.existsByOwnerIdAndNameIgnoreCase(
                        ownerId,
                        normalizedName
                );

        if (duplicateExists) {
            throw new DuplicateApplicationNameException(
                    "You have already registered an application with this name."
            );
        }

        // Find the application owner
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user not found."
                        )
                );

        // Create application
        Application application =
                new Application(normalizedName, baseUrl, owner);

        application.setDescription(description);
        application.setStatus(ApplicationStatus.ACTIVE);
        application.setAuthorizationConfirmedAt(
                LocalDateTime.now()
        );

        return applicationRepository.save(application);
    }


    public List<Application> getApplicationsByOwner(Long ownerId) {

        checkOwnerAccess(ownerId);

        return applicationRepository.findAllByOwner_Id(ownerId);
    }

    public List<Application> getAllApplications() {

        if (!currentUserService.isAdmin()) {
            throw new AccessDeniedException(
                    "Only administrators can access all applications."
            );
        }

        return applicationRepository.findAll();
    }

    public Application getApplicationById(Long id) {

        Application application = applicationRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Application not found with ID: " + id
                        )
                );

        checkOwnerAccess(application.getOwner().getId());

        return application;
    }

    public ApplicationResponse getApplicationResponse(Long id) {

        Application application = getApplicationById(id);

        return ApplicationResponse.from(application);
    }

    public List<ApplicationResponse> getApplicationResponsesByOwner(
            Long ownerId) {

        return getApplicationsByOwner(ownerId)
                .stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    private void checkOwnerAccess(Long ownerId) {

        if (!currentUserService.getCurrentUserId().equals(ownerId)
                && !currentUserService.isAdmin()) {

            throw new AccessDeniedException(
                    "You are not allowed to access this application."
            );
        }
    }
}
