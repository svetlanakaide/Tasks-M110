package com.example.demo.repository;

import com.example.demo.entity.Task;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    @EntityGraph(attributePaths = {"status", "assignee"})
    List<Task> findAllByProject_Id(Long projectId);

    @EntityGraph(attributePaths = {"status", "assignee"})
    List<Task> findAllBySprint_Id(Long sprintId);

    @EntityGraph(attributePaths = {"status", "assignee"})
    List<Task> findAllByAssignee_Id(Long userId);

    @EntityGraph(attributePaths = {"status", "assignee"})
    List<Task> findAllByProject_IdAndAssignee_Id(Long projectId, Long userId);

    List<Task> findAllByReporter_Id(Long userId);

    List<Task> findAllByParent_Id(Long parentId);

    boolean existsByStatus_Id(Long statusId);

    @Query("select t.project.id from Task t where t.id = :taskId")
    Optional<Long> findProjectIdById(@Param("taskId") Long taskId);

    @Modifying(flushAutomatically = true)
    @Query("update Task t set t.assignee = null where t.project.id = :projectId and t.assignee.id = :userId")
    int unassignUser(@Param("projectId") Long projectId, @Param("userId") Long userId);

    @Query("""
            select t.assignee.id, count(t), coalesce(sum(t.estimate), 0L)
            from Task t
            where t.project.id = :projectId and t.assignee is not null and t.completedAt is null
            group by t.assignee.id
            """)
    List<Object[]> workloadByAssignee(@Param("projectId") Long projectId);
}