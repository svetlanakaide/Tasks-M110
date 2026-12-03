package com.example.demo.repository;

import com.example.demo.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskStatusRepository extends JpaRepository<TaskStatus, Long> {

    List<TaskStatus> findAllByProject_IdOrderBySortOrderAsc(Long projectId);

    Optional<TaskStatus> findByProject_IdAndName(Long projectId, String name);

    boolean existsByProject_IdAndName(Long projectId, String name);
}