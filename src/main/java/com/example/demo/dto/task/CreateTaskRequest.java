package com.example.demo.dto.task;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTaskRequest(
        @NotBlank(message = "требуется название задачи")
        @Size(max = 255, message = "название задачи не длиннее 255 символов")
        String name,
        String description,
        Long sprintId,
        Long parentId,
        Long assigneeId,
        @Size(max = 30, message = "статус не длиннее 30 символов")
        String status,
        @Min(value = 1, message = "приоритет от 1 до 5")
        @Max(value = 5, message = "приоритет от 1 до 5")
        Integer priority,
        @Min(value = 0, message = "оценка не может быть отрицательной")
        Integer estimate,
        @Size(max = 255, message = "требование не длиннее 255 символов")
        String requirement
) {
}