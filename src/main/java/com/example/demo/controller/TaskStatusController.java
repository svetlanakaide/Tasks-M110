package com.example.demo.controller;

import com.example.demo.dto.status.CreateStatusRequest;
import com.example.demo.dto.status.StatusResponse;
import com.example.demo.dto.status.UpdateStatusRequest;
import com.example.demo.service.TaskStatusService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/statuses")
@PreAuthorize("@projectAccess.isMember(#projectId, authentication)")
public class TaskStatusController {

    private final TaskStatusService statusService;

    public TaskStatusController(TaskStatusService statusService) {
        this.statusService = statusService;
    }

    @GetMapping
    public ResponseEntity<List<StatusResponse>> getStatuses(@PathVariable Long projectId) {
        return ResponseEntity.ok(statusService.getStatuses(projectId));
    }

    @PostMapping
    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    public ResponseEntity<StatusResponse> create(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateStatusRequest request) {
        StatusResponse created = statusService.create(projectId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{statusId}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{statusId}")
    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    public ResponseEntity<StatusResponse> update(
            @PathVariable Long projectId,
            @PathVariable Long statusId,
            @Valid @RequestBody UpdateStatusRequest request) {
        return ResponseEntity.ok(statusService.update(projectId, statusId, request));
    }

    @DeleteMapping("/{statusId}")
    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    public ResponseEntity<Void> delete(@PathVariable Long projectId, @PathVariable Long statusId) {
        statusService.delete(projectId, statusId);
        return ResponseEntity.noContent().build();
    }
}