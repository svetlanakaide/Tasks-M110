package com.example.demo.controller;

import com.example.demo.event.ProjectEventHub;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/projects/{projectId}/events")
@PreAuthorize("@projectAccess.isMember(#projectId, authentication)")
public class ProjectEventsController {

    private final ProjectEventHub hub;

    public ProjectEventsController(ProjectEventHub hub) {
        this.hub = hub;
    }

    @GetMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(@PathVariable Long projectId) {
        return hub.subscribe(projectId);
    }
}