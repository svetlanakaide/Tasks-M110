package com.example.demo.service;

import com.example.demo.dto.task.TaskHistoryResponse;
import com.example.demo.entity.Task;
import com.example.demo.entity.TaskHistory;
import com.example.demo.entity.User;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.TaskHistoryRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class TaskHistoryService {

    private final TaskHistoryRepository historyRepository;
    private final UserRepository userRepository;

    @Transactional
    public void record(Task task, User actor, String field, Object oldValue, Object newValue) {
        String oldText = oldValue == null ? null : oldValue.toString();
        String newText = newValue == null ? null : newValue.toString();
        if (Objects.equals(oldText, newText)) {
            return;
        }
        TaskHistory history = new TaskHistory();
        history.setTask(task);
        history.setUser(userRepository.getReferenceById(actor.getId()));
        history.setFieldChanged(field);
        history.setOldValue(oldText);
        history.setNewValue(newText);
        historyRepository.save(history);
    }

    @Transactional(readOnly = true)
    public List<TaskHistoryResponse> getHistory(Long taskId) {
        return historyRepository.findAllByTask_IdOrderByUpdatedAtDesc(taskId).stream()
                .map(Mapper::history).toList();
    }
}