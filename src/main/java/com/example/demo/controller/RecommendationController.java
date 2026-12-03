package com.example.demo.controller;

import com.example.demo.dto.recommendation.CreateRecommendationRequest;
import com.example.demo.dto.recommendation.RecommendationResponse;
import com.example.demo.security.CustomUserDetails;
import com.example.demo.service.RecommendationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/tasks/{taskId}/recommendations")
@PreAuthorize("@projectAccess.isTaskMember(#taskId, authentication)")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping
    public ResponseEntity<List<RecommendationResponse>> getRecommendations(@PathVariable Long taskId) {
        return ResponseEntity.ok(recommendationService.getRecommendationsByTaskId(taskId));
    }

    @GetMapping("/my")
    public ResponseEntity<List<RecommendationResponse>> getMyRecommendations(
            @PathVariable Long taskId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(recommendationService.getMyRecommendations(taskId, userDetails.getUser()));
    }

    @GetMapping("/{recommendationId}")
    public ResponseEntity<RecommendationResponse> getRecommendation(
            @PathVariable Long taskId,
            @PathVariable Long recommendationId) {
        return ResponseEntity.ok(recommendationService.getRecommendationById(taskId, recommendationId));
    }

    /** Подбор исполнителей по уровням (его же сможет вызывать сокет-чат). */
    @PostMapping("/generate")
    @PreAuthorize("@projectAccess.isTaskManager(#taskId, authentication)")
    public ResponseEntity<List<RecommendationResponse>> generate(@PathVariable Long taskId) {
        return ResponseEntity.ok(recommendationService.generate(taskId));
    }

    @PostMapping
    @PreAuthorize("@projectAccess.isTaskManager(#taskId, authentication)")
    public ResponseEntity<RecommendationResponse> createRecommendation(
            @PathVariable Long taskId,
            @Valid @RequestBody CreateRecommendationRequest request) {
        RecommendationResponse created = recommendationService.createRecommendation(taskId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{recommendationId}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PatchMapping("/{recommendationId}/accept")
    @PreAuthorize("@projectAccess.isTaskManager(#taskId, authentication)")
    public ResponseEntity<RecommendationResponse> acceptRecommendation(
            @PathVariable Long taskId,
            @PathVariable Long recommendationId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(
                recommendationService.acceptRecommendation(taskId, recommendationId, userDetails.getUser()));
    }

    @PatchMapping("/{recommendationId}/reject")
    @PreAuthorize("@projectAccess.isTaskManager(#taskId, authentication)")
    public ResponseEntity<RecommendationResponse> rejectRecommendation(
            @PathVariable Long taskId,
            @PathVariable Long recommendationId) {
        return ResponseEntity.ok(recommendationService.rejectRecommendation(taskId, recommendationId));
    }
}