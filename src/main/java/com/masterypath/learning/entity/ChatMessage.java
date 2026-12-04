package com.masterypath.learning.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "chat_message")
@Getter
@Setter
@NoArgsConstructor
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String sessionId;

    @Column(nullable = false)
    private String role;

    @Column(nullable = false)
    private String content;

    @Column(nullable = false)
    private String createdAt;

    public static ChatMessage of(String sessionId, String role, String content) {
        ChatMessage message = new ChatMessage();
        message.sessionId = sessionId;
        message.role = role;
        message.content = content;
        message.createdAt = Instant.now().toString();
        return message;
    }
}
