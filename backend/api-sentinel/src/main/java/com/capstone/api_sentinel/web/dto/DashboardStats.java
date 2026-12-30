package com.capstone.api_sentinel.web.dto;

import java.util.List;

public record DashboardStats(
        long registeredApplications,
        long discoveredApis,
        long openIncidents,
        long unreadAlerts,
        List<DashboardIncident> recentIncidents,
        MonitoringChartData monitoringChart,
        RiskChartData riskChart
) {
}