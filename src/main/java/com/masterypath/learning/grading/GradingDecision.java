package com.masterypath.learning.grading;

public record GradingDecision(String result, String reason) {

    public static GradingDecision ungraded(String reason) {
        return new GradingDecision("ungraded", reason);
    }
}
