package com.example.demo.controller;

import com.example.demo.dto.task.*;
import com.example.demo.security.CustomUserDetails;
import com.example.demo.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/tasks")
@PreAuthorize("@projectAccess.isMember(#projectId, authentication)")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping("/my")
    public ResponseEntity<List<TaskShortResponse>> getMyTasks(
            @PathVariable Long projectId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(taskService.getMyTasks(projectId, userDetails.getUser()));
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @PathVariable Long projectId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateTaskRequest request) {
        TaskResponse created = taskService.createTask(projectId, userDetails.getUser(), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{taskId}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public ResponseEntity<List<TaskShortResponse>> getProjectTasks(
            @PathVariable Long projectId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long sprintId,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(defaultValue = "false") boolean backlog) {
        return ResponseEntity.ok(taskService.getProjectTasks(projectId, status, sprintId, assigneeId, backlog));
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<TaskResponse> getTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.getTaskById(projectId, taskId));
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateTaskRequest request) {
        return ResponseEntity.ok(taskService.updateTask(projectId, taskId, userDetails.getUser(), request));
    }

    @PatchMapping("/{taskId}/status")
    public ResponseEntity<TaskResponse> updateTaskStatus(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody TaskStatusUpdateRequest request) {
        return ResponseEntity.ok(taskService.updateTaskStatus(projectId, taskId, userDetails.getUser(), request));
    }

    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    @PatchMapping("/{taskId}/assignee")
    public ResponseEntity<TaskResponse> assignTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody AssignTaskRequest request) {
        return ResponseEntity.ok(taskService.assignTask(projectId, taskId, userDetails.getUser(), request));
    }

    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    @PatchMapping("/{taskId}/sprint")
    public ResponseEntity<TaskResponse> moveTaskToSprint(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody MoveTaskToSprintRequest request) {
        return ResponseEntity.ok(taskService.moveTaskToSprint(projectId, taskId, userDetails.getUser(), request));
    }

    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    @PatchMapping("/{taskId}/priority")
    public ResponseEntity<TaskResponse> updateTaskPriority(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateTaskPriorityRequest request) {
        return ResponseEntity.ok(taskService.updateTaskPriority(projectId, taskId, userDetails.getUser(), request));
    }

    @PreAuthorize("@projectAccess.isManager(#projectId, authentication)")
    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        taskService.deleteTask(projectId, taskId, userDetails.getUser());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{taskId}/history")
    public ResponseEntity<List<TaskHistoryResponse>> getTaskHistory(
            @PathVariable Long projectId,
            @PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.getTaskHistory(projectId, taskId));
    }
}