package com.aichat.controller;

import com.aichat.dto.ChatDTOs.*;
import com.aichat.service.ChatService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.*;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
public class ChatWebSocketController {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketController.class);

    private final ChatService chatService;

    public ChatWebSocketController(ChatService chatService) {
        this.chatService = chatService;
    }

    @MessageMapping("/sendMessage")
    @SendToUser("/queue/messages")
    public MessageResponse sendMessage(
            @Valid @Payload ChatMessage chatMessage,
            Principal principal) {

        chatMessage.setSender(principal.getName());
        log.debug("WS message: {} -> {}", principal.getName(), chatMessage.getReceiver());

        return chatService.sendMessage(chatMessage);
    }

    @MessageMapping("/user.connect")
    public void onUserConnect(Principal principal) {
        if (principal != null) {
            chatService.setUserOnline(principal.getName(), true);
            log.info("User connected via WebSocket: {}", principal.getName());
        }
    }

    @MessageMapping("/user.disconnect")
    public void onUserDisconnect(Principal principal) {
        if (principal != null) {
            chatService.setUserOnline(principal.getName(), false);
            log.info("User disconnected via WebSocket: {}", principal.getName());
        }
    }
}
