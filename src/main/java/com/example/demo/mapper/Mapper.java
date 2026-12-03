package com.example.demo.mapper;

import com.example.demo.dto.comment.CommentResponse;
import com.example.demo.dto.project.ProjectMemberResponse;
import com.example.demo.dto.project.ProjectResponse;
import com.example.demo.dto.recommendation.RecommendationResponse;
import com.example.demo.dto.skill.SkillResponse;
import com.example.demo.dto.skill.UserSkillResponse;
import com.example.demo.dto.sprint.SprintResponse;
import com.example.demo.dto.status.StatusResponse;
import com.example.demo.dto.task.TaskHistoryResponse;
import com.example.demo.dto.task.TaskResponse;
import com.example.demo.dto.task.TaskShortResponse;
import com.example.demo.dto.user.UserResponse;
import com.example.demo.dto.user.UserShortResponse;
import com.example.demo.entity.*;

public final class Mapper {

    private Mapper() {
    }

    public static UserShortResponse user(User u) {
        return u == null ? null : new UserShortResponse(u.getId(), u.getUsername());
    }

    public static UserResponse userFull(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getSystemRole(), u.getCreatedAt());
    }

    public static ProjectResponse project(Project p) {
        return new ProjectResponse(p.getId(), p.getName(), p.getDescription(), user(p.getOwner()), p.getCreatedAt());
    }

    public static ProjectMemberResponse member(ProjectMember m) {
        return new ProjectMemberResponse(m.getId().getProjectId(), user(m.getUser()), m.getRole());
    }

    public static SprintResponse sprint(Sprint s) {
        return new SprintResponse(s.getId(), s.getProject().getId(), s.getName(),
                s.getStartDate(), s.getEndDate(), s.getStatus());
    }

    public static TaskResponse task(Task t) {
        return new TaskResponse(
                t.getId(), t.getProject().getId(),
                t.getSprint() == null ? null : t.getSprint().getId(),
                t.getParent() == null ? null : t.getParent().getId(),
                t.getStatus().getName(), t.getName(), t.getDescription(), t.getPriority(),
                user(t.getAssignee()), user(t.getReporter()),
                t.getEstimate(), t.getRequirement(),
                t.getCreatedAt(), t.getUpdatedAt(), t.getCompletedAt());
    }

    public static TaskShortResponse taskShort(Task t) {
        return new TaskShortResponse(
                t.getId(),
                t.getParent() == null ? null : t.getParent().getId(),
                t.getStatus().getName(), t.getName(), t.getPriority(),
                user(t.getAssignee()), t.getEstimate(), t.getProject().getId(),
                t.getProject().getName(), t.getSprint() == null ? null : t.getSprint().getId());
    }

    public static CommentResponse comment(TaskComment c) {
        return new CommentResponse(c.getId(), c.getTask().getId(), user(c.getUser()),
                c.getText(), c.getCreatedAt(), c.getUpdatedAt());
    }

    public static TaskHistoryResponse history(TaskHistory h) {
        return new TaskHistoryResponse(h.getId(), h.getTask().getId(), user(h.getUser()),
                h.getFieldChanged(), h.getOldValue(), h.getNewValue(), h.getUpdatedAt());
    }

    public static RecommendationResponse recommendation(Recommendation r) {
        return new RecommendationResponse(r.getId(), r.getTask().getId(), user(r.getSuggestedUser()),
                r.getReason(), r.getAccepted(), r.getLevel());
    }

    public static StatusResponse status(TaskStatus s) {
        return new StatusResponse(s.getId(), s.getProject().getId(), s.getName(), s.getCategory(), s.getSortOrder());
    }

    public static SkillResponse skill(Skill s) {
        return new SkillResponse(s.getId(), s.getName());
    }

    public static UserSkillResponse userSkill(UserSkill us) {
        return new UserSkillResponse(us.getId().getSkillId(), us.getSkill().getName(), us.getLevel());
    }
}