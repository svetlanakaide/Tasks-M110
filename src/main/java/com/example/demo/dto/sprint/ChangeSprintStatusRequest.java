package com.example.demo.dto.sprint;

import com.example.demo.enums.SprintStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeSprintStatusRequest(
        @NotNull(message = "требуется статус спринта")
        SprintStatus status
) {
}