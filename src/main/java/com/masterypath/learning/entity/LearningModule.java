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
@Table(name = "module")
@Getter
@Setter
@NoArgsConstructor
public class LearningModule {

    @Id
    private String id;

    @Column(nullable = false)
    private String pathId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private String createdAt;

    public static LearningModule create(String pathId, String title, int sortOrder) {
        LearningModule module = new LearningModule();
        module.id = UUID.randomUUID().toString();
        module.pathId = pathId;
        module.title = title;
        module.sortOrder = sortOrder;
        module.createdAt = Instant.now().toString();
        return module;
    }
}
