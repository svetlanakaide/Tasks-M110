package com.example.demo.controller;

import com.example.demo.dto.dashboard.DashboardResponse;
import com.example.demo.security.CustomUserDetails;
import com.example.demo.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/api/me/dashboard")
    public ResponseEntity<DashboardResponse> getMyDashboard(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(dashboardService.getMyDashboard(userDetails.getUser()));
    }
}