package com.masterypath.learning.outline;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * 解析并校验模型输出的知识地图 JSON。
 *
 * <p>模型偶尔会包一层 Markdown 代码块，这里先剥掉再解析；
 * 结构不合法直接拒绝，不把半成品写进数据库。
 */
@Component
@RequiredArgsConstructor
public class OutlinePlanParser {

    private static final Set<String> TYPES =
            Set.of("memory", "procedure", "concept", "design");

    private final ObjectMapper objectMapper;

    public OutlinePlan parse(String raw) {
        String json = stripFences(raw);
        OutlinePlan plan;
        try {
            plan = objectMapper.readValue(json, OutlinePlan.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("模型返回的知识地图不是合法 JSON", e);
        }
        validate(plan);
        return plan;
    }

    private static void validate(OutlinePlan plan) {
        List<OutlinePlan.ModuleDraft> modules = plan == null ? null : plan.modules();
        if (modules == null || modules.isEmpty()) {
            throw new IllegalArgumentException("知识地图至少需要一个模块");
        }
        if (modules.size() > 8) {
            throw new IllegalArgumentException("知识地图最多 8 个模块");
        }
        for (OutlinePlan.ModuleDraft module : modules) {
            if (module.title() == null || module.title().isBlank()) {
                throw new IllegalArgumentException("模块标题不能为空");
            }
            List<OutlinePlan.KnowledgePointDraft> points = module.knowledgePoints();
            if (points == null || points.isEmpty()) {
                throw new IllegalArgumentException("模块必须包含知识点: " + module.title());
            }
            if (points.size() > 10) {
                throw new IllegalArgumentException("单个模块最多 10 个知识点: " + module.title());
            }
            for (OutlinePlan.KnowledgePointDraft point : points) {
                if (point.title() == null || point.title().isBlank()) {
                    throw new IllegalArgumentException("知识点标题不能为空");
                }
                String type = point.type() == null ? "" : point.type().strip().toLowerCase();
                if (!TYPES.contains(type)) {
                    throw new IllegalArgumentException("知识点类型非法: " + point.type());
                }
            }
        }
    }

    private static String stripFences(String raw) {
        String text = raw == null ? "" : raw.strip();
        if (!text.startsWith("```")) {
            return text;
        }
        int firstNewline = text.indexOf('\n');
        if (firstNewline >= 0) {
            text = text.substring(firstNewline + 1);
        }
        if (text.endsWith("```")) {
            text = text.substring(0, text.length() - 3);
        }
        return text.strip();
    }
}
