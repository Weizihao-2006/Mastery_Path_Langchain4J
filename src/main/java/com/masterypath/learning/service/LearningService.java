package com.masterypath.learning.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.masterypath.learning.dto.*;
import com.masterypath.learning.entity.*;
import com.masterypath.learning.repository.*;

@Service
@RequiredArgsConstructor
public class LearningService {

    private static final Set<String> TYPES = Set.of("memory", "procedure", "concept", "design");
    private static final Set<String> MODES = Set.of("outline", "study", "review");

    private final LearningPathRepository paths;
    private final LearningModuleRepository modules;
    private final KnowledgePointRepository points;
    private final LearningSessionRepository sessions;
    private final ChatMessageRepository messages;

    @Transactional
    public PathView createPath(String topic, String goal) {
        LearningPath path = paths.save(LearningPath.create(topic.strip(), goal));
        return view(path);
    }

    @Transactional(readOnly = true)
    public List<PathSummary> listPaths() {
        return paths.findAllByOrderByCreatedAtDesc().stream()
                .map(path -> {
                    List<LearningModule> ownModules =
                            modules.findByPathIdOrderBySortOrderAsc(path.getId());
                    int pointCount = ownModules.isEmpty() ? 0
                            : points.findByModuleIdInOrderByCreatedAtAsc(
                                    ownModules.stream().map(LearningModule::getId).toList()).size();
                    return new PathSummary(path.getId(), path.getTopic(), path.getGoal(),
                            path.getCreatedAt(), ownModules.size(), pointCount);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public PathView view(String pathId) {
        return view(requirePath(pathId));
    }

    private PathView view(LearningPath path) {
        List<LearningModule> ownModules =
                modules.findByPathIdOrderBySortOrderAsc(path.getId());
        List<KnowledgePoint> ownPoints = ownModules.isEmpty() ? List.of()
                : points.findByModuleIdInOrderByCreatedAtAsc(
                        ownModules.stream().map(LearningModule::getId).toList());
        Map<String, List<KnowledgePoint>> byModule = ownPoints.stream()
                .collect(Collectors.groupingBy(KnowledgePoint::getModuleId));
        List<ModuleView> moduleViews = ownModules.stream()
                .map(module -> new ModuleView(module.getId(), module.getTitle(),
                        module.getSortOrder(),
                        byModule.getOrDefault(module.getId(), List.of()).stream()
                                .map(point -> new KnowledgePointView(point.getId(), point.getTitle(),
                                        point.getType(), point.getMastery(), point.isMastered(),
                                        point.getReviewDueAt()))
                                .toList()))
                .toList();
        return new PathView(path.getId(), path.getTopic(), path.getGoal(),
                path.getCreatedAt(), path.getUpdatedAt(), moduleViews);
    }

    @Transactional
    public ModuleView addModule(String pathId, String title) {
        LearningPath path = requirePath(pathId);
        int order = (int) modules.countByPathId(pathId);
        LearningModule module = modules.save(
                LearningModule.create(pathId, title.strip(), order));
        path.touch();
        paths.save(path);
        return new ModuleView(module.getId(), module.getTitle(), module.getSortOrder(), List.of());
    }

    @Transactional
    public KnowledgePointView addKnowledgePoint(String moduleId, String title, String type) {
        if (!TYPES.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "type must be one of: memory, procedure, concept, design");
        }
        LearningModule module = modules.findById(moduleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "module not found: " + moduleId));
        LearningPath path = requirePath(module.getPathId());
        KnowledgePoint point = points.save(
                KnowledgePoint.create(moduleId, title.strip(), type));
        path.touch();
        paths.save(path);
        return new KnowledgePointView(point.getId(), point.getTitle(), point.getType(),
                point.getMastery(), point.isMastered(), point.getReviewDueAt());
    }

    @Transactional
    public SessionView createSession(String pathId, String mode) {
        requirePath(pathId);
        String normalized = mode == null || mode.isBlank() ? "study" : mode.strip().toLowerCase();
        if (!MODES.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "mode must be one of: outline, study, review");
        }
        LearningSession session = sessions.save(
                LearningSession.create(pathId, normalized, ""));
        return sessionView(session);
    }

    @Transactional(readOnly = true)
    public SessionView requireSessionView(String sessionId) {
        return sessionView(requireSession(sessionId));
    }

    public LearningSession requireSession(String sessionId) {
        return sessions.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "session not found: " + sessionId));
    }

    @Transactional(readOnly = true)
    public List<MessageView> history(String sessionId) {
        requireSession(sessionId);
        return messages.findBySessionIdOrderByIdAsc(sessionId).stream()
                .map(message -> new MessageView(message.getRole(), message.getContent(),
                        message.getCreatedAt()))
                .toList();
    }

    @Transactional
    public void recordMessage(String sessionId, String role, String content) {
        messages.save(ChatMessage.of(sessionId, role, content));
    }

    private LearningPath requirePath(String pathId) {
        return paths.findById(pathId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "path not found: " + pathId));
    }

    private static SessionView sessionView(LearningSession session) {
        return new SessionView(session.getId(), session.getPathId(), session.getMode(),
                session.getTitle(), session.getCreatedAt());
    }
}
