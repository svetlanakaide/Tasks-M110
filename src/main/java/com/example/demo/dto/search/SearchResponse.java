package com.example.demo.dto.search;

import com.example.demo.dto.user.UserShortResponse;
import com.example.demo.enums.ProjectRole;
import java.util.List;

public record SearchResponse(
        List<ProjectResult> projects,
        List<TaskResult> tasks,
        List<UserShortResponse> users
) {
    public record ProjectResult(Long id, String name, ProjectRole role) {}
    public record TaskResult(Long id, Long projectId, String projectName, String name, String status) {}
}
