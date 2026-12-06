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
@Table(name = "knowledge_document")
@Getter
@Setter
@NoArgsConstructor
public class KnowledgeDocument {

    @Id
    private String id;

    @Column(nullable = false)
    private String libraryId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String filename;

    @Column(nullable = false)
    private String fileType;

    @Column(nullable = false)
    private String createdAt;

    public static KnowledgeDocument create(String libraryId, String title,
                                           String filename, String fileType) {
        KnowledgeDocument document = new KnowledgeDocument();
        document.id = UUID.randomUUID().toString();
        document.libraryId = libraryId;
        document.title = title;
        document.filename = filename;
        document.fileType = fileType;
        document.createdAt = Instant.now().toString();
        return document;
    }
}
