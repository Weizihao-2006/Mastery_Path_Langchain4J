package com.masterypath.learning.repository;

import com.masterypath.coach.CoachStatus;
import com.masterypath.learning.entity.CoachRun;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;

public interface CoachRunRepository extends JpaRepository<CoachRun, String> {

    Optional<CoachRun> findFirstByPathIdAndKnowledgePointIdAndStatusInOrderByCreatedAtDesc(
            String pathId, String knowledgePointId, Collection<CoachStatus> statuses);
}
