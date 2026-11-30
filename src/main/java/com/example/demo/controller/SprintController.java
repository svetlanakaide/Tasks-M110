package com.example.demo.controller;

import com.example.demo.dto.sprint.ChangeSprintStatusRequest;
import com.example.demo.dto.sprint.CreateSprintRequest;
import com.example.demo.dto.sprint.SprintResponse;
import com.example.demo.dto.sprint.UpdateSprintRequest;
import com.example.demo.dto.task.TaskResponse;
import com.example.demo.dto.task.TaskShortResponse;
import com.example.demo.security.CustomUserDetails;
import com.example.demo.service.SprintService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}/sprints")
@PreAuthorize("@projectAccess.isMember(#projectId, authentication)")
public class SprintController {

    private final SprintService sprintService;

    public SprintController(SprintService sprintService) {
        this.sprintService = sprintService;
    }

    @PostMapping
    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    public ResponseEntity<SprintResponse> createSprint(
            @PathVariable Long projectId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateSprintRequest request) {
        SprintResponse created = sprintService.createSprint(projectId, userDetails.getUser(), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{sprintId}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public ResponseEntity<List<SprintResponse>> getSprints(@PathVariable Long projectId) {
        return ResponseEntity.ok(sprintService.getSprintsByProjectId(projectId));
    }

    @GetMapping("/{sprintId}")
    public ResponseEntity<SprintResponse> getSprint(
            @PathVariable Long projectId,
            @PathVariable Long sprintId) {
        return ResponseEntity.ok(sprintService.getSprintById(projectId, sprintId));
    }

    @PutMapping("/{sprintId}")
    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    public ResponseEntity<SprintResponse> updateSprint(
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateSprintRequest request) {
        return ResponseEntity.ok(sprintService.updateSprint(projectId, sprintId, userDetails.getUser(), request));
    }

    @PatchMapping("/{sprintId}/status")
    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    public ResponseEntity<SprintResponse> updateSprintStatus(
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ChangeSprintStatusRequest request) {
        return ResponseEntity.ok(
                sprintService.updateSprintStatus(projectId, sprintId, userDetails.getUser(), request));
    }

    @DeleteMapping("/{sprintId}")
    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    public ResponseEntity<Void> deleteSprint(
            @PathVariable Long projectId,
            @PathVariable Long sprintId) {
        sprintService.deleteSprint(projectId, sprintId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{sprintId}/tasks")
    public ResponseEntity<List<TaskResponse>> getSprintTasks(
            @PathVariable Long projectId,
            @PathVariable Long sprintId) {
        return ResponseEntity.ok(sprintService.getSprintTasks(projectId, sprintId));
    }

    @GetMapping("/{sprintId}/board")
    public ResponseEntity<Map<String, List<TaskShortResponse>>> getSprintBoard(
            @PathVariable Long projectId,
            @PathVariable Long sprintId) {
        return ResponseEntity.ok(sprintService.getSprintBoard(projectId, sprintId));
    }
}