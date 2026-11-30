package com.example.demo.dto.dashboard;

import com.example.demo.dto.sprint.SprintResponse;
import com.example.demo.dto.task.TaskShortResponse;
import com.example.demo.dto.user.UserShortResponse;
import com.example.demo.enums.ProjectRole;

import java.util.List;

public record DashboardResponse(
        UserShortResponse user,
        List<MyProject> projects,
        List<TaskShortResponse> myOpenTasks,
        List<ManagerPanel> managerPanels
) {
    public record MyProject(Long projectId, String projectName, ProjectRole role) {}

    public record ManagerPanel(Long projectId, String projectName, SprintResponse activeSprint,
                               long openTasks, long unassignedTasks) {}
}