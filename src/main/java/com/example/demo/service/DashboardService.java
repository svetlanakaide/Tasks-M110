package com.example.demo.service;

import com.example.demo.dto.dashboard.DashboardResponse;
import com.example.demo.dto.dashboard.DashboardResponse.ManagerPanel;
import com.example.demo.dto.dashboard.DashboardResponse.MyProject;
import com.example.demo.dto.task.TaskShortResponse;
import com.example.demo.entity.ProjectMember;
import com.example.demo.entity.Sprint;
import com.example.demo.entity.Task;
import com.example.demo.entity.User;
import com.example.demo.enums.ProjectRole;
import com.example.demo.enums.SprintStatus;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.ProjectMemberRepository;
import com.example.demo.repository.SprintRepository;
import com.example.demo.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ProjectMemberRepository memberRepository;
    private final TaskRepository taskRepository;
    private final SprintRepository sprintRepository;

    @Transactional(readOnly = true)
    public DashboardResponse getMyDashboard(User user) {
        List<ProjectMember> memberships = memberRepository.findAllByUser_Id(user.getId());

        List<MyProject> projects = memberships.stream()
                .map(m -> new MyProject(m.getId().getProjectId(), m.getProject().getName(), m.getRole()))
                .toList();

        List<TaskShortResponse> myOpenTasks = taskRepository.findAllByAssignee_Id(user.getId()).stream()
                .filter(t -> t.getCompletedAt() == null)
                .map(Mapper::taskShort)
                .toList();

        List<ManagerPanel> panels = new ArrayList<>();
        for (ProjectMember m : memberships) {
            if (m.getRole() != ProjectRole.PROJECT_MANAGER) {
                continue;
            }
            Long projectId = m.getId().getProjectId();
            List<Task> open = taskRepository.findAllByProject_Id(projectId).stream()
                    .filter(t -> t.getCompletedAt() == null).toList();
            long unassigned = open.stream().filter(t -> t.getAssignee() == null).count();
            Sprint active = sprintRepository.findAllByProject_IdAndStatus(projectId, SprintStatus.ACTIVE)
                    .stream().findFirst().orElse(null);
            panels.add(new ManagerPanel(projectId, m.getProject().getName(),
                    active == null ? null : Mapper.sprint(active), open.size(), unassigned));
        }
        return new DashboardResponse(Mapper.user(user), projects, myOpenTasks, panels);
    }
}