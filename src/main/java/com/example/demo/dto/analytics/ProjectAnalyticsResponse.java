package com.example.demo.dto.analytics;

import com.example.demo.dto.user.UserShortResponse;
import com.example.demo.enums.SprintStatus;

import java.util.List;

public record ProjectAnalyticsResponse(
        Long projectId,
        long totalTasks,
        long doneTasks,
        long backlogTasks,
        long unassignedTasks,
        Double avgLeadTimeHours,
        List<StatusCount> byStatus,
        List<AssigneeStats> byAssignee,
        List<SprintStats> sprints
) {
    public record StatusCount(String status, long count) {}

    public record AssigneeStats(UserShortResponse user, long total, long done, long open, long openEstimate) {}

    public record SprintStats(Long sprintId, String name, SprintStatus status,
                              long total, long done, double percentDone,
                              long totalEstimate, long doneEstimate) {}
}