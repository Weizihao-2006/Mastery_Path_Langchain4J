package com.masterypath.learning.dto;

public record AttemptResult(
        String questionId,
        String result,
        boolean correct,
        String explanation,
        double masteryAfter) {
}
