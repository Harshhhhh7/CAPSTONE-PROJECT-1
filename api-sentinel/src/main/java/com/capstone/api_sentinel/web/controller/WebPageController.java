
package com.capstone.api_sentinel.web.controller;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.service.ApplicationService;
import com.capstone.api_sentinel.auth.service.CurrentUserService;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.discovery.service.ApiInventoryService;
import com.capstone.api_sentinel.monitoring.dto.ConfigureEndpointTestParametersRequest;
import com.capstone.api_sentinel.monitoring.dto.ConfigureEndpointTestParametersResponse;
import com.capstone.api_sentinel.monitoring.service.ApplicationMonitoringSummaryService;
import com.capstone.api_sentinel.monitoring.service.EndpointTestParameterService;
import com.capstone.api_sentinel.monitoring.service.MonitoringService;
import com.capstone.api_sentinel.web.service.DashboardService;
import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.incident.repository.IncidentRepository;
import com.capstone.api_sentinel.alert.dto.AlertResponse;
import com.capstone.api_sentinel.alert.service.AlertService;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class WebPageController {

    private final DashboardService dashboardService;
    private final ApplicationService applicationService;
    private final CurrentUserService currentUserService;
    private final ApiInventoryService apiInventoryService;
    private final ApplicationMonitoringSummaryService
            applicationMonitoringSummaryService;
    private final MonitoringService monitoringService;
    private final EndpointTestParameterService endpointTestParameterService;
    private final IncidentRepository incidentRepository;
    private final AlertService alertService;

    public WebPageController(
            DashboardService dashboardService,
            ApplicationService applicationService,
            CurrentUserService currentUserService,
            ApiInventoryService apiInventoryService,
            ApplicationMonitoringSummaryService applicationMonitoringSummaryService,
            MonitoringService monitoringService,
            EndpointTestParameterService endpointTestParameterService,
            IncidentRepository incidentRepository,
            AlertService alertService
    ) {
        this.dashboardService = dashboardService;
        this.applicationService = applicationService;
        this.currentUserService = currentUserService;
        this.apiInventoryService = apiInventoryService;
        this.applicationMonitoringSummaryService =
                applicationMonitoringSummaryService;
        this.monitoringService = monitoringService;
        this.endpointTestParameterService = endpointTestParameterService;
        this.incidentRepository = incidentRepository;
        this.alertService = alertService;
    }

    // --------------------------------------------------
    // LOGIN PAGE
    // --------------------------------------------------

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    // --------------------------------------------------
    // DASHBOARD PAGE
    // --------------------------------------------------

    @GetMapping("/dashboard")
    public String dashboardPage(
            org.springframework.security.core.Authentication authentication,
            Model model
    ) {
        model.addAttribute(
                "stats",
                dashboardService.getDashboardStats(
                        authentication.getName()
                )
        );

        return "dashboard";
    }

    // --------------------------------------------------
    // APPLICATIONS PAGE
    // --------------------------------------------------

    @GetMapping("/applications")
    public String applicationsPage(Model model) {

        Long userId = currentUserService.getCurrentUserId();

        model.addAttribute(
                "applications",
                applicationService.getApplicationsByOwner(userId)
        );

        return "applications";
    }

    // --------------------------------------------------
    // API INVENTORY PAGE
    // --------------------------------------------------

    @GetMapping("/api-inventory")
    public String apiInventoryPage(
            @RequestParam(required = false) Long applicationId,
            Model model
    ) {

        Long userId = currentUserService.getCurrentUserId();

        List<Application> applications =
                applicationService.getApplicationsByOwner(userId);

        Long selectedApplicationId = applicationId;

        if (selectedApplicationId == null && !applications.isEmpty()) {
            selectedApplicationId = applications.get(0).getId();
        }

        List<ApiEndpoint> endpoints = List.of();

        if (selectedApplicationId != null) {
            endpoints = apiInventoryService.getApplicationEndpoints(
                    selectedApplicationId
            );
        }

        long activeCount = endpoints.stream()
                .filter(endpoint ->
                        endpoint.getStatus() == ApiEndpointStatus.ACTIVE
                )
                .count();

        long safeCount = endpoints.stream()
                .filter(endpoint ->
                        endpoint.getSafetyLevel() == ApiSafetyLevel.SAFE
                )
                .count();

        long cautionCount = endpoints.stream()
                .filter(endpoint ->
                        endpoint.getSafetyLevel() == ApiSafetyLevel.CAUTION
                )
                .count();

        long restrictedCount = endpoints.stream()
                .filter(endpoint ->
                        endpoint.getSafetyLevel() == ApiSafetyLevel.RESTRICTED
                )
                .count();

        model.addAttribute("applications", applications);
        model.addAttribute("endpoints", endpoints);
        model.addAttribute("selectedApplicationId", selectedApplicationId);

        model.addAttribute("totalEndpoints", endpoints.size());
        model.addAttribute("activeEndpoints", activeCount);
        model.addAttribute("safeEndpoints", safeCount);
        model.addAttribute("cautionEndpoints", cautionCount);
        model.addAttribute("restrictedEndpoints", restrictedCount);

        return "api-inventory";
    }

    // --------------------------------------------------
    // CONFIGURE ENDPOINT TEST PARAMETERS
    // --------------------------------------------------

    @PostMapping("/api-inventory/endpoints/{endpointId}/test-parameters")
    @ResponseBody
    public ResponseEntity<ConfigureEndpointTestParametersResponse>
    configureEndpointTestParameters(
            @PathVariable Long endpointId,
            @RequestBody ConfigureEndpointTestParametersRequest request
    ) {

        var savedParameters =
                endpointTestParameterService.configureParameters(
                        endpointId,
                        request.getParameters()
                );

        var response = new ConfigureEndpointTestParametersResponse(
                "Test parameters configured successfully.",
                savedParameters
        );

        return ResponseEntity.ok(response);
    }

    // --------------------------------------------------
    // MONITORING PAGE
    // --------------------------------------------------

    @GetMapping("/monitoring")
    public String monitoringPage(
            @RequestParam(required = false) Long applicationId,
            Model model
    ) {

        Long userId = currentUserService.getCurrentUserId();

        List<Application> applications =
                applicationService.getApplicationsByOwner(userId);

        Long selectedApplicationId = applicationId;

        if (selectedApplicationId == null && !applications.isEmpty()) {
            selectedApplicationId = applications.get(0).getId();
        }

        if (selectedApplicationId != null) {
            model.addAttribute(
                    "monitoringSummary",
                    applicationMonitoringSummaryService.getSummary(
                            selectedApplicationId
                    )
            );
        }

        model.addAttribute("applications", applications);
        model.addAttribute("selectedApplicationId", selectedApplicationId);

        return "monitoring";
    }

    // --------------------------------------------------
    // MANUAL MONITORING ACTION
    // --------------------------------------------------

    @PostMapping("/monitoring/run")
    public String runMonitoring(
            @RequestParam Long applicationId,
            RedirectAttributes redirectAttributes
    ) {

        var results = monitoringService.monitorApplication(applicationId);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Monitoring completed. " + results.size()
                        + " monitoring results were recorded."
        );

        return "redirect:/monitoring?applicationId=" + applicationId;
    }

    // --------------------------------------------------
    // INCIDENTS PAGE
    // --------------------------------------------------

    @GetMapping("/incidents")
    public String incidentsPage(Model model) {

        Long userId = currentUserService.getCurrentUserId();

        List<Incident> incidents =
                incidentRepository
                        .findByApplication_Owner_IdOrderByDetectedAtDesc(userId);

        model.addAttribute("incidents", incidents);
        model.addAttribute("totalIncidents", incidents.size());

        return "incidents";
    }

    // --------------------------------------------------
    // ALERTS PAGE
    // --------------------------------------------------

    @GetMapping("/alerts")
    public String alertsPage(Model model) {

        List<AlertResponse> alerts = alertService.getMyAlerts()
                .stream()
                .map(AlertResponse::from)
                .toList();

        long unreadCount = alertService.getMyUnreadAlertCount();

        model.addAttribute("alerts", alerts);
        model.addAttribute("totalAlerts", alerts.size());
        model.addAttribute("unreadCount", unreadCount);

        return "alerts";
    }

    // --------------------------------------------------
    // MARK ALERT AS READ
    // --------------------------------------------------

    @PostMapping("/alerts/{alertId}/read")
    public String markAlertAsRead(
            @PathVariable Long alertId,
            RedirectAttributes redirectAttributes
    ) {

        alertService.markAsRead(alertId);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Alert marked as read."
        );

        return "redirect:/alerts";
    }
    // --------------------------------------------------
// REPORTS PAGE
// --------------------------------------------------

    @GetMapping("/reports")
    public String reportsPage(
            org.springframework.security.core.Authentication authentication,
            Model model
    ) {
        model.addAttribute(
                "stats",
                dashboardService.getDashboardStats(authentication.getName())
        );

        return "reports";
    }
}
