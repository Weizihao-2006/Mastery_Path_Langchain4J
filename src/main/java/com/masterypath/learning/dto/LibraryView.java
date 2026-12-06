package com.masterypath.learning.dto;

public record LibraryView(
        String id,
        String name,
        long documentCount,
        String createdAt) {
}
