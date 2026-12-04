package com.masterypath.learning.repository;

import com.masterypath.learning.entity.LearningPath;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LearningPathRepository extends JpaRepository<LearningPath, String> {

    List<LearningPath> findAllByOrderByCreatedAtDesc();
}
