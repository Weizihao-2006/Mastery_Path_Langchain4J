package com.masterypath.learning.grading;

import com.masterypath.learning.entity.Question;

import org.springframework.stereotype.Component;

@Component
public class OpenGrader implements Grader {

    @Override
    public String type() {
        return "open";
    }

    @Override
    public GradingDecision grade(Question question, String answer) {
        return GradingDecision.ungraded("open questions are not auto-graded yet");
    }
}
