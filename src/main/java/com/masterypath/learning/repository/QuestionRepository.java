package com.masterypath.learning.repository;

import com.masterypath.learning.entity.Question;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, String> {

    List<Question> findBySessionIdOrderByCreatedAtDesc(String sessionId);

    List<Question> findBySessionIdOrderByCreatedAtAsc(String sessionId);
}
