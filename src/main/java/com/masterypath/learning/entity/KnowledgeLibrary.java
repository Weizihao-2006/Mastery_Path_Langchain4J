package com.masterypath.learning.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "knowledge_library")
@Getter
@Setter
@NoArgsConstructor
public class KnowledgeLibrary {

    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String createdAt;

    public static KnowledgeLibrary create(String name) {
        KnowledgeLibrary library = new KnowledgeLibrary();
        library.id = UUID.randomUUID().toString();
        library.name = name;
        library.createdAt = Instant.now().toString();
        return library;
    }
}
