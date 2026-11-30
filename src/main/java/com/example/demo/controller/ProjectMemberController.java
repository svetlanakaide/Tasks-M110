package com.example.demo.controller;

import com.example.demo.dto.project.AddProjectMemberRequest;
import com.example.demo.dto.project.ProjectMemberResponse;
import com.example.demo.dto.project.UpdateProjectMemberRoleRequest;
import com.example.demo.security.CustomUserDetails;
import com.example.demo.service.ProjectMemberService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/members")
@PreAuthorize("@projectAccess.isMember(#projectId, authentication)")
public class ProjectMemberController {

    private final ProjectMemberService projectMemberService;

    public ProjectMemberController(ProjectMemberService projectMemberService) {
        this.projectMemberService = projectMemberService;
    }

    @PostMapping
    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    public ResponseEntity<ProjectMemberResponse> addMember(
            @PathVariable Long projectId,
            @Valid @RequestBody AddProjectMemberRequest request) {
        ProjectMemberResponse created = projectMemberService.addMember(projectId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{userId}")
                .buildAndExpand(request.userId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public ResponseEntity<List<ProjectMemberResponse>> getMembers(@PathVariable Long projectId) {
        return ResponseEntity.ok(projectMemberService.getMembers(projectId));
    }

    @GetMapping("/me")
    public ResponseEntity<ProjectMemberResponse> getMyMembership(
            @PathVariable Long projectId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(projectMemberService.getMember(projectId, userDetails.getUser().getId()));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ProjectMemberResponse> getMember(
            @PathVariable Long projectId,
            @PathVariable Long userId) {
        return ResponseEntity.ok(projectMemberService.getMember(projectId, userId));
    }

    @PutMapping("/{userId}/role")
    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    public ResponseEntity<ProjectMemberResponse> updateMemberRole(
            @PathVariable Long projectId,
            @PathVariable Long userId,
            @Valid @RequestBody UpdateProjectMemberRoleRequest request) {
        return ResponseEntity.ok(projectMemberService.updateMemberRole(projectId, userId, request));
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    public ResponseEntity<Void> removeMember(
            @PathVariable Long projectId,
            @PathVariable Long userId) {
        projectMemberService.removeMember(projectId, userId);
        return ResponseEntity.noContent().build();
    }
}