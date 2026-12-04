package com.masterypath.learning.grading;

import com.masterypath.learning.dto.OptionView;
import com.masterypath.learning.entity.Question;

import com.masterypath.learning.mapping.QuestionCardMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChoiceGrader implements Grader {
    private final QuestionCardMapper questionCardMapper;

    @Override
    public String type() {
        return "choice";
    }

    @Override
    public GradingDecision grade(Question question, String answer) {
        String normalized = normalize(answer);
        if (normalized.isEmpty()) {
            return GradingDecision.ungraded("answer is empty");
        }
        String expected = normalize(question.getExpectedAnswer());
        for (OptionView option : questionCardMapper.options(question.getOptionsJson())) {
            String label = normalize(option.label());
            String body = normalize(option.body());
            if (normalized.equals(label) || normalized.equals(body)) {
                return label.equals(expected)
                        ? new GradingDecision("correct", "selected the expected option")
                        : new GradingDecision("incorrect", "selected a different option");
            }
        }
        return GradingDecision.ungraded("answer does not match any option");
    }
}
