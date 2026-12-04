package com.masterypath.learning;

import static org.assertj.core.api.Assertions.assertThat;

import com.masterypath.learning.dto.KnowledgePointView;
import com.masterypath.learning.dto.MessageView;
import com.masterypath.learning.dto.ModuleView;
import com.masterypath.learning.dto.PathView;
import com.masterypath.learning.dto.SessionView;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.List;
import java.util.Map;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LearningApiTest {

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:file:learning-api-test?mode=memory&cache=shared");
        registry.add("langchain4j.open-ai.streaming-chat-model.api-key", () -> "test-key");
        registry.add("langchain4j.open-ai.streaming-chat-model.base-url",
                () -> "http://127.0.0.1:9/v1");
    }

    @Autowired
    TestRestTemplate rest;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void createsPathModuleKnowledgePointAndSession() {
        PathView path = rest.postForObject("/api/paths",
                Map.of("topic", "高中数学 · 一次函数", "goal", "能独立解应用题"),
                PathView.class);
        assertThat(path.id()).isNotBlank();
        assertThat(path.modules()).isEmpty();

        ModuleView module = rest.postForObject("/api/paths/" + path.id() + "/modules",
                Map.of("title", "一次函数的概念"), ModuleView.class);
        assertThat(module.title()).isEqualTo("一次函数的概念");

        KnowledgePointView point = rest.postForObject(
                "/api/modules/" + module.id() + "/knowledge-points",
                Map.of("title", "斜率的意义", "type", "concept"),
                KnowledgePointView.class);
        assertThat(point.type()).isEqualTo("concept");
        assertThat(point.mastery()).isZero();

        PathView loaded = rest.getForObject("/api/paths/" + path.id(), PathView.class);
        assertThat(loaded.modules()).hasSize(1);
        assertThat(loaded.modules().get(0).knowledgePoints())
                .extracting(KnowledgePointView::title)
                .containsExactly("斜率的意义");

        SessionView session = rest.postForObject("/api/paths/" + path.id() + "/sessions",
                Map.of("mode", "study"), SessionView.class);
        assertThat(session.mode()).isEqualTo("study");
        assertThat(rest.getForObject("/api/sessions/" + session.id() + "/messages",
                MessageView[].class)).isEmpty();
    }

    @Test
    void flywayCreatesTheCoreTables() {
        List<String> tables = jdbc.queryForList(
                "select name from sqlite_master where type = 'table'", String.class);
        assertThat(tables).contains(
                "learning_path", "module", "knowledge_point", "learning_session",
                "chat_message", "question", "question_attempt");
    }
}
