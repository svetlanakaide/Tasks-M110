package com.example.demo.repository;

import com.example.demo.entity.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecommendationRepository extends JpaRepository<Recommendation, Long> {

    List<Recommendation> findAllByTask_IdOrderByLevelAscIdAsc(Long taskId);

    List<Recommendation> findAllByTask_IdAndSuggestedUser_Id(Long taskId, Long userId);

    List<Recommendation> findAllByTask_IdAndAcceptedIsNull(Long taskId);

    void deleteAllByTask_IdAndAcceptedIsNull(Long taskId);
}