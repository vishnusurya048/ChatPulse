package com.aichat.controller;

import com.aichat.dto.ChatDTOs.*;
import com.aichat.service.ChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatRestController {

    private final ChatService chatService;

    public ChatRestController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/history")
    public ResponseEntity<List<MessageResponse>> getChatHistory(
            @RequestParam("with") String targetUsername,
            @AuthenticationPrincipal UserDetails userDetails) {
        List<MessageResponse> history =
                chatService.getChatHistory(userDetails.getUsername(), targetUsername);
        return ResponseEntity.ok(history);
    }

    @GetMapping("/history/paged")
    public ResponseEntity<List<MessageResponse>> getChatHistoryPaged(
            @RequestParam("with") String targetUsername,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @AuthenticationPrincipal UserDetails userDetails) {
        int safeSize = Math.min(size, 100);
        List<MessageResponse> history =
                chatService.getChatHistoryPaginated(
                        userDetails.getUsername(), targetUsername, page, safeSize);
        return ResponseEntity.ok(history);
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserStatusDTO>> getUsers(
            @AuthenticationPrincipal UserDetails userDetails) {
        List<UserStatusDTO> users = chatService.getAllUsers(userDetails.getUsername());
        return ResponseEntity.ok(users);
    }
}