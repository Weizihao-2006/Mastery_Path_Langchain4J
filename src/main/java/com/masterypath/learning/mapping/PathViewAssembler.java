package com.masterypath.learning.mapping;

import com.masterypath.learning.dto.PathSummary;
import com.masterypath.learning.dto.PathView;
import com.masterypath.learning.entity.KnowledgePoint;
import com.masterypath.learning.entity.LearningModule;
import com.masterypath.learning.entity.LearningPath;
import com.masterypath.learning.repository.KnowledgePointRepository;
import com.masterypath.learning.repository.LearningModuleRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 组装路径视图：查模块与知识点，再交给 {@link LearningViewMapper}。
 *
 * <p>把「查子表 + 分组」从 Service 移出来，Service 只保留用例编排。
 */
@Component
@RequiredArgsConstructor
public class PathViewAssembler {

    private final LearningModuleRepository modules;
    private final KnowledgePointRepository points;
    private final LearningViewMapper viewMapper;

    public PathView assemble(LearningPath path) {
        List<LearningModule> ownModules =
                modules.findByPathIdOrderBySortOrderAsc(path.getId());
        List<KnowledgePoint> ownPoints = ownModules.isEmpty() ? List.of()
                : points.findByModuleIdInOrderByCreatedAtAsc(
                        ownModules.stream().map(LearningModule::getId).toList());
        return viewMapper.toPathView(path, ownModules, ownPoints);
    }

    public PathSummary summary(LearningPath path) {
        List<LearningModule> ownModules =
                modules.findByPathIdOrderBySortOrderAsc(path.getId());
        int pointCount = ownModules.isEmpty() ? 0
                : points.findByModuleIdInOrderByCreatedAtAsc(
                        ownModules.stream().map(LearningModule::getId).toList()).size();
        return viewMapper.toPathSummary(path, ownModules.size(), pointCount);
    }
}
