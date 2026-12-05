package com.masterypath.learning.repository;

import com.masterypath.learning.entity.QuestionAttempt;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuestionAttemptRepository extends JpaRepository<QuestionAttempt, Long> {

    boolean existsByQuestionId(String questionId);

    Optional<QuestionAttempt> findFirstByQuestionIdOrderByIdDesc(String questionId);
}
