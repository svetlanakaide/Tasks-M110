package com.example.demo.dto.analytics;

import java.util.List;

public record SprintReportResponse(
        ProjectAnalyticsResponse.SprintStats summary,
        List<ProjectAnalyticsResponse.StatusCount> byStatus,
        List<ProjectAnalyticsResponse.AssigneeStats> byAssignee
) {
}