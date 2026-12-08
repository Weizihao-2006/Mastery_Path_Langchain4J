package com.masterypath.coach;

import com.masterypath.coach.dto.CoachRunView;
import com.masterypath.coach.dto.CoachStartRequest;
import com.masterypath.learning.dto.SessionView;
import com.masterypath.learning.entity.CoachRun;
import com.masterypath.learning.entity.KnowledgePoint;
import com.masterypath.learning.entity.Question;
import com.masterypath.learning.entity.QuestionAttempt;
import com.masterypath.learning.repository.QuestionAttemptRepository;
import com.masterypath.learning.service.LearningService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 单知识点的 AI 学习教练：只负责编排，不负责具体持久化/拼装。
 *
 * <p>它不是一个一直跑的后台线程，而是一个可暂停、可恢复的状态机：
 *
 * <pre>
 * RUNNING --出题--> WAITING_ANSWER --提交答案 + advance--> RUNNING
 *    |                    |
 *    |                    +--用户停止--> STOPPED
 *    +--达到 0.8 / FINISH / 步数耗尽--> COMPLETED
 *    +--决策或出题失败--> FAILED
 * </pre>
 *
 * <p>协作者：
 * <ul>
 *   <li>{@link CoachRunStore}：run / step 的持久化与终态流转；</li>
 *   <li>{@link CoachTargetResolver}：路径 / 模块 / 知识点校验；</li>
 *   <li>{@link CoachContextBuilder}：拼装给模型的上下文；</li>
 *   <li>{@link CoachMaterialSearch}：检索关联资料库；</li>
 *   <li>{@link CoachMistakeReader}：整理最近错题；</li>
 *   <li>{@link CoachQuestionFactory}：把模型草稿落成题目；</li>
 *   <li>{@link CoachViewAssembler}：组装前端视图；</li>
 *   <li>{@link CoachPlanner}：让模型选择下一步动作。</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class CoachService {

    /** 达到这个掌握度就结束教练。 */
    private static final double TARGET_MASTERY = 0.8;

    /** 单次 run 最多允许的决策/观察步数，防止模型无限循环。 */
    private static final int MAX_STEPS = 12;

    /** 连续答错达到这个次数就停止，避免一直卡在同一个点。 */
    private static final int MAX_CONSECUTIVE_FAILURES = 3;

    private final CoachRunStore runStore;
    private final CoachTargetResolver targetResolver;
    private final CoachContextBuilder contextBuilder;
    private final CoachMaterialSearch materialSearch;
    private final CoachMistakeReader mistakeReader;
    private final CoachQuestionFactory questionFactory;
    private final CoachViewAssembler viewAssembler;
    private final CoachPlanner planner;
    private final LearningService learningService;
    private final QuestionAttemptRepository attemptRepository;

    /**
     * 启动或恢复一个知识点的教练 run。
     *
     * <p>如果这个知识点已经有 RUNNING / WAITING_ANSWER 的 run，直接返回它；
     * 否则创建教练专用 session 和 run，并立即开始决策循环。
     */
    public CoachRunView start(CoachStartRequest request) {
        String pathId = request.pathId().strip();
        String knowledgePointId = request.knowledgePointId().strip();

        // 1. 校验路径、知识点，以及知识点确实属于该路径
        CoachTargetResolver.Target target = targetResolver.resolve(pathId, knowledgePointId);

        // 2. 同一个知识点只保留一个活跃 run，重复点击是恢复而不是新建
        Optional<CoachRun> active = runStore.findActive(pathId, knowledgePointId);
        if (active.isPresent()) {
            return viewAssembler.assemble(active.get());
        }

        // 3. 教练使用独立的 coach session，和自由对话的 study session 隔离
        SessionView session = learningService.createSession(pathId, "coach", knowledgePointId);

        // 4. 创建 run，然后进入决策循环；循环可能停在 WAITING_ANSWER 或直接结束
        CoachRun run = runStore.create(pathId, knowledgePointId, session.id(),
                "掌握「" + target.point().getTitle() + "」",
                target.point().getMastery(), TARGET_MASTERY, MAX_STEPS);
        advanceLoop(run);
        return viewAssembler.assemble(run);
    }

    /** 查询一次 run 的当前状态、时间线和待答题。 */
    public CoachRunView view(String runId) {
        return viewAssembler.assemble(runStore.require(runId));
    }

    /**
     * 答题卡提交后调用：读取这道题的最新作答，记录一条 OBSERVATION，
     * 然后继续决策循环。
     *
     * <p>如果没有新作答，保持 WAITING_ANSWER 原样返回，前端可以安全地重复调用。
     */
    public CoachRunView advance(String runId) {
        CoachRun run = runStore.require(runId);

        // 终态直接返回，避免重复推进
        if (run.getStatus().isTerminal()) {
            return viewAssembler.assemble(run);
        }

        // 情况 A：run 正在等作答
        if (run.getStatus() == CoachStatus.WAITING_ANSWER) {
            String questionId = run.getPendingQuestionId();

            // 没有待答题（异常或旧数据），直接切回 RUNNING 继续决策
            if (questionId == null || questionId.isBlank()) {
                run.setStatus(CoachStatus.RUNNING);
                runStore.save(run);
            } else {
                // 取这道题最新一次作答；还没提交就保持等待
                QuestionAttempt attempt = attemptRepository
                        .findFirstByQuestionIdOrderByIdDesc(questionId).orElse(null);
                if (attempt == null) {
                    return viewAssembler.assemble(run);
                }

                // 把“你答了什么、判分如何、掌握度多少”记录成一条观察步骤
                KnowledgePoint point = targetResolver
                        .findPoint(run.getKnowledgePointId()).orElse(null);
                double mastery = point == null ? 0.0 : point.getMastery();
                String content = "你的答案：" + CoachText.truncate(attempt.getAnswer(), 200)
                        + " · 判分：" + attempt.getResult()
                        + " · 当前掌握度：" + CoachText.pct(mastery) + "%";
                runStore.recordStep(run, CoachStepType.OBSERVATION, "作答结果", content,
                        CoachText.toneOf(attempt.getResult()));

                // 答对清零，答错/部分正确累加
                run.setConsecutiveFailures("correct".equals(attempt.getResult())
                        ? 0 : run.getConsecutiveFailures() + 1);
                run.setPendingQuestionId(null);
                run.setStatus(CoachStatus.RUNNING);
                runStore.save(run);

                // 达到目标：立即结束，不再让模型多出题
                if (mastery >= run.getMasteryTarget()) {
                    runStore.complete(run,
                            "已达到掌握目标（" + CoachText.pct(mastery) + "%）。");
                    return viewAssembler.assemble(run);
                }

                // 连续失败过多：停止，建议先复习
                if (run.getConsecutiveFailures() >= MAX_CONSECUTIVE_FAILURES) {
                    runStore.stop(run, "连续 " + MAX_CONSECUTIVE_FAILURES
                            + " 次未答对，建议先复习资料。");
                    return viewAssembler.assemble(run);
                }
            }
        }

        // 情况 B：run 本来就在 RUNNING，或者刚处理完观察，继续决策
        advanceLoop(run);
        return viewAssembler.assemble(run);
    }

    /** 用户主动停止：写入一条“已停止”步骤，run 进入 STOPPED。 */
    public CoachRunView stop(String runId) {
        CoachRun run = runStore.require(runId);
        if (!run.getStatus().isTerminal()) {
            runStore.stop(run, "用户停止。");
        }
        return viewAssembler.assemble(run);
    }

    /**
     * 决策循环：只要 run 还是 RUNNING，就不断让模型选下一步并执行。
     *
     * <p>退出条件：出题（切到 WAITING_ANSWER）、达到目标、步数耗尽、
     * 模型选择 FINISH、决策/出题失败。每次循环最多执行一个动作。
     */
    private void advanceLoop(CoachRun run) {
        while (run.getStatus() == CoachStatus.RUNNING) {
            // 每轮都重新读知识点，保证用的是最新掌握度
            KnowledgePoint point = targetResolver
                    .findPoint(run.getKnowledgePointId()).orElse(null);
            if (point == null) {
                runStore.fail(run, "知识点已不存在。");
                return;
            }

            // 目标已达成，直接完成，不再调用模型
            if (point.getMastery() >= run.getMasteryTarget()) {
                runStore.complete(run,
                        "已达到掌握目标（" + CoachText.pct(point.getMastery()) + "%）。");
                return;
            }

            // 步数保护
            if (run.getStepCount() >= run.getMaxSteps()) {
                runStore.complete(run, "已达到最大步数，先休息一下再继续。");
                return;
            }

            // 让模型在 EXPLAIN / CREATE_QUESTION / SEARCH / REVIEW_MISTAKES / HINT / FINISH 中选一个
            CoachDecision decision;
            try {
                decision = planner.decide(contextBuilder.build(run, point));
            } catch (RuntimeException e) {
                runStore.fail(run, "教练决策失败：" + e.getMessage());
                return;
            }

            switch (decision.action()) {
                case "EXPLAIN" -> {
                    // 讲解：只记录一条步骤，然后继续循环
                    String text = CoachText.firstNonBlank(decision.explanation(),
                            decision.reason(), "先理解这个概念，再继续练习。");
                    runStore.recordStep(run, CoachStepType.EXPLAIN, "讲解", text, "neutral");
                }
                case "SEARCH" -> {
                    // 检索资料：结果写入 MATERIAL 步骤，下一轮模型可以看到
                    String content = materialSearch.search(run, decision.query());
                    runStore.recordStep(run, CoachStepType.MATERIAL, "检索资料", content, "neutral");
                }
                case "REVIEW_MISTAKES" -> {
                    // 错题回顾：把最近错题整理成一条步骤，供模型针对错因讲解
                    String content = mistakeReader.review(run);
                    runStore.recordStep(run, CoachStepType.MISTAKE, "错题回顾", content, "warn");
                }
                case "HINT" -> {
                    // 提示：只给方向，不直接给答案；记录后继续循环
                    String hint = CoachText.firstNonBlank(decision.hint(), decision.reason(),
                            "先回到定义中的成立条件，再判断哪个选项不符合。");
                    runStore.recordStep(run, CoachStepType.HINT, "提示", hint, "warn");
                }
                case "CREATE_QUESTION" -> {
                    // 出题：保存题目，run 暂停等待作答
                    try {
                        Question question = questionFactory.create(run, decision.question());
                        runStore.recordStep(run, CoachStepType.QUESTION, "出题",
                                question.getPrompt(), "neutral");
                        run.setPendingQuestionId(question.getId());
                        run.setStatus(CoachStatus.WAITING_ANSWER);
                        runStore.save(run);
                    } catch (RuntimeException e) {
                        runStore.fail(run, "出题失败：" + e.getMessage());
                    }
                    return;
                }
                case "FINISH" -> {
                    // 模型主动结束
                    runStore.complete(run, CoachText.firstNonBlank(decision.summary(),
                            decision.reason(), "本次教练结束。"));
                    return;
                }
                default -> {
                    // 未知动作视为错误
                    runStore.fail(run, "未知的教练动作：" + decision.action());
                    return;
                }
            }
        }
    }
}
