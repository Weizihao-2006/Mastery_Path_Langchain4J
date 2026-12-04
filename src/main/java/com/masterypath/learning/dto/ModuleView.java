package com.masterypath.learning.dto;

import java.util.List;

public record ModuleView(
        String id,
        String title,
        int sortOrder,
        List<KnowledgePointView> knowledgePoints) {
}
