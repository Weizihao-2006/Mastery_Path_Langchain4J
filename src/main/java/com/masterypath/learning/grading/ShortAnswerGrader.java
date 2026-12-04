package com.masterypath.learning.grading;

import com.masterypath.learning.entity.Question;

import org.springframework.stereotype.Component;

@Component
public class ShortAnswerGrader implements Grader {

    @Override
    public String type() {
        return "short";
    }

    @Override
    public GradingDecision grade(Question question, String answer) {
        String normalized = normalize(answer);
        if (normalized.isEmpty()) {
            return GradingDecision.ungraded("answer is empty");
        }
        return normalize(question.getExpectedAnswer()).equals(normalized)
                ? new GradingDecision("correct", "exact match")
                : new GradingDecision("incorrect", "answer does not match expected text");
    }
}
