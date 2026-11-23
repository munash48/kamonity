package com.kamonity.controller;

import com.kamonity.repository.UserRepository;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.time.Instant;
import java.util.UUID;

@Controller
public class ChatController {
    private final SimpMessagingTemplate messaging;
    private final UserRepository users;

    public ChatController(SimpMessagingTemplate messaging, UserRepository users) {
        this.messaging = messaging;
        this.users = users;
    }

    @MessageMapping("/chat.send")
    public void send(@Payload ChatRequest request) {
        if (request == null || request.userId() == null || request.text() == null) return;
        String text = Jsoup.clean(request.text(), Safelist.none()).trim();
        if (text.isBlank() || text.length() > 1000) return;
        users.findById(request.userId()).ifPresent(user -> messaging.convertAndSend(
                "/topic/chat", new ChatMessage(UUID.randomUUID().toString(), user.getId(), user.getName(), text, Instant.now())
        ));
    }

    public record ChatRequest(Long userId, String userName, String text) {}
    public record ChatMessage(String id, Long userId, String userName, String text, Instant sentAt) {}
}
