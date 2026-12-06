package com.masterypath.learning.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "learning_path_library")
@Getter
@Setter
@NoArgsConstructor
public class PathLibrary {

    @Id
    private String id;

    @Column(nullable = false)
    private String pathId;

    @Column(nullable = false)
    private String libraryId;

    public static PathLibrary create(String pathId, String libraryId) {
        PathLibrary link = new PathLibrary();
        link.id = UUID.randomUUID().toString();
        link.pathId = pathId;
        link.libraryId = libraryId;
        return link;
    }
}
