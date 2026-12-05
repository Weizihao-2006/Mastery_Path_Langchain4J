package com.masterypath.learning.dto;

import java.util.List;

/** 会话里的题目历史：已答题带判分结果，未答题不带答案。 */
public record QuestionHistoryView(
        String id,
        String type,
        String prompt,
        List<OptionView> options,
        String createdAt,
        AttemptView attempt) {

    public record AttemptView(String answer, String result, String explanation) {
    }
}
