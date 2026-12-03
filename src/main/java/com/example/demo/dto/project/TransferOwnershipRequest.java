package com.example.demo.dto.project;

import jakarta.validation.constraints.NotNull;

public record TransferOwnershipRequest(
        @NotNull(message = "требуется userId")
        Long userId
) {}

