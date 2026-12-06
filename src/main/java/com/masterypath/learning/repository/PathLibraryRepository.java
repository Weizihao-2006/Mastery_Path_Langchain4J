package com.masterypath.learning.repository;

import com.masterypath.learning.entity.PathLibrary;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PathLibraryRepository extends JpaRepository<PathLibrary, String> {

    List<PathLibrary> findByPathId(String pathId);

    List<PathLibrary> findByLibraryId(String libraryId);

    boolean existsByPathIdAndLibraryId(String pathId, String libraryId);

    void deleteByPathId(String pathId);

    void deleteByLibraryId(String libraryId);
}
