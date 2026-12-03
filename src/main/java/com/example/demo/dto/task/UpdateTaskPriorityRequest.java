package com.example.demo.dto.task;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateTaskPriorityRequest(
        @NotNull(message = "требуется приоритет")
        @Min(value = 1, message = "приоритет от 1 до 5")
        @Max(value = 5, message = "приоритет от 1 до 5")
        Integer priority
) {
}