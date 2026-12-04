package com.masterypath.learning.grading;

import com.masterypath.learning.entity.Question;

import java.util.Locale;

/**
 * 判分策略。按题型注册实现，新增题型只需新增一个 {@code Grader}。
 */
public interface Grader {

    /** 负责的题型，例如 choice / short / open / numeric。 */
    String type();

    GradingDecision grade(Question question, String answer);

    default String normalize(String text) {
        return text == null ? "" : text.strip().toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }
}
