package com.example.demo.dto.status;

import com.example.demo.enums.StatusCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateStatusRequest(
        @NotBlank(message = "требуется название статуса")
        @Size(max = 30, message = "название статуса не длиннее 30 символов")
        String name,
        @NotNull(message = "требуется категория статуса")
        StatusCategory category,
        Integer sortOrder
) {
}