package com.masterypath.learning.dto;

public record SessionView(
        String id,
        String pathId,
        String mode,
        String knowledgePointId,
        String title,
        String createdAt) {
}
