package com.example.demo.service;

import com.example.demo.common.Errors;
import com.example.demo.dto.analytics.ProjectAnalyticsResponse;
import com.example.demo.dto.analytics.ProjectAnalyticsResponse.AssigneeStats;
import com.example.demo.dto.analytics.ProjectAnalyticsResponse.SprintStats;
import com.example.demo.dto.analytics.ProjectAnalyticsResponse.StatusCount;
import com.example.demo.dto.analytics.SprintReportResponse;
import com.example.demo.entity.TaskStatus;
import com.example.demo.entity.Sprint;
import com.example.demo.entity.Task;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.TaskStatusRepository;
import com.example.demo.repository.SprintRepository;
import com.example.demo.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final TaskRepository taskRepository;
    private final SprintRepository sprintRepository;
    private final TaskStatusRepository statusRepository;

    @Transactional(readOnly = true)
    public ProjectAnalyticsResponse getProjectAnalytics(Long projectId) {
        List<Task> tasks = taskRepository.findAllByProject_Id(projectId);

        long done = tasks.stream().filter(t -> t.getCompletedAt() != null).count();
        long backlog = tasks.stream().filter(t -> t.getSprint() == null).count();
        long unassigned = tasks.stream().filter(t -> t.getAssignee() == null && t.getCompletedAt() == null).count();

        OptionalDouble avgMinutes = tasks.stream()
                .filter(t -> t.getCompletedAt() != null)
                .mapToLong(t -> Duration.between(t.getCreatedAt(), t.getCompletedAt()).toMinutes())
                .average();
        Double avgHours = avgMinutes.isPresent() ? Math.round(avgMinutes.getAsDouble() / 60.0 * 10) / 10.0 : null;

        List<SprintStats> sprints = new ArrayList<>();
        for (Sprint sprint : sprintRepository.findAllByProject_IdOrderByStartDateAsc(projectId)) {
            sprints.add(sprintStats(sprint, tasks.stream()
                    .filter(t -> t.getSprint() != null && t.getSprint().getId().equals(sprint.getId()))
                    .toList()));
        }

        return new ProjectAnalyticsResponse(projectId, tasks.size(), done, backlog, unassigned, avgHours,
                statusCounts(projectId, tasks), assigneeStats(tasks), sprints);
    }

    @Transactional(readOnly = true)
    public SprintReportResponse getSprintReport(Long projectId, Long sprintId) {
        Sprint sprint = sprintRepository.findById(sprintId)
                .filter(s -> s.getProject().getId().equals(projectId))
                .orElseThrow(() -> Errors.notFound("Спринт не найден в этом проекте"));
        List<Task> tasks = taskRepository.findAllBySprint_Id(sprintId);
        return new SprintReportResponse(sprintStats(sprint, tasks),
                statusCounts(projectId, tasks), assigneeStats(tasks));
    }

    private List<StatusCount> statusCounts(Long projectId, List<Task> tasks) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (TaskStatus s : statusRepository.findAllByProject_IdOrderBySortOrderAsc(projectId)) {
            counts.put(s.getName(), 0L);
        }
        tasks.forEach(t -> counts.merge(t.getStatus().getName(), 1L, Long::sum));
        return counts.entrySet().stream().map(e -> new StatusCount(e.getKey(), e.getValue())).toList();
    }

    private List<AssigneeStats> assigneeStats(List<Task> tasks) {
        Map<Long, List<Task>> byUser = new LinkedHashMap<>();
        for (Task t : tasks) {
            if (t.getAssignee() != null) {
                byUser.computeIfAbsent(t.getAssignee().getId(), id -> new ArrayList<>()).add(t);
            }
        }
        List<AssigneeStats> result = new ArrayList<>();
        for (List<Task> list : byUser.values()) {
            long done = list.stream().filter(t -> t.getCompletedAt() != null).count();
            long openEstimate = list.stream().filter(t -> t.getCompletedAt() == null)
                    .mapToLong(t -> t.getEstimate() == null ? 0 : t.getEstimate()).sum();
            result.add(new AssigneeStats(Mapper.user(list.get(0).getAssignee()),
                    list.size(), done, list.size() - done, openEstimate));
        }
        return result;
    }

    private SprintStats sprintStats(Sprint sprint, List<Task> tasks) {
        long total = tasks.size();
        long done = tasks.stream().filter(t -> t.getCompletedAt() != null).count();
        long totalEstimate = tasks.stream().mapToLong(t -> t.getEstimate() == null ? 0 : t.getEstimate()).sum();
        long doneEstimate = tasks.stream().filter(t -> t.getCompletedAt() != null)
                .mapToLong(t -> t.getEstimate() == null ? 0 : t.getEstimate()).sum();
        double percent = total == 0 ? 0 : Math.round(done * 1000.0 / total) / 10.0;
        return new SprintStats(sprint.getId(), sprint.getName(), sprint.getStatus(),
                total, done, percent, totalEstimate, doneEstimate);
    }
}