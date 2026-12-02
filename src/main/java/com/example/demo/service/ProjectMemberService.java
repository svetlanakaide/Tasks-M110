package com.example.demo.service;

import com.example.demo.common.Errors;
import com.example.demo.dto.project.AddProjectMemberRequest;
import com.example.demo.dto.project.ProjectMemberResponse;
import com.example.demo.dto.project.UpdateProjectMemberRoleRequest;
import com.example.demo.entity.Project;
import com.example.demo.entity.ProjectMember;
import com.example.demo.entity.ProjectMemberId;
import com.example.demo.entity.User;
import com.example.demo.enums.ProjectRole;
import com.example.demo.enums.SystemRole;
import com.example.demo.event.ProjectEvent;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectMemberService {

    private final ProjectMemberRepository memberRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final ApplicationEventPublisher events;

    @Transactional
    public ProjectMemberResponse addMember(Long projectId, AddProjectMemberRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> Errors.notFound("Проект не найден"));
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> Errors.notFound("Пользователь не найден"));
        if (memberRepository.existsByProject_IdAndUser_Id(projectId, user.getId())) {
            throw Errors.conflict("Пользователь уже участвует в проекте");
        }
        ProjectMember member = new ProjectMember();
        member.setId(new ProjectMemberId(projectId, user.getId()));
        member.setProject(project);
        member.setUser(user);
        member.setRole(request.role());
        ProjectMember saved = memberRepository.save(member);

        events.publishEvent(new ProjectEvent(projectId, "MEMBER_CHANGED", user.getId()));
        return Mapper.member(saved);
    }

    @Transactional(readOnly = true)
    public List<ProjectMemberResponse> getMembers(Long projectId) {
        return memberRepository.findAllByProject_Id(projectId).stream().map(Mapper::member).toList();
    }

    private void requireRoleAllowed(User target, ProjectRole role) {
        if (role == ProjectRole.PROJECT_MANAGER) {
            if (target.getSystemRole() != SystemRole.ADMIN) {
                throw Errors.badRequest("Роль project manager доступна только администраторам");
            }
            return;
        }
        if (target.getSystemRole() == SystemRole.ADMIN) {
            throw Errors.badRequest("Администратор в проекте может быть только project manager'ом");
        }
        if (!target.getWorkRoles().contains(role)) {
            throw Errors.badRequest("Пользователь не выбрал роль " + role + " в личном кабинете");
        }
    }

    @Transactional(readOnly = true)
    public ProjectMemberResponse getMember(Long projectId, Long userId) {
        return Mapper.member(load(projectId, userId));
    }

    @Transactional
    public ProjectMemberResponse updateMemberRole(Long projectId, Long userId, UpdateProjectMemberRoleRequest request) {
        ProjectMember member = load(projectId, userId);
        if (request.role() != ProjectRole.PROJECT_MANAGER
                && projectRepository.existsByIdAndOwner_Id(projectId, userId)) {
            throw Errors.conflict("Владелец проекта должен оставаться project манагером");
        }
        member.setRole(request.role());
        events.publishEvent(new ProjectEvent(projectId, "MEMBER_CHANGED", userId));
        return Mapper.member(member);
    }

    @Transactional
    public void removeMember(Long projectId, Long userId) {
        load(projectId, userId);
        if (projectRepository.existsByIdAndOwner_Id(projectId, userId)) {
            throw Errors.conflict("Нельзя удалить владельца проекта");
        }
        taskRepository.unassignUser(projectId, userId);
        memberRepository.deleteById(new ProjectMemberId(projectId, userId));
        events.publishEvent(new ProjectEvent(projectId, "MEMBER_CHANGED", userId));
    }

    private ProjectMember load(Long projectId, Long userId) {
        return memberRepository.findById(new ProjectMemberId(projectId, userId))
                .orElseThrow(() -> Errors.notFound("Участник не найден в проекте"));
    }
}