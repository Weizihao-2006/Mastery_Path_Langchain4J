package com.masterypath.learning.dto;

public record LearningTargetView(
        String knowledgePointId,
        String title,
        String type,
        String moduleTitle,
        double mastery,
        boolean mastered,
        String reviewDueAt) {
}
