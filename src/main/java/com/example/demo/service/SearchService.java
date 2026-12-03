package com.example.demo.service;

import com.example.demo.dto.search.SearchResponse;
import com.example.demo.dto.user.UserShortResponse;
import com.example.demo.entity.ProjectMember;
import com.example.demo.entity.User;
import com.example.demo.mapper.Mapper;
import com.example.demo.enums.ProjectRole;
import com.example.demo.enums.SystemRole;
import com.example.demo.repository.ProjectMemberRepository;
import com.example.demo.repository.ProjectRepository;
import com.example.demo.repository.TaskRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SearchService {
    private final ProjectMemberRepository members;
    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public SearchResponse search(User actor, String rawQuery) {
        String q = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
        if (q.length() < 2) return new SearchResponse(List.of(), List.of(), List.of());

        List<ProjectMember> memberships = members.findAllByUser_Id(actor.getId());
        Set<Long> projectIds = actor.getSystemRole() == SystemRole.ADMIN
                ? projects.findAll().stream().map(p -> p.getId()).collect(Collectors.toSet())
                : memberships.stream().map(m -> m.getId().getProjectId()).collect(Collectors.toSet());
        List<SearchResponse.ProjectResult> projectResults;
        if (actor.getSystemRole() == SystemRole.ADMIN) {
            var allProjects = projects.findAll();
            projectResults = allProjects.stream()
                    .filter(p -> contains(p.getName(), q))
                    .map(p -> new SearchResponse.ProjectResult(p.getId(), p.getName(), ProjectRole.PROJECT_MANAGER))
                    .limit(8).toList();
        } else {
            projectResults = memberships.stream()
                    .filter(m -> contains(m.getProject().getName(), q))
                    .map(m -> new SearchResponse.ProjectResult(m.getProject().getId(), m.getProject().getName(), m.getRole()))
                    .limit(8).toList();
        }

        List<SearchResponse.TaskResult> taskResults = projectIds.stream()
                .flatMap(pid -> tasks.findAllByProject_Id(pid).stream())
                .filter(t -> contains(t.getName(), q) || contains(t.getStatus().getName(), q)
                        || contains(t.getRequirement(), q))
                .limit(12)
                .map(t -> new SearchResponse.TaskResult(t.getId(), t.getProject().getId(),
                        t.getProject().getName(), t.getName(), t.getStatus().getName()))
                .toList();

        List<UserShortResponse> userResults = users.findAll().stream()
                .filter(u -> contains(u.getUsername(), q))
                .limit(8).map(Mapper::user).toList();
        return new SearchResponse(projectResults, taskResults, userResults);
    }

    private static boolean contains(String value, String q) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(q);
    }
}
