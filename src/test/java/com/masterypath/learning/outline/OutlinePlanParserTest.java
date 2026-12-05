package com.masterypath.learning.outline;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OutlinePlanParserTest {

    private final OutlinePlanParser parser = new OutlinePlanParser(new ObjectMapper());

    @Test
    void parsesJsonInsideMarkdownFence() {
        String raw = """
                ```json
                {"modules":[{"title":"一次函数","knowledgePoints":[
                  {"title":"斜率的意义","type":"concept"},
                  {"title":"求解析式","type":"procedure"}
                ]}]}
                ```
                """;

        OutlinePlan plan = parser.parse(raw);

        assertThat(plan.modules()).hasSize(1);
        assertThat(plan.modules().get(0).knowledgePoints())
                .extracting(OutlinePlan.KnowledgePointDraft::type)
                .containsExactly("concept", "procedure");
    }

    @Test
    void rejectsUnknownKnowledgeType() {
        String raw = """
                {"modules":[{"title":"一次函数","knowledgePoints":[
                  {"title":"斜率","type":"unknown"}
                ]}]}
                """;

        assertThatThrownBy(() -> parser.parse(raw))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("类型非法");
    }

    @Test
    void rejectsEmptyModules() {
        assertThatThrownBy(() -> parser.parse("{\"modules\":[]}"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("至少需要一个模块");
    }
}
