package com.masterypath.learning.service;

import com.masterypath.learning.grading.GraderRegistry;
import com.masterypath.learning.grading.GradingDecision;
import com.masterypath.learning.mapping.LearningViewMapper;
import com.masterypath.learning.mapping.PathViewAssembler;
import com.masterypath.learning.mapping.QuestionCardMapper;
import com.masterypath.learning.policy.MasteryPolicy;
import com.masterypath.learning.policy.ReviewScheduler;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.masterypath.learning.dto.*;
import com.masterypath.learning.entity.*;
import com.masterypath.learning.repository.*;

@Service
@RequiredArgsConstructor
public class LearningService {

    private static final Set<String> TYPES = Set.of("memory", "procedure", "concept", "design");
    private static final Set<String> MODES = Set.of("outline", "study", "review");

    private final LearningPathRepository pathRepository;
    private final LearningModuleRepository moduleRepository;
    private final KnowledgePointRepository knowledgePointRepository;
    private final LearningSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final QuestionRepository questionRepository;
    private final QuestionAttemptRepository attemptRepository;

    private final QuestionCardMapper questionCardMapper;
    private final LearningViewMapper viewMapper;
    private final PathViewAssembler pathViews;

    private final GraderRegistry graderRegistry;

    @Transactional
    public PathView createPath(String topic, String goal) {
        LearningPath path = pathRepository.save(LearningPath.create(topic.strip(), goal));
        return pathViews.assemble(path);
    }

    @Transactional(readOnly = true)
    public List<PathSummary> listPaths() {
        return pathRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(pathViews::summary)
                .toList();
    }

    @Transactional(readOnly = true)
    public PathView view(String pathId) {
        return pathViews.assemble(requirePath(pathId));
    }

    @Transactional
    public ModuleView addModule(String pathId, String title) {
        LearningPath path = requirePath(pathId);
        int order = (int) moduleRepository.countByPathId(pathId);
        LearningModule module = moduleRepository.save(
                LearningModule.create(pathId, title.strip(), order));
        path.touch();
        pathRepository.save(path);
        return viewMapper.toModuleView(module, List.of());
    }

    @Transactional
    public KnowledgePointView addKnowledgePoint(String moduleId, String title, String type) {
        if (!TYPES.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "type must be one of: memory, procedure, concept, design");
        }
        LearningModule module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "module not found: " + moduleId));
        LearningPath path = requirePath(module.getPathId());
        KnowledgePoint point = knowledgePointRepository.save(
                KnowledgePoint.create(moduleId, title.strip(), type));
        path.touch();
        pathRepository.save(path);
        return viewMapper.toKnowledgePointView(point);
    }

    @Transactional
    public SessionView createSession(String pathId, String mode) {
        requirePath(pathId);
        String normalized = mode == null || mode.isBlank() ? "study" : mode.strip().toLowerCase();
        if (!MODES.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "mode must be one of: outline, study, review");
        }
        LearningSession session = sessionRepository.save(
                LearningSession.create(pathId, normalized, ""));
        return viewMapper.toSessionView(session);
    }

    @Transactional(readOnly = true)
    public SessionView requireSessionView(String sessionId) {
        return viewMapper.toSessionView(requireSession(sessionId));
    }

    public LearningSession requireSession(String sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "session not found: " + sessionId));
    }

    @Transactional(readOnly = true)
    public List<MessageView> history(String sessionId) {
        requireSession(sessionId);
        return messageRepository.findBySessionIdOrderByIdAsc(sessionId).stream()
                .map(viewMapper::toMessageView)
                .toList();
    }

    /** 持久化完整聊天记录；模型上下文由 Redis ChatMemoryStore 单独维护。 */
    @Transactional
    public void recordMessage(String sessionId, String role, String content) {
        messageRepository.save(ChatMessage.of(sessionId, role, content));
    }

    @Transactional
    public Question createQuestion(String sessionId, String knowledgePointId, String type,
                                   String prompt, String optionsJson, String expectedAnswer,
                                   String explanation) {
        LearningSession session = requireSession(sessionId);
        String normalizedType = type == null ? "" : type.strip().toLowerCase(Locale.ROOT);
        if (!Set.of("choice", "short", "open").contains(normalizedType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "type must be one of: choice, short, open");
        }
        if (prompt == null || prompt.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "prompt is required");
        }
        if (expectedAnswer == null || expectedAnswer.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "expected_answer is required");
        }
        if ("choice".equals(normalizedType) && (optionsJson == null || optionsJson.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "choice questions need options_json");
        }
        if ("choice".equals(normalizedType)) {
            boolean labelExists = questionCardMapper.options(optionsJson).stream()
                    .anyMatch(option -> option.label().equalsIgnoreCase(expectedAnswer.strip()));
            if (!labelExists) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "expected_answer must be one of the option labels");
            }
        }
        return questionRepository.save(Question.create(session.getPathId(), sessionId, knowledgePointId,
                normalizedType, prompt, optionsJson, expectedAnswer, explanation));
    }

    @Transactional(readOnly = true)
    public QuestionCard latestUnansweredQuestion(String sessionId) {
        requireSession(sessionId);
        for (Question question : questionRepository.findBySessionIdOrderByCreatedAtDesc(sessionId)) {
            if (!attemptRepository.existsByQuestionId(question.getId())) {
                return questionCardMapper.toCard(question);
            }
        }
        return null;
    }

    @Transactional
    public AttemptResult submitAnswer(String sessionId, String questionId, String answer) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "question not found: " + questionId));
        if (!sessionId.equals(question.getSessionId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "question does not belong to session: " + sessionId);
        }

        KnowledgePoint knowledgePoint = question.getKnowledgePointId() == null
                || question.getKnowledgePointId().isBlank()
                ? null : knowledgePointRepository.findById(question.getKnowledgePointId()).orElse(null);
        GradingDecision decision = graderRegistry.grade(question, answer);

        if ("ungraded".equals(decision.result())) {
            double current = knowledgePoint == null ? 0.0 : knowledgePoint.getMastery();
            return new AttemptResult(questionId, decision.result(), false,
                    question.getExplanation(), current);
        }

        attemptRepository.save(QuestionAttempt.of(questionId, answer, decision.result()));

        double masteryAfter = knowledgePoint == null ? 0.0 : knowledgePoint.getMastery();
        if (knowledgePoint != null) {
            MasteryPolicy.Update update = MasteryPolicy.apply(
                    knowledgePoint.getMastery(), decision.result());
            knowledgePoint.setMastery(update.mastery());
            knowledgePoint.setMastered(update.mastered());
            if ("correct".equals(decision.result())) {
                ReviewScheduler.Schedule schedule = ReviewScheduler.afterCorrect(
                        knowledgePoint.getIntervalDays(), Instant.now());
                knowledgePoint.setIntervalDays(schedule.intervalDays());
                knowledgePoint.setReviewDueAt(schedule.reviewDueAt());
            }
            knowledgePoint.setUpdatedAt(Instant.now().toString());
            knowledgePointRepository.save(knowledgePoint);
            masteryAfter = update.mastery();
        }
        return new AttemptResult(questionId, decision.result(),
                "correct".equals(decision.result()), question.getExplanation(), masteryAfter);
    }

    private LearningPath requirePath(String pathId) {
        return pathRepository.findById(pathId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "path not found: " + pathId));
    }
}
