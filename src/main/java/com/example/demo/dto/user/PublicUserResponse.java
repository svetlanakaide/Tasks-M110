package com.example.demo.dto.user;

import com.example.demo.dto.skill.UserSkillResponse;
import java.util.List;

public record PublicUserResponse(Long id, String username, List<UserSkillResponse> skills) {}
