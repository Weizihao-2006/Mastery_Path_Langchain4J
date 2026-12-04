package com.masterypath.learning.dto;

import java.util.List;

/** 给前端的题卡：不含标准答案与解析。 */
public record QuestionCard(
        String id,
        String type,
        String prompt,
        List<OptionView> options,
        String createdAt) {
}
