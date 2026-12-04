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
@Table(name = "learning_path")
@Getter
@Setter
@NoArgsConstructor
public class LearningPath {

    @Id
    private String id;

    @Column(nullable = false)
    private String topic;

    @Column(nullable = false)
    private String goal = "";

    @Column(nullable = false)
    private String createdAt;

    @Column(nullable = false)
    private String updatedAt;

    public static LearningPath create(String topic, String goal) {
        LearningPath path = new LearningPath();
        path.id = UUID.randomUUID().toString();
        path.topic = topic;
        path.goal = goal == null ? "" : goal;
        String now = Instant.now().toString();
        path.createdAt = now;
        path.updatedAt = now;
        return path;
    }

    public void touch() {
        this.updatedAt = Instant.now().toString();
    }
}
