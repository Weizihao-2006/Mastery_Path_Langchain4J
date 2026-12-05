package com.masterypath.learning.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreateSessionRequest(
        String mode,
        @JsonProperty("knowledge_point_id") String knowledgePointId) {
}
