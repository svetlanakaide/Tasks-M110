package com.example.demo.controller;

import com.example.demo.dto.analytics.ProjectAnalyticsResponse;
import com.example.demo.dto.analytics.SprintReportResponse;
import com.example.demo.service.AnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/analytics")
@PreAuthorize("@projectAccess.isManagerOrAnalyst(#projectId, authentication)")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping
    public ResponseEntity<ProjectAnalyticsResponse> getProjectAnalytics(@PathVariable Long projectId) {
        return ResponseEntity.ok(analyticsService.getProjectAnalytics(projectId));
    }

    @GetMapping("/sprints/{sprintId}")
    public ResponseEntity<SprintReportResponse> getSprintReport(
            @PathVariable Long projectId,
            @PathVariable Long sprintId) {
        return ResponseEntity.ok(analyticsService.getSprintReport(projectId, sprintId));
    }
}