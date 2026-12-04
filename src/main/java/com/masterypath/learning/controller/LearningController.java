package com.masterypath.learning.controller;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import com.masterypath.learning.dto.*;
import com.masterypath.learning.service.LearningService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class LearningController {

    private final LearningService learningService;

    @PostMapping("/paths")
    public PathView createPath(@Valid @RequestBody CreatePathRequest request) {
        return learningService.createPath(request.topic(), request.goal());
    }

    @GetMapping("/paths")
    public List<PathSummary> listPaths() {
        return learningService.listPaths();
    }

    @GetMapping("/paths/{pathId}")
    public PathView getPath(@PathVariable String pathId) {
        return learningService.view(pathId);
    }

    @PostMapping("/paths/{pathId}/modules")
    public ModuleView addModule(@PathVariable String pathId,
                                @Valid @RequestBody CreateModuleRequest request) {
        return learningService.addModule(pathId, request.title());
    }

    @PostMapping("/modules/{moduleId}/knowledge-points")
    public KnowledgePointView addKnowledgePoint(
            @PathVariable String moduleId,
            @Valid @RequestBody CreateKnowledgePointRequest request) {
        return learningService.addKnowledgePoint(moduleId, request.title(), request.type());
    }

    @PostMapping("/paths/{pathId}/sessions")
    public SessionView createSession(@PathVariable String pathId,
                                     @RequestBody(required = false) CreateSessionRequest request) {
        return learningService.createSession(pathId, request == null ? null : request.mode());
    }

    @GetMapping("/sessions/{sessionId}")
    public SessionView getSession(@PathVariable String sessionId) {
        return learningService.requireSessionView(sessionId);
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public List<MessageView> getMessages(@PathVariable String sessionId) {
        return learningService.history(sessionId);
    }
}
