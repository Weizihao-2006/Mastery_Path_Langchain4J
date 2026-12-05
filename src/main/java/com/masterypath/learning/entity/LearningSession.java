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
@Table(name = "learning_session")
@Getter
@Setter
@NoArgsConstructor
public class LearningSession {

    @Id
    private String id;

    @Column(nullable = false)
    private String pathId;

    @Column(nullable = false)
    private String mode;

    private String knowledgePointId;

    @Column(nullable = false)
    private String title = "";

    @Column(nullable = false)
    private String createdAt;

    @Column(nullable = false)
    private String updatedAt;

    public static LearningSession create(String pathId, String mode, String title) {
        return create(pathId, mode, title, null);
    }

    public static LearningSession create(String pathId, String mode, String title,
                                         String knowledgePointId) {
        LearningSession session = new LearningSession();
        session.id = UUID.randomUUID().toString();
        session.pathId = pathId;
        session.mode = mode;
        session.title = title == null ? "" : title;
        session.knowledgePointId = knowledgePointId == null || knowledgePointId.isBlank()
                ? null : knowledgePointId.strip();
        String now = Instant.now().toString();
        session.createdAt = now;
        session.updatedAt = now;
        return session;
    }
}
