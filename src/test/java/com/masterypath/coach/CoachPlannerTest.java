package com.masterypath.coach;

import com.fasterxml.jackson.databind.ObjectMapper;

import dev.langchain4j.model.chat.ChatModel;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CoachPlannerTest {

    private final ChatModel chatModel = mock(ChatModel.class);
    private final CoachPlanner planner = new CoachPlanner(chatModel, new ObjectMapper());

    @Test
    void parsesExplainDecisionWithFences() {
        when(chatModel.chat(anyString())).thenReturn("""
                ```json
                {"action":"explain","reason":"先讲概念","explanation":"斜率表示变化率。"}
                ```
                """);

        CoachDecision decision = planner.decide("context");

        assertThat(decision.action()).isEqualTo("EXPLAIN");
        assertThat(decision.explanation()).contains("变化率");
    }

    @Test
    void parsesQuestionDecision() {
        when(chatModel.chat(anyString())).thenReturn("""
                {"action":"CREATE_QUESTION","reason":"检验理解","question":{
                "type":"choice","prompt":"y=2x 的斜率是？",
                "options":[{"label":"A","body":"1"},{"label":"B","body":"2"}],
                "expectedAnswer":"B","explanation":"系数就是斜率"}}
                """);

        CoachDecision decision = planner.decide("context");

        assertThat(decision.action()).isEqualTo("CREATE_QUESTION");
        assertThat(decision.question().type()).isEqualTo("choice");
        assertThat(decision.question().options()).hasSize(2);
        assertThat(decision.question().expectedAnswer()).isEqualTo("B");
    }

    @Test
    void parsesFinishDecision() {
        when(chatModel.chat(anyString())).thenReturn(
                "{\"action\":\"FINISH\",\"reason\":\"done\",\"summary\":\"已掌握\"}");

        CoachDecision decision = planner.decide("context");

        assertThat(decision.action()).isEqualTo("FINISH");
        assertThat(decision.summary()).isEqualTo("已掌握");
    }

    @Test
    void rejectsInvalidJson() {
        when(chatModel.chat(anyString())).thenReturn("not json");

        assertThatThrownBy(() -> planner.decide("context"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsChoiceWithoutEnoughOptions() {
        when(chatModel.chat(anyString())).thenReturn("""
                {"action":"CREATE_QUESTION","question":{"type":"choice","prompt":"?",
                "options":[{"label":"A","body":"1"}],"expectedAnswer":"A"}}
                """);

        assertThatThrownBy(() -> planner.decide("context"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("至少需要 2 个选项");
    }
}
