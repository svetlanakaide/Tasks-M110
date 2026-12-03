package com.example.demo.controller;

import com.example.demo.dto.project.CreateProjectRequest;
import com.example.demo.dto.project.ProjectResponse;
import com.example.demo.dto.project.TransferOwnershipRequest;
import com.example.demo.dto.project.UpdateProjectRequest;
import com.example.demo.security.CustomUserDetails;
import com.example.demo.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateProjectRequest request) {
        ProjectResponse created = projectService.createProject(userDetails.getUser(), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{projectId}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> getAvailableProjects(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(projectService.getAvailableProjects(userDetails.getUser()));
    }

    @GetMapping("/{projectId}")
    @PreAuthorize("@projectAccess.isMember(#projectId, authentication)")
    public ResponseEntity<ProjectResponse> getProject(@PathVariable Long projectId) {
        return ResponseEntity.ok(projectService.getProjectById(projectId));
    }

    @RequestMapping(value = "/{projectId}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    public ResponseEntity<ProjectResponse> updateProject(
            @PathVariable Long projectId,
            @Valid @RequestBody UpdateProjectRequest request) {
        return ResponseEntity.ok(projectService.updateProject(projectId, request));
    }

    @DeleteMapping("/{projectId}")
    @PreAuthorize("@projectAccess.isOwnerOrAdmin(#projectId, authentication)")
    public ResponseEntity<Void> deleteProject(@PathVariable Long projectId) {
        projectService.deleteProject(projectId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{projectId}/owner")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProjectResponse> transferOwnership(
            @PathVariable Long projectId,
            @Valid @RequestBody TransferOwnershipRequest request) {
        return ResponseEntity.ok(projectService.transferOwnership(projectId, request));
    }
}