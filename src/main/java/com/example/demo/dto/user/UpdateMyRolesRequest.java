package com.example.demo.dto.user;

import com.example.demo.enums.ProjectRole;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record UpdateMyRolesRequest(
        @NotNull(message = "требуется список ролей")
        Set<ProjectRole> roles
) {}