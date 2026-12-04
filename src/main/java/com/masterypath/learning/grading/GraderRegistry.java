package com.masterypath.learning.grading;

import com.masterypath.learning.entity.Question;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 按题型选择判分策略。未知题型返回 ungraded，绝不猜。
 */
@Component
public class GraderRegistry {

    private final Map<String, Grader> graders;

    public GraderRegistry(List<Grader> graders) {
        this.graders = graders.stream()
                .collect(Collectors.toUnmodifiableMap(Grader::type, Function.identity()));
    }

    public GradingDecision grade(Question question, String answer) {
        Grader grader = graders.get(question.getType());
        return grader == null
                ? GradingDecision.ungraded("unknown question type: " + question.getType())
                : grader.grade(question, answer);
    }
}
