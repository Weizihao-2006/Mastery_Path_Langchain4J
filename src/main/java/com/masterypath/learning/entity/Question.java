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
@Table(name = "question")
@Getter
@Setter
@NoArgsConstructor
public class Question {

    @Id
    private String id;

    @Column(nullable = false)
    private String pathId;

    private String knowledgePointId;

    private String sessionId;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String prompt;

    private String optionsJson;

    @Column(nullable = false)
    private String expectedAnswer;

    @Column(nullable = false)
    private String explanation = "";

    @Column(nullable = false)
    private String createdAt;

    public static Question create(String pathId, String sessionId, String knowledgePointId,
                                  String type, String prompt, String optionsJson,
                                  String expectedAnswer, String explanation) {
        Question question = new Question();
        question.id = UUID.randomUUID().toString();
        question.pathId = pathId;
        question.sessionId = sessionId;
        question.knowledgePointId = knowledgePointId == null ? null : knowledgePointId.strip();
        question.type = type;
        question.prompt = prompt.strip();
        question.optionsJson = optionsJson;
        question.expectedAnswer = expectedAnswer.strip();
        question.explanation = explanation == null ? "" : explanation.strip();
        question.createdAt = Instant.now().toString();
        return question;
    }
}
