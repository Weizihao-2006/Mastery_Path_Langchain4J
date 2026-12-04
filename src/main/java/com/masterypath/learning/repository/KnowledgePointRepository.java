package com.masterypath.learning.repository;

import com.masterypath.learning.entity.KnowledgePoint;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface KnowledgePointRepository extends JpaRepository<KnowledgePoint, String> {

    List<KnowledgePoint> findByModuleIdOrderByCreatedAtAsc(String moduleId);

    List<KnowledgePoint> findByModuleIdInOrderByCreatedAtAsc(List<String> moduleIds);
}
