package com.example.demo.dto.user;

import com.example.demo.enums.ProjectRole;
import java.util.Set;

public record UserRolesResponse(Set<ProjectRole> roles) {}
