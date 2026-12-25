package com.masterypath.coach.service;

import com.masterypath.coach.TextUtil;
import com.masterypath.coach.domain.CoachRun;
import com.masterypath.coach.domain.CoachStatus;
import com.masterypath.coach.domain.CoachStepType;
import com.masterypath.coach.dto.CoachRunView;
import com.masterypath.coach.dto.CoachStartRequest;
import com.masterypath.coach.planning.CoachContextBuilder;
import com.masterypath.coach.planning.CoachTutor;
import com.masterypath.learning.dto.AttemptResult;
import com.masterypath.learning.dto.QuestionCard;
import com.masterypath.learning.dto.QuestionDraft;
import com.masterypath.learning.dto.SessionView;
import com.masterypath.learning.entity.KnowledgePoint;
import com.masterypath.learning.entity.QuestionAttempt;
import com.masterypath.learning.policy.MasteryPolicy;
import com.masterypath.learning.repository.QuestionAttemptRepository;
import com.masterypath.learning.repository.QuestionRepository;
import com.masterypath.learning.service.LearningService;
import dev.langchain4j.service.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CoachService {
    public static final String REPLACEMENT_REPLY = "已按你的要求换题，原题已作废。";
    private static final int MAX_STEPS = 12;
    private static final int MAX_CONSECUTIVE_FAILURES = 3;

    private final CoachRunStore runStore;
    private final CoachTargetResolver targetResolver;
    private final LearningService learningService;
    private final CoachViewAssembler viewAssembler;
    private final QuestionAttemptRepository attemptRepository;
    private final QuestionRepository questions;
    private final CoachContextBuilder contextBuilder;
    private final CoachTutor tutor;
    private final TransactionTemplate transactions;

    /**
     * 开启一段会话，包括库层面创建 session 和 run
     */
    public CoachRunView start(CoachStartRequest request) {
        String pathId = request.pathId().strip();
        String knowledgePointId = request.knowledgePointId().strip();
        CoachTargetResolver.Target target = targetResolver.resolve(pathId, knowledgePointId);

        Optional<CoachRun> active = runStore.findActive(pathId, knowledgePointId);
        if (active.isPresent()) return viewAssembler.assemble(active.get());

        SessionView session = learningService.createSession(pathId, "coach", knowledgePointId);
        CoachRun run = runStore.create(pathId, knowledgePointId, session.id(),
                "掌握「" + target.point().getTitle() + "」",
                target.point().getMastery(), MasteryPolicy.PASS_THRESHOLD, MAX_STEPS);
        return viewAssembler.assemble(request.defer() ? run : teach(run));
    }

    public CoachRunView view(String runId) { return viewAssembler.assemble(runStore.require(runId)); }

    public Optional<CoachRunView> latest(String pathId, String knowledgePointId) {
        return runStore.findLatest(pathId, knowledgePointId).map(viewAssembler::assemble);
    }

    public QuestionCard unansweredQuestion(String sessionId) {
        return runStore.findBySession(sessionId).map(viewAssembler::assemble)
                .filter(run -> run.pendingAttempt() == null).map(CoachRunView::pendingQuestion)
                .orElse(null);
    }

    public CoachRunView answer(String runId, String questionId, String answer) {
        CoachRun run = requireAnswerableRun(runId, questionId);
        if (run.getStatus() == CoachStatus.WAITING_REVIEW) return viewAssembler.assemble(run);

        var evaluated = attemptRepository.existsByQuestionId(questionId) ? null
                : learningService.evaluateAnswer(run.getSessionId(), questionId, answer);
        return transactions.execute(transaction -> {
            // 模型判分期间题目可能已更换或提交。以当前状态为准。
            CoachRun current = requireAnswerableRun(runId, questionId);
            if (current.getStatus() == CoachStatus.WAITING_ANSWER) {
                if (evaluated != null && !attemptRepository.existsByQuestionId(questionId)) {
                    if (!evaluated.decision().isGraded()) {
                        throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, evaluated.decision().reason());
                    }
                    learningService.recordAnswer(evaluated);
                }
                current.setStatus(CoachStatus.WAITING_REVIEW);
                runStore.save(current);
            }
            return viewAssembler.assemble(current);
        });
    }

    private CoachRun requireAnswerableRun(String runId, String questionId) {
        CoachRun run = runStore.require(runId);
        if (!run.awaitsInput() || !Objects.equals(run.getPendingQuestionId(), questionId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "题目已变更，请刷新教练会话。");
        }
        return run;
    }

    public AttemptResult answerInSession(String sessionId, String questionId, String answer) {
        CoachRun run = runStore.findBySession(sessionId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.CONFLICT, "这个会话暂无教练题目。"));
        CoachRunView view = answer(run.getId(), questionId, answer);
        var attempt = view.pendingAttempt();
        return new AttemptResult(questionId, attempt.result(), "correct".equals(attempt.result()),
                attempt.explanation(), view.masteryCurrent());
    }

    public CoachRunView replaceQuestion(String runId, String questionId, String feedback) {
        CoachRun run = requireReplaceableQuestion(runId, questionId);
        KnowledgePoint point = targetResolver.resolve(run.getPathId(), run.getKnowledgePointId()).point();
        return replaceQuestion(new Conversation(contextBuilder.conversation(run, point), runId, questionId), feedback);
    }

    /** 聊天换题直接复用本轮已组装的题目和上下文，模型返回后在写事务内重新检查题目。 */
    public CoachRunView replaceQuestion(Conversation turn, String feedback) {
        String questionId = turn.replaceableQuestionId();
        if (questionId == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "当前没有可更换的题目。");
        }
        String message = feedback == null ? "" : feedback.strip();
        QuestionDraft draft;
        try {
            draft = tutor.replaceQuestion(turn.context(), message);
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "换题失败，当前题目仍可作答。", e);
        }
        if (questions.findById(questionId)
                .filter(question -> question.getPrompt().equals(draft.prompt())).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "教练返回了相同题目，请再试一次。");
        }
        return transactions.execute(transaction -> {
            CoachRun current = requireReplaceableQuestion(turn.runId(), questionId);
            presentQuestion(current, draft);
            if (!message.isBlank()) {
                learningService.recordConversationTurn(current.getSessionId(), message, REPLACEMENT_REPLY);
            }
            return viewAssembler.assemble(current);
        });
    }

    /** 用同一次读取绑定对话内容和可操作的题目，避免迟到的工具调用替换下一题。 */
    public record Conversation(String context, String runId, String replaceableQuestionId) {}

    @Transactional(readOnly = true)
    public Conversation conversationContext(String sessionId, String visibleQuestionId) {
        CoachRun run = runStore.findBySession(sessionId).orElse(null);
        KnowledgePoint point = run == null ? null : targetResolver.findPoint(run.getKnowledgePointId()).orElse(null);
        if (point == null) {
            return new Conversation(learningService.sessionContext(sessionId), null, null);
        }
        String questionId = run.getPendingQuestionId();
        boolean matches = visibleQuestionId == null || visibleQuestionId.equals(questionId);
        return new Conversation(contextBuilder.conversation(run, point), run.getId(),
                matches && canReplace(run) ? questionId : null);
    }

    public CoachRunView advance(String runId) {
        CoachRun run = runStore.require(runId);
        if (run.getStatus().isTerminal()) return viewAssembler.assemble(run);

        if (run.awaitsInput()) {
            String qId = run.getPendingQuestionId();
            if (qId == null || qId.isBlank()) {
                run.setStatus(CoachStatus.RUNNING);
                runStore.save(run);
            } else {
                QuestionAttempt attempt = attemptRepository
                        .findFirstByQuestionIdOrderByIdDesc(qId).orElse(null);
                if (attempt == null) return viewAssembler.assemble(run);
                KnowledgePoint point = targetResolver.findPoint(run.getKnowledgePointId()).orElse(null);
                double mastery = point == null ? 0.0 : point.getMastery();
                String content = "你的答案：" + TextUtil.truncate(attempt.getAnswer(), 200)
                        + " · 判分：" + attempt.getResult()
                        + " · 当前掌握度：" + TextUtil.pct(mastery) + "%";
                run.setConsecutiveFailures("correct".equals(attempt.getResult())
                        ? 0 : run.getConsecutiveFailures() + 1);
                run.setPendingQuestionId(null);
                run.setStatus(CoachStatus.RUNNING);
                runStore.recordStep(run, CoachStepType.OBSERVATION, "作答结果", content,
                        TextUtil.toneOf(attempt.getResult()));

                if (mastery >= run.getMasteryTarget()
                        && (!run.isReview() || "correct".equals(attempt.getResult()))) {
                    String reason = run.isReview() ? "已完成本轮复习。" :
                            "已达到掌握目标（" + TextUtil.pct(mastery) + "%）。";
                    runStore.complete(run, reason);
                    return viewAssembler.assemble(run);
                }
                if (run.getConsecutiveFailures() >= MAX_CONSECUTIVE_FAILURES) {
                    runStore.stop(run, "连续 " + MAX_CONSECUTIVE_FAILURES + " 次未答对，建议先复习资料。");
                    return viewAssembler.assemble(run);
                }
            }
        }
        return viewAssembler.assemble(teach(run));
    }

    private CoachRun teach(CoachRun run) {
        KnowledgePoint point = targetResolver.findPoint(run.getKnowledgePointId()).orElse(null);
        if (point == null) {
            runStore.fail(run, "知识点已不存在。");
        } else if (!run.isReview() && point.getMastery() >= run.getMasteryTarget()) {
            runStore.complete(run, "已达到掌握目标（" + TextUtil.pct(point.getMastery()) + "%）。");
        } else if (run.getStepCount() >= run.getMaxSteps()) {
            runStore.complete(run, "已达到最大步数。");
        } else {
            // 模型和检索不占用写事务。返回时可能已停止，或另一个请求已生成题目。
            Result<CoachTutor.Lesson> result;
            try {
                result = tutor.teach(run, contextBuilder.build(run, point));
            } catch (RuntimeException e) {
                return transactions.execute(tx -> {
                    CoachRun current = runStore.require(run.getId());
                    if (stillRunning(current, run)) runStore.fail(current, "教练生成失败，请检查模型及工具调用配置。");
                    return current;
                });
            }
            return transactions.execute(tx -> {
                CoachRun current = runStore.require(run.getId());
                if (stillRunning(current, run)) saveLesson(current, result);
                return current;
            });
        }
        return run;
    }

    private static boolean stillRunning(CoachRun current, CoachRun before) {
        return current.getStatus() == CoachStatus.RUNNING && current.getStepCount() == before.getStepCount();
    }

    private void saveLesson(CoachRun run, Result<CoachTutor.Lesson> result) {
        CoachTutor.Lesson lesson = result.content();
        if (lesson == null || (lesson.question() == null && (run.isReview() || run.getStepCount() == 0))) {
            runStore.fail(run, "本轮需要一道有效的练习题。");
            return;
        }
        // 给题卡或结束步骤留一个位置，工具轨迹只记录真实发生的调用。
        for (var execution : result.toolExecutions()) {
            if (run.getStepCount() + 1 >= run.getMaxSteps()) break;
            switch (execution.request().name()) {
                case "searchMaterial" -> runStore.recordStep(run, CoachStepType.MATERIAL,
                        "检索资料", execution.result(), "neutral");
                case "reviewMistakes" -> runStore.recordStep(run, CoachStepType.MISTAKE,
                        "错题回顾", execution.result(), "warn");
            }
        }
        if (run.getStepCount() + 1 < run.getMaxSteps() && lesson.explanation() != null && !lesson.explanation().isBlank()) {
            runStore.recordStep(run, CoachStepType.EXPLAIN, "讲解", lesson.explanation(), "neutral");
        }
        if (run.getStepCount() + 1 < run.getMaxSteps() && lesson.hint() != null && !lesson.hint().isBlank()) {
            runStore.recordStep(run, CoachStepType.HINT, "提示", lesson.hint(), "warn");
        }
        if (lesson.question() != null) presentQuestion(run, lesson.question());
        else runStore.complete(run, lesson.summary());
    }

    private void presentQuestion(CoachRun run, QuestionDraft draft) {
        var question = learningService.createQuestion(run.getSessionId(), draft);
        run.setPendingQuestionId(question.getId());
        run.setStatus(CoachStatus.WAITING_ANSWER);
        runStore.recordStep(run, CoachStepType.QUESTION, "出题", question.getPrompt(), "neutral");
    }

    public CoachRunView stop(String runId) {
        CoachRun run = runStore.require(runId);
        if (!run.getStatus().isTerminal()) runStore.stop(run, "用户停止。");
        return viewAssembler.assemble(run);
    }

    private boolean canReplace(CoachRun run) {
        return run.getStatus() == CoachStatus.WAITING_ANSWER
                && run.getPendingQuestionId() != null
                && !attemptRepository.existsByQuestionId(run.getPendingQuestionId())
                && run.getStepCount() < run.getMaxSteps();
    }

    private CoachRun requireReplaceableQuestion(String runId, String questionId) {
        CoachRun run = runStore.require(runId);
        if (!Objects.equals(run.getPendingQuestionId(), questionId) || !canReplace(run)) {
            String reason = run.getStepCount() >= run.getMaxSteps()
                    ? "本轮已用完出题步数，你仍可以提问或提交当前题目。"
                    : "只能更换当前尚未作答的题目。";
            throw new ResponseStatusException(HttpStatus.CONFLICT, reason);
        }
        return run;
    }
}
