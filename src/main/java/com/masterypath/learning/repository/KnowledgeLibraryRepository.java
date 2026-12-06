package com.masterypath.learning.repository;

import com.masterypath.learning.entity.KnowledgeLibrary;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface KnowledgeLibraryRepository extends JpaRepository<KnowledgeLibrary, String> {

    List<KnowledgeLibrary> findAllByOrderByCreatedAtDesc();
}
