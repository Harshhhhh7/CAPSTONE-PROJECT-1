package com.capstone.api_sentinel.web.dto;

import java.util.List;

public record RiskChartData(
        List<String> labels,
        List<Long> values
) {
}