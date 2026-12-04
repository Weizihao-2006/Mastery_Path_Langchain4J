package com.masterypath.chat;

import com.masterypath.learning.dto.MessageView;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import dev.langchain4j.store.memory.chat.InMemoryChatMemoryStore;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(ChatStreamingTest.MemoryConfig.class)
class ChatStreamingTest {

    @TestConfiguration
    static class MemoryConfig {

        @Bean
        @Primary
        ChatMemoryStore testChatMemoryStore() {
            return new InMemoryChatMemoryStore();
        }
    }

    private static final AtomicReference<String> LAST_REQUEST = new AtomicReference<>("");
    private static final HttpServer FAKE;
    private static final int FAKE_PORT;

    static {
        try {
            FAKE = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            FAKE.createContext("/v1/chat/completions", ChatStreamingTest::handle);
            FAKE.start();
            FAKE_PORT = FAKE.getAddress().getPort();
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @AfterAll
    static void stopFakeModel() {
        FAKE.stop(0);
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:file:chat-streaming-test?mode=memory&cache=shared");
        registry.add("langchain4j.open-ai.streaming-chat-model.base-url",
                () -> "http://127.0.0.1:" + FAKE_PORT + "/v1");
        registry.add("langchain4j.open-ai.streaming-chat-model.api-key", () -> "test-key");
        registry.add("langchain4j.open-ai.streaming-chat-model.model-name", () -> "mock-model");
    }

    @Autowired
    TestRestTemplate rest;

    @LocalServerPort
    int port;

    @Test
    void streamsTokensAndPersistsBothMessages() throws Exception {
        Map<?, ?> path = rest.postForObject("/api/paths",
                Map.of("topic", "一次函数", "goal", "理解斜率"), Map.class);
        Map<?, ?> session = rest.postForObject(
                "/api/paths/" + path.get("id") + "/sessions",
                Map.of("mode", "study"), Map.class);

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + port
                                + "/api/chat/sessions/" + session.get("id") + "/turns"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"message\":\"你好\"}"))
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("content-type").orElse(""))
                .startsWith("text/event-stream");
        assertThat(response.body()).contains("event:token").contains("你").contains("好");
        assertThat(LAST_REQUEST.get()).contains("\"stream\"").contains("\"role\"");

        MessageView[] messages = rest.getForObject(
                "/api/sessions/" + session.get("id") + "/messages", MessageView[].class);
        assertThat(messages).extracting(MessageView::role)
                .containsExactly("user", "assistant");
        assertThat(messages[0].content()).isEqualTo("你好");
        assertThat(messages[1].content()).isEqualTo("你好");
    }

    private static void handle(HttpExchange exchange) throws IOException {
        LAST_REQUEST.set(new String(exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8));
        exchange.getResponseHeaders().add("Content-Type", "text/event-stream; charset=utf-8");
        exchange.sendResponseHeaders(200, 0);
        try (OutputStream out = exchange.getResponseBody()) {
            write(out, "你");
            write(out, "好");
            out.write(("data: {\"id\":\"chatcmpl-test\",\"object\":\"chat.completion.chunk\","
                    + "\"created\":0,\"model\":\"mock-model\",\"choices\":[{\"index\":0,"
                    + "\"delta\":{},\"finish_reason\":\"stop\"}]}\n\n")
                    .getBytes(StandardCharsets.UTF_8));
            out.write("data: [DONE]\n\n".getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
    }

    private static void write(OutputStream out, String content) throws IOException {
        out.write(("data: {\"id\":\"chatcmpl-test\",\"object\":\"chat.completion.chunk\","
                + "\"created\":0,\"model\":\"mock-model\",\"choices\":[{\"index\":0,"
                + "\"delta\":{\"role\":\"assistant\",\"content\":\"" + content + "\"},"
                + "\"finish_reason\":null}]}\n\n")
                .getBytes(StandardCharsets.UTF_8));
        out.flush();
    }
}
