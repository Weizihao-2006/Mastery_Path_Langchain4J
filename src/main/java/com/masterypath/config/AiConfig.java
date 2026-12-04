package com.masterypath.config;

import com.masterypath.learning.entity.ChatMessage;
import com.masterypath.learning.repository.ChatMessageRepository;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    /**
     * 每个 sessionId 一个记忆窗口；启动时从 chat_message 回放，重启后也能接上。
     *
     * <p>当前用户消息在流式完成后才落库，因此这里不会把它读进来造成重复。
     */
    @Bean
    ChatMemoryProvider chatMemoryProvider(ChatMessageRepository messages) {
        return memoryId -> {
            MessageWindowChatMemory memory = MessageWindowChatMemory.withMaxMessages(20);
            String sessionId = String.valueOf(memoryId);
            for (ChatMessage message : messages.findBySessionIdOrderByIdAsc(sessionId)) {
                if ("user".equals(message.getRole())) {
                    memory.add(UserMessage.from(message.getContent()));
                } else if ("assistant".equals(message.getRole())) {
                    memory.add(AiMessage.from(message.getContent()));
                }
            }
            return memory;
        };
    }
}
