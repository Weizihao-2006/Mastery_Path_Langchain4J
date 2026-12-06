package com.masterypath.learning.dto;

import java.util.List;

public record PathView(
        String id,
        String topic,
        String goal,
        String createdAt,
        String updatedAt,
        List<PathLibraryView> libraries,
        List<ModuleView> modules) {
}
