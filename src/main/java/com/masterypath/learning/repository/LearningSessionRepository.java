package com.masterypath.learning.repository;

import com.masterypath.learning.entity.LearningSession;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LearningSessionRepository extends JpaRepository<LearningSession, String> {

    List<LearningSession> findByPathIdOrderByCreatedAtDesc(String pathId);
}
