package com.masterypath.coach.dto;

public record CoachStepView(
        Long id,
        int stepIndex,
        String type,
        String title,
        String content,
        String tone,
        String createdAt) {
}
