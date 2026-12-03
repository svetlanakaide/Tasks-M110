package com.example.demo.dto.recommendation;

import jakarta.validation.constraints.NotNull;

public record CreateRecommendationRequest(
        @NotNull(message = "требуется suggestedUserId")
        Long suggestedUserId,
        String reason
) {
}