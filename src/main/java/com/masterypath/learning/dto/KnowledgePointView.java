package com.masterypath.learning.dto;

public record KnowledgePointView(
        String id,
        String title,
        String type,
        double mastery,
        boolean mastered,
        String reviewDueAt) {
}
