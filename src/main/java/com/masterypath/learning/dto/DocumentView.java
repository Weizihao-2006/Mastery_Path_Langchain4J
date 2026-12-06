package com.masterypath.learning.dto;

public record DocumentView(
        String id,
        String title,
        String filename,
        String fileType,
        String createdAt) {
}
