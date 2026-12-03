package com.example.demo.dto.task;

import com.example.demo.dto.user.UserShortResponse;

public record TaskShortResponse(
        Long id,
        Long parentId,
        String status,
        String name,
        Integer priority,
        UserShortResponse assignee,
        Integer estimate,
        Long projectId,
        String projectName,
        Long sprintId
) {
}