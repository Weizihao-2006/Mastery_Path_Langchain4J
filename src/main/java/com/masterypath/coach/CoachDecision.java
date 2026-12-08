package com.masterypath.coach;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CoachDecision(
        String action,
        String reason,
        String explanation,
        String query,
        String hint,
        CoachQuestionDraft question,
        String summary) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CoachQuestionDraft(
            String type,
            String prompt,
            List<OptionDraft> options,
            String expectedAnswer,
            String explanation) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record OptionDraft(String label, String body) {
    }
}
