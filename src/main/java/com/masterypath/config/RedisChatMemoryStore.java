package com.masterypath.config;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * 用 Redis 保存每个 sessionId 的对话窗口。
 *
 * <p>key 形如 {@code masterypath:chat:memory:<sessionId>}，value 是 LangChain4j 的消息 JSON。
 * 默认 TTL 30 天；窗口淘汰由 {@code MessageWindowChatMemory} 负责，本类只做整窗覆盖。
 */
@Component
public class RedisChatMemoryStore implements ChatMemoryStore {

    private static final String KEY_PREFIX = "masterypath:chat:memory:";

    private final StringRedisTemplate redis;
    private final Duration ttl;

    public RedisChatMemoryStore(StringRedisTemplate redis,
                                @Value("${masterypath.memory.redis-ttl-days:30}") int ttlDays) {
        this.redis = redis;
        this.ttl = Duration.ofDays(Math.max(1, ttlDays));
    }

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        String json = redis.opsForValue().get(key(memoryId));
        return json == null || json.isBlank()
                ? List.of()
                : ChatMessageDeserializer.messagesFromJson(json);
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            redis.delete(key(memoryId));
            return;
        }
        redis.opsForValue().set(key(memoryId),
                ChatMessageSerializer.messagesToJson(messages), ttl);
    }

    @Override
    public void deleteMessages(Object memoryId) {
        redis.delete(key(memoryId));
    }

    private static String key(Object memoryId) {
        return KEY_PREFIX + memoryId;
    }
}
