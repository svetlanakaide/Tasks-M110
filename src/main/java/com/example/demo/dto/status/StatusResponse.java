package com.example.demo.dto.status;

import com.example.demo.enums.StatusCategory;

public record StatusResponse(
        Long id,
        Long projectId,
        String name,
        StatusCategory category,
        Integer sortOrder
) {
}