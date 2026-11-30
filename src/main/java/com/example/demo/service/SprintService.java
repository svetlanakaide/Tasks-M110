package com.example.demo.service;

import com.example.demo.common.Errors;
import com.example.demo.dto.sprint.ChangeSprintStatusRequest;
import com.example.demo.dto.sprint.CreateSprintRequest;
import com.example.demo.dto.sprint.SprintResponse;
import com.example.demo.dto.sprint.UpdateSprintRequest;
import com.example.demo.dto.task.TaskResponse;
import com.example.demo.dto.task.TaskShortResponse;
import com.example.demo.entity.Project;
import com.example.demo.entity.TaskStatus;
import com.example.demo.entity.Sprint;
import com.example.demo.entity.Task;
import com.example.demo.entity.User;
import com.example.demo.enums.SprintStatus;
import com.example.demo.event.ProjectEvent;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.ProjectRepository;
import com.example.demo.repository.TaskStatusRepository;
import com.example.demo.repository.SprintRepository;
import com.example.demo.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SprintService {

    private final SprintRepository sprintRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final TaskStatusRepository statusRepository;
    private final TaskHistoryService historyService;
    private final ApplicationEventPublisher events;

    @Transactional
    public SprintResponse createSprint(Long projectId, User actor, CreateSprintRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> Errors.notFound("Проект не найден"));
        Sprint sprint = new Sprint();
        sprint.setProject(project);
        sprint.setName(request.name().trim());
        sprint.setStartDate(request.startDate());
        sprint.setEndDate(request.endDate());
        sprint.setStatus(SprintStatus.PLANNED);
        sprintRepository.save(sprint);
        events.publishEvent(new ProjectEvent(projectId, "SPRINT_CHANGED", sprint.getId()));
        return Mapper.sprint(sprint);
    }

    @Transactional(readOnly = true)
    public List<SprintResponse> getSprintsByProjectId(Long projectId) {
        return sprintRepository.findAllByProject_IdOrderByStartDateAsc(projectId).stream()
                .map(Mapper::sprint).toList();
    }

    @Transactional(readOnly = true)
    public SprintResponse getSprintById(Long projectId, Long sprintId) {
        return Mapper.sprint(load(projectId, sprintId));
    }

    @Transactional
    public SprintResponse updateSprint(Long projectId, Long sprintId, User actor, UpdateSprintRequest request) {
        Sprint sprint = load(projectId, sprintId);
        if (sprint.getStatus() == SprintStatus.COMPLETED) {
            throw Errors.conflict("Завершённый спринт изменять нельзя");
        }
        LocalDate start = request.startDate() != null ? request.startDate() : sprint.getStartDate();
        LocalDate end = request.endDate() != null ? request.endDate() : sprint.getEndDate();
        if (start != null && end != null && end.isBefore(start)) {
            throw Errors.badRequest("Дата окончания не может быть раньше даты начала");
        }
        if (request.name() != null) {
            sprint.setName(request.name().trim());
        }
        sprint.setStartDate(start);
        sprint.setEndDate(end);
        if (request.status() != null) {
            changeStatus(sprint, request.status(), actor);
        }
        events.publishEvent(new ProjectEvent(projectId, "SPRINT_CHANGED", sprintId));
        return Mapper.sprint(sprint);
    }

    @Transactional
    public SprintResponse updateSprintStatus(Long projectId, Long sprintId, User actor,
                                             ChangeSprintStatusRequest request) {
        Sprint sprint = load(projectId, sprintId);
        changeStatus(sprint, request.status(), actor);
        events.publishEvent(new ProjectEvent(projectId, "SPRINT_CHANGED", sprintId));
        return Mapper.sprint(sprint);
    }

    @Transactional
    public void deleteSprint(Long projectId, Long sprintId) {
        sprintRepository.delete(load(projectId, sprintId));
        events.publishEvent(new ProjectEvent(projectId, "SPRINT_CHANGED", sprintId));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getSprintTasks(Long projectId, Long sprintId) {
        load(projectId, sprintId);
        return taskRepository.findAllBySprint_Id(sprintId).stream().map(Mapper::task).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, List<TaskShortResponse>> getSprintBoard(Long projectId, Long sprintId) {
        load(projectId, sprintId);
        Map<String, List<TaskShortResponse>> board = new LinkedHashMap<>();
        for (TaskStatus s : statusRepository.findAllByProject_IdOrderBySortOrderAsc(projectId)) {
            board.put(s.getName(), new ArrayList<>());
        }
        for (Task task : taskRepository.findAllBySprint_Id(sprintId)) {
            board.computeIfAbsent(task.getStatus().getName(), k -> new ArrayList<>()).add(Mapper.taskShort(task));
        }
        return board;
    }

    private void changeStatus(Sprint sprint, SprintStatus target, User actor) {
        SprintStatus current = sprint.getStatus();
        if (current == target) {
            return;
        }
        boolean allowed = (current == SprintStatus.PLANNED && target == SprintStatus.ACTIVE)
                || (current == SprintStatus.ACTIVE && target == SprintStatus.COMPLETED);
        if (!allowed) {
            throw Errors.conflict("Недопустимый переход статуса спринта: " + current + " → " + target);
        }
        Long projectId = sprint.getProject().getId();
        if (target == SprintStatus.ACTIVE
                && sprintRepository.existsByProject_IdAndStatus(projectId, SprintStatus.ACTIVE)) {
            throw Errors.conflict("В проекте уже есть активный спринт");
        }
        if (target == SprintStatus.COMPLETED) {
            for (Task task : taskRepository.findAllBySprint_Id(sprint.getId())) {
                if (task.getCompletedAt() == null) {
                    task.setSprint(null);
                    historyService.record(task, actor, "sprint", sprint.getName(), null);
                }
            }
        }
        sprint.setStatus(target);
    }

    private Sprint load(Long projectId, Long sprintId) {
        return sprintRepository.findById(sprintId)
                .filter(s -> s.getProject().getId().equals(projectId))
                .orElseThrow(() -> Errors.notFound("Спринт не найден в этом проекте"));
    }
}