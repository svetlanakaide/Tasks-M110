package com.example.demo.security;

import com.example.demo.entity.ProjectMember;
import com.example.demo.entity.ProjectMemberId;
import com.example.demo.entity.User;
import com.example.demo.enums.ProjectRole;
import com.example.demo.enums.SystemRole;
import com.example.demo.repository.ProjectMemberRepository;
import com.example.demo.repository.ProjectRepository;
import com.example.demo.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("projectAccess")
@RequiredArgsConstructor
public class ProjectAccess {

    private final ProjectMemberRepository memberRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;

    private static User userOf(Authentication auth) {
        return auth != null && auth.getPrincipal() instanceof CustomUserDetails d ? d.getUser() : null;
    }

    private static boolean isAdmin(User user) {
        return user.getSystemRole() == SystemRole.ADMIN;
    }

    public Optional<ProjectRole> roleOf(Long projectId, User user) {
        if (user == null) {
            return Optional.empty();
        }
        if (isAdmin(user)) {
            return Optional.of(ProjectRole.PROJECT_MANAGER);
        }
        return memberRepository.findById(new ProjectMemberId(projectId, user.getId()))
                .map(ProjectMember::getRole);
    }

    public boolean isMember(Long projectId, Authentication auth) {
        return roleOf(projectId, userOf(auth)).isPresent();
    }

    public boolean isManager(Long projectId, Authentication auth) {
        return roleOf(projectId, userOf(auth)).filter(r -> r == ProjectRole.PROJECT_MANAGER).isPresent();
    }

    public boolean isManagerOrAnalyst(Long projectId, Authentication auth) {
        return roleOf(projectId, userOf(auth))
                .filter(r -> r == ProjectRole.PROJECT_MANAGER || r == ProjectRole.ANALYST)
                .isPresent();
    }

    public boolean isOwnerOrAdmin(Long projectId, Authentication auth) {
        User user = userOf(auth);
        return user != null && (isAdmin(user) || projectRepository.existsByIdAndOwner_Id(projectId, user.getId()));
    }

    public boolean isTaskMember(Long taskId, Authentication auth) {
        return taskRepository.findProjectIdById(taskId).map(pid -> isMember(pid, auth)).orElse(true);
    }

    public boolean isTaskManager(Long taskId, Authentication auth) {
        return taskRepository.findProjectIdById(taskId).map(pid -> isManager(pid, auth)).orElse(true);
    }
}