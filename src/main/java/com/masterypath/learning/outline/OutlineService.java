package com.masterypath.learning.outline;

import com.masterypath.learning.dto.PathView;
import com.masterypath.learning.entity.LearningPath;
import com.masterypath.learning.mapping.PathViewAssembler;
import com.masterypath.learning.repository.LearningModuleRepository;
import com.masterypath.learning.repository.LearningPathRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class OutlineService {

    private final OutlineAssistant assistant;
    private final OutlinePlanParser parser;
    private final OutlineWriter writer;
    private final LearningPathRepository paths;
    private final LearningModuleRepository modules;
    private final PathViewAssembler pathViewAssembler;

    public PathView generate(String pathId) {
        LearningPath path = paths.findById(pathId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "path not found: " + pathId));
        if (modules.countByPathId(pathId) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "path already has a knowledge map");
        }

        String request = """
                学习主题：%s
                学习目标：%s
                请生成知识地图。
                """.formatted(path.getTopic(),
                path.getGoal() == null || path.getGoal().isBlank() ? "未指定" : path.getGoal());

        String raw;
        try {
            raw = assistant.generate(request);
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "知识地图生成失败: " + e.getMessage(), e);
        }

        OutlinePlan plan;
        try {
            plan = parser.parse(raw);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, e.getMessage(), e);
        }
        writer.persist(path, plan);
        return pathViewAssembler.assemble(path);
    }
}
