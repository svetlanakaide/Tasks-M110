package com.example.demo.service;

import com.example.demo.common.Errors;
import com.example.demo.dto.status.CreateStatusRequest;
import com.example.demo.dto.status.StatusResponse;
import com.example.demo.dto.status.UpdateStatusRequest;
import com.example.demo.entity.Project;
import com.example.demo.entity.TaskStatus;
import com.example.demo.enums.StatusCategory;
import com.example.demo.event.ProjectEvent;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.ProjectRepository;
import com.example.demo.repository.TaskRepository;
import com.example.demo.repository.TaskStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskStatusService {

    private final TaskStatusRepository statusRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public List<StatusResponse> getStatuses(Long projectId) {
        return statusRepository.findAllByProject_IdOrderBySortOrderAsc(projectId).stream()
                .map(Mapper::status).toList();
    }

    @Transactional
    public StatusResponse create(Long projectId, CreateStatusRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> Errors.notFound("Проект не найден"));
        String name = request.name().trim();
        requireUniqueName(projectId, name);

        int nextOrder = statusRepository.findAllByProject_IdOrderBySortOrderAsc(projectId).stream()
                .mapToInt(TaskStatus::getSortOrder).max().orElse(0) + 1;

        TaskStatus status = new TaskStatus();
        status.setProject(project);
        status.setName(name);
        status.setCategory(request.category());
        status.setSortOrder(request.sortOrder() != null ? request.sortOrder() : nextOrder);
        statusRepository.save(status);

        events.publishEvent(new ProjectEvent(projectId, "STATUSES_CHANGED", status.getId()));
        return Mapper.status(status);
    }

    @Transactional
    public StatusResponse update(Long projectId, Long statusId, UpdateStatusRequest request) {
        TaskStatus status = load(projectId, statusId);

        if (request.category() != null && request.category() != status.getCategory()) {
            if (taskRepository.existsByStatus_Id(statusId)) {
                throw Errors.conflict("Нельзя менять категорию статуса, пока в нём есть задачи");
            }
            requireAnotherDoneIfLeavingDone(projectId, status);
            status.setCategory(request.category());
        }
        if (request.name() != null && !request.name().trim().equals(status.getName())) {
            requireUniqueName(projectId, request.name().trim());
            status.setName(request.name().trim());
        }
        if (request.sortOrder() != null) {
            status.setSortOrder(request.sortOrder());
        }
        events.publishEvent(new ProjectEvent(projectId, "STATUSES_CHANGED", statusId));
        return Mapper.status(status);
    }

    @Transactional
    public void delete(Long projectId, Long statusId) {
        TaskStatus status = load(projectId, statusId);
        if (taskRepository.existsByStatus_Id(statusId)) {
            throw Errors.conflict("Нельзя удалить статус, в котором есть задачи");
        }
        if (statusRepository.findAllByProject_IdOrderBySortOrderAsc(projectId).size() <= 1) {
            throw Errors.conflict("В проекте должен остаться хотя бы один статус");
        }
        requireAnotherDoneIfLeavingDone(projectId, status);
        statusRepository.delete(status);
        events.publishEvent(new ProjectEvent(projectId, "STATUSES_CHANGED", statusId));
    }

    private void requireUniqueName(Long projectId, String name) {
        if (statusRepository.existsByProject_IdAndName(projectId, name)) {
            throw Errors.conflict("Статус с таким названием уже есть");
        }
    }

    private void requireAnotherDoneIfLeavingDone(Long projectId, TaskStatus status) {
        if (status.getCategory() != StatusCategory.DONE) {
            return;
        }
        long done = statusRepository.findAllByProject_IdOrderBySortOrderAsc(projectId).stream()
                .filter(s -> s.getCategory() == StatusCategory.DONE).count();
        if (done <= 1) {
            throw Errors.conflict("В проекте должен остаться хотя бы один статус категории DONE");
        }
    }

    private TaskStatus load(Long projectId, Long statusId) {
        return statusRepository.findById(statusId)
                .filter(s -> s.getProject().getId().equals(projectId))
                .orElseThrow(() -> Errors.notFound("Статус не найден в этом проекте"));
    }
}