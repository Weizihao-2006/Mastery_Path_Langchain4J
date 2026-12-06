package com.masterypath.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.masterypath.learning.dto.QuestionCard;
import com.masterypath.learning.rag.KnowledgeDocumentService;
import com.masterypath.learning.service.LearningService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private static final long STREAM_TIMEOUT_MS = Duration.ofMinutes(5).toMillis();

    private final TutorAssistant assistant;
    private final LearningService learningService;
    private final KnowledgeDocumentService documentService;
    private final ObjectMapper objectMapper;

    /**
     * 一轮对话：SSE 流式返回 token，结束后把 user / assistant 两条消息落库。
     *
     * <p>POST 不能用浏览器原生 EventSource，前端用 fetch + ReadableStream 读取。
     */
    @PostMapping(value = "/sessions/{sessionId}/turns",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter turn(@PathVariable String sessionId,
                           @Valid @RequestBody ChatRequest request) {
        learningService.requireSession(sessionId);
        learningService.ensureSessionKnowledgePoint(sessionId);

        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MS);
        StringBuilder answer = new StringBuilder();

        assistant.chat(sessionId, request.message(),
                        learningService.sessionContext(sessionId),
                        documentService.contextForSession(sessionId, request.message()))
                .onPartialResponse(token -> {
                    answer.append(token);
                    send(emitter, "token", token);
                })
                .onCompleteResponse(response -> {
                    try {
                        learningService.recordMessage(sessionId, "user", request.message());
                        learningService.recordMessage(sessionId, "assistant", answer.toString());
                        QuestionCard card = learningService.latestUnansweredQuestion(sessionId);
                        if (card != null) {
                            send(emitter, "question", objectMapper.writeValueAsString(card));
                        }
                        send(emitter, "done", answer.toString());
                        emitter.complete();
                    } catch (Exception e) {
                        emitter.completeWithError(e);
                    }
                })
                .onError(emitter::completeWithError)
                .start();

        return emitter;
    }

    private static void send(SseEmitter emitter, String event, String data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
