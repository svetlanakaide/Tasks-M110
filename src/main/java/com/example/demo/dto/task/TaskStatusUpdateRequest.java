package com.example.demo.dto.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TaskStatusUpdateRequest(
        @NotBlank(message = "требуется статус")
        @Size(max = 30, message = "статус не длиннее 30 символов")
        String status
) {
}