package com.masterypath.learning.outline;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** 模型返回的知识地图结构。 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OutlinePlan(List<ModuleDraft> modules) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ModuleDraft(String title, List<KnowledgePointDraft> knowledgePoints) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record KnowledgePointDraft(String title, String type) {
    }
}
