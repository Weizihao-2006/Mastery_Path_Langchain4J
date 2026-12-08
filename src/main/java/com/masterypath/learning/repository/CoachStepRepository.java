package com.masterypath.learning.repository;

import com.masterypath.learning.entity.CoachStep;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CoachStepRepository extends JpaRepository<CoachStep, Long> {

    List<CoachStep> findByRunIdOrderByStepIndexAsc(String runId);
}
