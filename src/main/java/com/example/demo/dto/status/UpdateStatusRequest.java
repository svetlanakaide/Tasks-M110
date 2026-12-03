package com.example.demo.dto.status;

import com.example.demo.enums.StatusCategory;
import jakarta.validation.constraints.Size;

public record UpdateStatusRequest(
        @Size(min = 1, max = 30, message = "название статуса от 1 до 30 символов")
        String name,
        StatusCategory category,
        Integer sortOrder
) {
}