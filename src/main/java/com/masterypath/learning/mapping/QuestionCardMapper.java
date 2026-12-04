package com.masterypath.learning.mapping;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.masterypath.learning.dto.OptionView;
import com.masterypath.learning.dto.QuestionCard;
import com.masterypath.learning.entity.Question;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 题目实体 → 前端题卡。
 *
 * <p>负责把 {@code options_json} 解析成结构化选项；解析失败时返回空列表，
 * 不把损坏的 JSON 暴露给前端。
 */
@Component
@RequiredArgsConstructor
public class QuestionCardMapper {

    private final ObjectMapper objectMapper;

    public QuestionCard toCard(Question question) {
        return new QuestionCard(question.getId(), question.getType(), question.getPrompt(),
                options(question.getOptionsJson()), question.getCreatedAt());
    }

    public List<OptionView> options(String optionsJson) {
        if (optionsJson == null || optionsJson.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(optionsJson, new TypeReference<List<OptionView>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }
}
