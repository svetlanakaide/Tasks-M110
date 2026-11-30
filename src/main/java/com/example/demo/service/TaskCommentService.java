package com.example.demo.service;

import com.example.demo.common.Errors;
import com.example.demo.dto.comment.CommentResponse;
import com.example.demo.dto.comment.CreateCommentRequest;
import com.example.demo.entity.Task;
import com.example.demo.entity.TaskComment;
import com.example.demo.entity.User;
import com.example.demo.enums.ProjectRole;
import com.example.demo.event.ProjectEvent;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.TaskCommentRepository;
import com.example.demo.repository.TaskRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.security.ProjectAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskCommentService {

    private final TaskCommentRepository commentRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ProjectAccess access;
    private final ApplicationEventPublisher events;

    @Transactional
    public CommentResponse addComment(Long taskId, User user, CreateCommentRequest request) {
        Task task = loadTask(taskId);
        Long projectId = task.getProject().getId();
        if (access.roleOf(projectId, user).isEmpty()) {
            throw Errors.forbidden("Вы не участник проекта");
        }
        TaskComment comment = new TaskComment();
        comment.setTask(task);
        comment.setUser(userRepository.getReferenceById(user.getId()));
        comment.setText(request.text().trim());
        commentRepository.save(comment);
        events.publishEvent(new ProjectEvent(projectId, "COMMENT_CHANGED", taskId));
        return Mapper.comment(comment);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getCommentsByTaskId(Long taskId) {
        loadTask(taskId);
        return commentRepository.findAllByTask_IdOrderByCreatedAtAsc(taskId).stream()
                .map(Mapper::comment).toList();
    }

    @Transactional(readOnly = true)
    public CommentResponse getCommentById(Long taskId, Long commentId) {
        return Mapper.comment(loadComment(taskId, commentId));
    }

    @Transactional
    public CommentResponse updateComment(Long taskId, Long commentId, User user, CreateCommentRequest request) {
        TaskComment comment = loadComment(taskId, commentId);
        if (!comment.getUser().getId().equals(user.getId())) {
            throw Errors.forbidden("Редактировать можно только свой комментарий");
        }
        comment.setText(request.text().trim());
        events.publishEvent(new ProjectEvent(comment.getTask().getProject().getId(), "COMMENT_CHANGED", taskId));
        return Mapper.comment(comment);
    }

    @Transactional
    public void deleteComment(Long taskId, Long commentId, User user) {
        TaskComment comment = loadComment(taskId, commentId);
        Long projectId = comment.getTask().getProject().getId();
        boolean author = comment.getUser().getId().equals(user.getId());
        boolean manager = access.roleOf(projectId, user).filter(r -> r == ProjectRole.PROJECT_MANAGER).isPresent();
        if (!author && !manager) {
            throw Errors.forbidden("Удалить комментарий может автор или project manager");
        }
        commentRepository.delete(comment);
        events.publishEvent(new ProjectEvent(projectId, "COMMENT_CHANGED", taskId));
    }

    private Task loadTask(Long taskId) {
        return taskRepository.findById(taskId).orElseThrow(() -> Errors.notFound("Задача не найдена"));
    }

    private TaskComment loadComment(Long taskId, Long commentId) {
        return commentRepository.findById(commentId)
                .filter(c -> c.getTask().getId().equals(taskId))
                .orElseThrow(() -> Errors.notFound("Комментарий не найден"));
    }
}