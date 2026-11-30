package com.example.demo.service;

import com.example.demo.common.Errors;
import com.example.demo.dto.task.*;
import com.example.demo.entity.*;
import com.example.demo.enums.ProjectRole;
import com.example.demo.enums.SprintStatus;
import com.example.demo.enums.StatusCategory;
import com.example.demo.event.ProjectEvent;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.*;
import com.example.demo.security.ProjectAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final SprintRepository sprintRepository;
    private final UserRepository userRepository;
    private final ProjectMemberRepository memberRepository;
    private final TaskStatusRepository statusRepository;
    private final TaskHistoryService historyService;
    private final ProjectAccess access;
    private final ApplicationEventPublisher events;

    // ---------- чтение ----------

    @Transactional(readOnly = true)
    public List<TaskShortResponse> getProjectTasks(Long projectId, String status, Long sprintId,
                                                   Long assigneeId, boolean backlog) {
        return taskRepository.findAllByProject_Id(projectId).stream()
                .filter(t -> status == null || status.equals(t.getStatus().getName()))
                .filter(t -> sprintId == null || (t.getSprint() != null && t.getSprint().getId().equals(sprintId)))
                .filter(t -> assigneeId == null || (t.getAssignee() != null && t.getAssignee().getId().equals(assigneeId)))
                .filter(t -> !backlog || t.getSprint() == null)
                .map(Mapper::taskShort)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskShortResponse> getMyTasks(Long projectId, User user) {
        return taskRepository.findAllByProject_IdAndAssignee_Id(projectId, user.getId()).stream()
                .map(Mapper::taskShort).toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long projectId, Long taskId) {
        return Mapper.task(load(projectId, taskId));
    }

    @Transactional(readOnly = true)
    public List<TaskHistoryResponse> getTaskHistory(Long projectId, Long taskId) {
        load(projectId, taskId);
        return historyService.getHistory(taskId);
    }

    // ---------- создание ----------

    @Transactional
    public TaskResponse createTask(Long projectId, User actor, CreateTaskRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> Errors.notFound("Проект не найден"));
        ProjectRole role = roleOf(projectId, actor);
        boolean manager = role == ProjectRole.PROJECT_MANAGER;
        if (!manager && (request.assigneeId() != null || request.sprintId() != null)) {
            throw Errors.forbidden("Назначать исполнителя и планировать спринт может только project manager");
        }

        TaskStatus status = request.status() != null
                ? requireStatus(projectId, request.status())
                : defaultStatus(projectId);

        Task task = new Task();
        task.setProject(project);
        task.setReporter(userRepository.getReferenceById(actor.getId()));
        task.setName(request.name().trim());
        task.setDescription(request.description());
        task.setStatus(status);
        task.setPriority(request.priority() != null ? request.priority() : 3);
        task.setEstimate(request.estimate());
        task.setRequirement(request.requirement());
        if (status.getCategory() == StatusCategory.DONE) {
            task.setCompletedAt(LocalDateTime.now());
        }
        if (request.sprintId() != null) {
            task.setSprint(requireSprint(projectId, request.sprintId()));
        }
        if (request.parentId() != null) {
            task.setParent(requireParent(projectId, request.parentId(), null));
        }
        if (request.assigneeId() != null) {
            task.setAssignee(requireMemberUser(projectId, request.assigneeId()));
        }
        taskRepository.save(task);
        historyService.record(task, actor, "task", null, "created");

        publish(projectId, "TASK_CREATED", task.getId());
        return Mapper.task(task);
    }

    // ---------- изменение ----------

    @Transactional
    public TaskResponse updateTask(Long projectId, Long taskId, User actor, UpdateTaskRequest request) {
        Task task = load(projectId, taskId);
        ProjectRole role = roleOf(projectId, actor);
        boolean manager = role == ProjectRole.PROJECT_MANAGER;
        boolean assignee = isAssignee(task, actor);
        boolean canEdit = manager || role == ProjectRole.ANALYST || assignee
                || task.getReporter().getId().equals(actor.getId());
        if (!canEdit) {
            throw Errors.forbidden("Нет прав на изменение этой задачи");
        }

        if (request.name() != null && !request.name().trim().equals(task.getName())) {
            historyService.record(task, actor, "name", task.getName(), request.name().trim());
            task.setName(request.name().trim());
        }
        if (request.description() != null && !request.description().equals(task.getDescription())) {
            historyService.record(task, actor, "description", task.getDescription(), request.description());
            task.setDescription(request.description());
        }
        if (request.estimate() != null && !request.estimate().equals(task.getEstimate())) {
            historyService.record(task, actor, "estimate", task.getEstimate(), request.estimate());
            task.setEstimate(request.estimate());
        }
        if (request.requirement() != null && !request.requirement().equals(task.getRequirement())) {
            historyService.record(task, actor, "requirement", task.getRequirement(), request.requirement());
            task.setRequirement(request.requirement());
        }
        if (request.priority() != null) {
            requireManager(manager);
            applyPriority(task, request.priority(), actor);
        }
        if (request.sprintId() != null) {
            requireManager(manager);
            applySprint(task, request.sprintId(), actor);
        }
        if (request.parentId() != null) {
            Task parent = requireParent(projectId, request.parentId(), task.getId());
            Long oldParent = task.getParent() == null ? null : task.getParent().getId();
            if (!Objects.equals(oldParent, parent.getId())) {
                historyService.record(task, actor, "parent", oldParent, parent.getId());
                task.setParent(parent);
            }
        }
        if (request.status() != null) {
            if (!manager && !assignee) {
                throw Errors.forbidden("Менять статус может исполнитель или project manager");
            }
            applyStatus(task, requireStatus(projectId, request.status()), actor);
        }
        publish(projectId, "TASK_UPDATED", taskId);
        return Mapper.task(task);
    }

    @Transactional
    public TaskResponse updateTaskStatus(Long projectId, Long taskId, User actor, TaskStatusUpdateRequest request) {
        Task task = load(projectId, taskId);
        boolean manager = roleOf(projectId, actor) == ProjectRole.PROJECT_MANAGER;
        if (!manager && !isAssignee(task, actor)) {
            throw Errors.forbidden("Менять статус может исполнитель или project manager");
        }
        applyStatus(task, requireStatus(projectId, request.status()), actor);
        publish(projectId, "TASK_UPDATED", taskId);
        return Mapper.task(task);
    }

    /** assigneeId = null снимает исполнителя. */
    @Transactional
    public TaskResponse assignTask(Long projectId, Long taskId, User actor, AssignTaskRequest request) {
        Task task = load(projectId, taskId);
        requireManager(roleOf(projectId, actor) == ProjectRole.PROJECT_MANAGER);
        User newAssignee = request.assigneeId() == null ? null : requireMemberUser(projectId, request.assigneeId());
        historyService.record(task, actor, "assignee",
                task.getAssignee() == null ? null : task.getAssignee().getUsername(),
                newAssignee == null ? null : newAssignee.getUsername());
        task.setAssignee(newAssignee);
        publish(projectId, "TASK_UPDATED", taskId);
        return Mapper.task(task);
    }

    /** sprintId = null возвращает задачу в бэклог. */
    @Transactional
    public TaskResponse moveTaskToSprint(Long projectId, Long taskId, User actor, MoveTaskToSprintRequest request) {
        Task task = load(projectId, taskId);
        requireManager(roleOf(projectId, actor) == ProjectRole.PROJECT_MANAGER);
        applySprint(task, request.sprintId(), actor);
        publish(projectId, "TASK_UPDATED", taskId);
        return Mapper.task(task);
    }

    @Transactional
    public TaskResponse updateTaskPriority(Long projectId, Long taskId, User actor, UpdateTaskPriorityRequest request) {
        Task task = load(projectId, taskId);
        requireManager(roleOf(projectId, actor) == ProjectRole.PROJECT_MANAGER);
        applyPriority(task, request.priority(), actor);
        publish(projectId, "TASK_UPDATED", taskId);
        return Mapper.task(task);
    }

    @Transactional
    public void deleteTask(Long projectId, Long taskId, User actor) {
        Task task = load(projectId, taskId);
        requireManager(roleOf(projectId, actor) == ProjectRole.PROJECT_MANAGER);
        taskRepository.delete(task);
        publish(projectId, "TASK_DELETED", taskId);
    }


    private void applyStatus(Task task, TaskStatus status, User actor) {
        TaskStatus old = task.getStatus();
        if (old.getId().equals(status.getId())) {
            return;
        }
        task.setStatus(status);
        if (status.getCategory() == StatusCategory.DONE) {
            if (task.getCompletedAt() == null) {
                task.setCompletedAt(LocalDateTime.now());
            }
        } else {
            task.setCompletedAt(null);
        }
        historyService.record(task, actor, "status", old.getName(), status.getName());
    }

    private void applyPriority(Task task, Integer priority, User actor) {
        if (!priority.equals(task.getPriority())) {
            historyService.record(task, actor, "priority", task.getPriority(), priority);
            task.setPriority(priority);
        }
    }

    private void applySprint(Task task, Long sprintId, User actor) {
        Long oldId = task.getSprint() == null ? null : task.getSprint().getId();
        if (Objects.equals(oldId, sprintId)) {
            return;
        }
        Sprint target = sprintId == null ? null : requireSprint(task.getProject().getId(), sprintId);
        historyService.record(task, actor, "sprint",
                task.getSprint() == null ? null : task.getSprint().getName(),
                target == null ? null : target.getName());
        task.setSprint(target);
    }

    private Task load(Long projectId, Long taskId) {
        return taskRepository.findById(taskId)
                .filter(t -> t.getProject().getId().equals(projectId))
                .orElseThrow(() -> Errors.notFound("Задача не найдена в этом проекте"));
    }

    private ProjectRole roleOf(Long projectId, User user) {
        return access.roleOf(projectId, user).orElseThrow(() -> Errors.forbidden("Вы не участник проекта"));
    }

    private static void requireManager(boolean manager) {
        if (!manager) {
            throw Errors.forbidden("Это действие доступно только project manager'у");
        }
    }

    private static boolean isAssignee(Task task, User user) {
        return task.getAssignee() != null && task.getAssignee().getId().equals(user.getId());
    }

    private TaskStatus requireStatus(Long projectId, String name) {
        return statusRepository.findByProject_IdAndName(projectId, name.trim())
                .orElseThrow(() -> Errors.badRequest("В проекте нет статуса «" + name + "»"));
    }

    private TaskStatus defaultStatus(Long projectId) {
        List<TaskStatus> all = statusRepository.findAllByProject_IdOrderBySortOrderAsc(projectId);
        return all.stream().filter(s -> s.getCategory() == StatusCategory.TODO).findFirst()
                .or(() -> all.stream().findFirst())
                .orElseThrow(() -> Errors.conflict("В проекте не настроены статусы"));
    }

    private Sprint requireSprint(Long projectId, Long sprintId) {
        Sprint sprint = sprintRepository.findById(sprintId)
                .filter(s -> s.getProject().getId().equals(projectId))
                .orElseThrow(() -> Errors.notFound("Спринт не найден в этом проекте"));
        if (sprint.getStatus() == SprintStatus.COMPLETED) {
            throw Errors.conflict("Нельзя планировать задачи в завершённый спринт");
        }
        return sprint;
    }

    private Task requireParent(Long projectId, Long parentId, Long selfId) {
        Task parent = taskRepository.findById(parentId)
                .filter(t -> t.getProject().getId().equals(projectId))
                .orElseThrow(() -> Errors.notFound("Родительская задача не найдена в этом проекте"));
        for (Task cur = parent; cur != null; cur = cur.getParent()) {
            if (selfId != null && cur.getId().equals(selfId)) {
                throw Errors.badRequest("Циклическая вложенность задач");
            }
        }
        return parent;
    }

    private User requireMemberUser(Long projectId, Long userId) {
        if (!memberRepository.existsByProject_IdAndUser_Id(projectId, userId)) {
            throw Errors.badRequest("Пользователь не участвует в проекте");
        }
        return userRepository.getReferenceById(userId);
    }

    private void publish(Long projectId, String type, Long id) {
        events.publishEvent(new ProjectEvent(projectId, type, id));
    }
}