package com.masterypath.learning.outline;

import com.masterypath.learning.dto.PathView;
import com.masterypath.learning.entity.KnowledgePoint;
import com.masterypath.learning.entity.LearningModule;
import com.masterypath.learning.entity.LearningPath;
import com.masterypath.learning.mapping.PathViewAssembler;
import com.masterypath.learning.repository.KnowledgePointRepository;
import com.masterypath.learning.repository.LearningModuleRepository;
import com.masterypath.learning.repository.LearningPathRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/** 把校验过的知识地图写进数据库。事务只包住写库，不包住模型调用。 */
@Component
@RequiredArgsConstructor
public class OutlineWriter {

    private final LearningPathRepository paths;
    private final LearningModuleRepository modules;
    private final KnowledgePointRepository points;

    @Transactional
    public void persist(LearningPath path, OutlinePlan plan) {
        int order = 0;
        for (OutlinePlan.ModuleDraft draft : plan.modules()) {
            LearningModule module = modules.save(
                    LearningModule.create(path.getId(), draft.title().strip(), order++));
            for (OutlinePlan.KnowledgePointDraft point : draft.knowledgePoints()) {
                points.save(KnowledgePoint.create(module.getId(), point.title().strip(),
                        point.type().strip().toLowerCase(Locale.ROOT)));
            }
        }
        path.touch();
        paths.save(path);
    }
}
