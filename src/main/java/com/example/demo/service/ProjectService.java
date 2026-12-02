package com.example.demo.service;

import com.example.demo.common.Errors;
import com.example.demo.dto.project.CreateProjectRequest;
import com.example.demo.dto.project.ProjectResponse;
import com.example.demo.dto.project.TransferOwnershipRequest;
import com.example.demo.dto.project.UpdateProjectRequest;
import com.example.demo.entity.*;
import com.example.demo.enums.ProjectRole;
import com.example.demo.enums.StatusCategory;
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
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final TaskStatusRepository statusRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher events;

    private record DefaultStatus(String name, StatusCategory category) {}

    private static final List<DefaultStatus> DEFAULT_STATUSES = List.of(
            new DefaultStatus("TODO", StatusCategory.TODO),
            new DefaultStatus("IN_PROGRESS", StatusCategory.IN_PROGRESS),
            new DefaultStatus("REVIEW", StatusCategory.IN_PROGRESS),
            new DefaultStatus("DONE", StatusCategory.DONE),
            new DefaultStatus("BLOCKED", StatusCategory.IN_PROGRESS));

    @Transactional
    public ProjectResponse createProject(User user, CreateProjectRequest request) {
        if (projectRepository.existsByNameAndOwner_Id(request.name().trim(), user.getId())) {
            throw Errors.conflict("У вас уже есть проект с таким названием");
        }
        User owner = userRepository.getReferenceById(user.getId());

        Project project = new Project();
        project.setName(request.name().trim());
        project.setDescription(request.description());
        project.setOwner(owner);
        projectRepository.save(project);

        ProjectMember member = new ProjectMember();
        member.setId(new ProjectMemberId(project.getId(), owner.getId()));
        member.setProject(project);
        member.setUser(owner);
        member.setRole(ProjectRole.PROJECT_MANAGER);
        memberRepository.save(member);

        for (int i = 0; i < DEFAULT_STATUSES.size(); i++) {
            TaskStatus status = new TaskStatus();
            status.setProject(project);
            status.setName(DEFAULT_STATUSES.get(i).name());
            status.setCategory(DEFAULT_STATUSES.get(i).category());
            status.setSortOrder(i + 1);
            statusRepository.save(status);
        }

        return Mapper.project(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getAvailableProjects(User user) {
        if (user.getSystemRole() == SystemRole.ADMIN) {
            return projectRepository.findAll().stream().map(Mapper::project).toList();
        }
        return memberRepository.findAllByUser_Id(user.getId()).stream()
                .map(m -> Mapper.project(m.getProject()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long id) {
        return Mapper.project(load(id));
    }

    @Transactional
    public ProjectResponse updateProject(Long id, UpdateProjectRequest request) {
        Project project = load(id);
        if (request.name() != null) {
            project.setName(request.name().trim());
        }
        if (request.description() != null) {
            project.setDescription(request.description());
        }
        return Mapper.project(project);
    }

    @Transactional
    public void deleteProject(Long id) {
        projectRepository.delete(load(id));
    }

    private Project load(Long id) {
        return projectRepository.findById(id).orElseThrow(() -> Errors.notFound("Проект не найден"));
    }

    @Transactional
    public ProjectResponse transferOwnership(Long projectId, TransferOwnershipRequest request) {
        Project project = load(projectId);
        User newOwner = userRepository.findById(request.userId())
                .orElseThrow(() -> Errors.notFound("Пользователь не найден"));
        if (newOwner.getSystemRole() != SystemRole.ADMIN) {
            throw Errors.badRequest("Владельцем проекта может быть только администратор");
        }
        if (project.getOwner().getId().equals(newOwner.getId())) {
            return Mapper.project(project);
        }
        ProjectMemberId id = new ProjectMemberId(projectId, newOwner.getId());
        ProjectMember member = memberRepository.findById(id).orElseGet(() -> {
            ProjectMember m = new ProjectMember();
            m.setId(id);
            m.setProject(project);
            m.setUser(newOwner);
            return m;
        });
        member.setRole(ProjectRole.PROJECT_MANAGER);
        memberRepository.save(member);
        project.setOwner(newOwner);
        events.publishEvent(new ProjectEvent(projectId, "MEMBER_CHANGED", newOwner.getId()));
        return Mapper.project(project);
    }
}