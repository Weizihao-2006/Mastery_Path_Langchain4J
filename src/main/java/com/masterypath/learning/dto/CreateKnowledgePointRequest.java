package com.masterypath.learning.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateKnowledgePointRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank String type) {
}
