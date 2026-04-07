package com.aichat.service;

import com.aichat.dto.ChatDTOs.*;
import com.aichat.entity.Message;
import com.aichat.exception.ResourceNotFoundException;
import com.aichat.repository.MessageRepository;
import com.aichat.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private static final String AI_BOT_USERNAME = "AI_BOT";
    private static final Set<String> FILE_TYPES = Set.of("IMAGE", "PDF", "WORD", "EXCEL", "POWERPOINT", "TXT");

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final GeminiService geminiService;
    private final SimpMessagingTemplate messagingTemplate;
    private final FileStorageService fileStorageService;

    public ChatService(MessageRepository messageRepository,
                       UserRepository userRepository,
                       GeminiService geminiService,
                       SimpMessagingTemplate messagingTemplate,
                       FileStorageService fileStorageService) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.geminiService = geminiService;
        this.messagingTemplate = messagingTemplate;
        this.fileStorageService = fileStorageService;
    }

    public MessageResponse sendMessage(ChatMessage chatMessage) {

        userRepository.findByUsername(chatMessage.getSender())
                .orElseThrow(() -> new ResourceNotFoundException("Sender not found"));
        userRepository.findByUsername(chatMessage.getReceiver())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + chatMessage.getReceiver()));

        String msgType = chatMessage.getMessageType() != null ? chatMessage.getMessageType() : "TEXT";

        Message msg = new Message();
        msg.setSender(chatMessage.getSender());
        msg.setReceiver(chatMessage.getReceiver());
        msg.setMessageType(msgType);
        msg.setIsAiResponse(false);
        msg.setTimestamp(LocalDateTime.now());

        if (FILE_TYPES.contains(msgType) && chatMessage.getFileData() != null) {
            try {
                String raw = chatMessage.getFileData();
                String base64 = raw.contains(",") ? raw.split(",")[1] : raw;
                byte[] fileBytes = Base64.getDecoder().decode(base64);
                String fileId = fileStorageService.storeBytes(
                        fileBytes, chatMessage.getFileName(), getMimeTypeRaw(msgType));
                msg.setFileId(fileId);
                msg.setFileName(chatMessage.getFileName());
                msg.setFileSize(chatMessage.getFileSize());
                msg.setContent("[" + msgType + ": " + chatMessage.getFileName() + "]");
            } catch (Exception e) {
                log.error("Failed to store file in GridFS: {}", e.getMessage(), e);
                throw new RuntimeException("File storage failed", e);
            }
        } else {
            msg.setContent(chatMessage.getContent());
        }

        Message saved = messageRepository.save(msg);
        MessageResponse userMsg = toResponse(saved);

        messagingTemplate.convertAndSendToUser(
                chatMessage.getReceiver(), "/queue/messages", userMsg);

        if (AI_BOT_USERNAME.equals(chatMessage.getReceiver())) {
            if (FILE_TYPES.contains(msgType) && !"TEXT".equals(msgType)) {
                handleAiFileResponse(chatMessage.getSender(), msgType, chatMessage.getFileName());
            } else {
                handleAiResponse(chatMessage);
            }
        }

        return userMsg;
    }

    public List<MessageResponse> getChatHistory(String user1, String user2) {
        return messageRepository.findConversation(user1, user2)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<MessageResponse> getChatHistoryPaginated(String user1, String user2, int page, int size) {
        List<Message> messages = messageRepository.findConversationPaginated(
                user1, user2, PageRequest.of(page, size, Sort.by("timestamp").descending()));
        Collections.reverse(messages);
        return messages.stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<UserStatusDTO> getAllUsers(String currentUsername) {
        return userRepository.findAllRegularUsersOrderedByStatus()
                .stream()
                .filter(u -> !u.getUsername().equals(currentUsername))
                .map(u -> {
                    UserStatusDTO dto = new UserStatusDTO();
                    dto.setUsername(u.getUsername());
                    dto.setOnline(u.getOnline());
                    dto.setEmail(u.getEmail());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    public void setUserOnline(String username, boolean online) {
        userRepository.findByUsername(username).ifPresent(user -> {
            user.setOnline(online);
            userRepository.save(user);
        });
        broadcastStatusChange(username, online);
    }

    private void handleAiResponse(ChatMessage chatMessage) {
        try {
            log.info("Generating AI response for {}", chatMessage.getSender());
            String aiText = geminiService.generateResponse(chatMessage.getContent());

            Message aiMsg = new Message();
            aiMsg.setSender(AI_BOT_USERNAME);
            aiMsg.setReceiver(chatMessage.getSender());
            aiMsg.setContent(aiText);
            aiMsg.setMessageType("TEXT");
            aiMsg.setIsAiResponse(true);
            aiMsg.setTimestamp(LocalDateTime.now());

            aiMsg = messageRepository.save(aiMsg);
            messagingTemplate.convertAndSendToUser(
                    chatMessage.getSender(), "/queue/messages", toResponse(aiMsg));
        } catch (Exception e) {
            log.error("AI response error {}", e.getMessage(), e);
        }
    }

    private void handleAiFileResponse(String sender, String fileType, String fileName) {
        try {
            String prompt = "The user sent you a " + fileType + " file named '" + fileName + "'. Respond naturally.";
            String aiText = geminiService.generateResponse(prompt);

            Message aiMsg = new Message();
            aiMsg.setSender(AI_BOT_USERNAME);
            aiMsg.setReceiver(sender);
            aiMsg.setContent(aiText);
            aiMsg.setMessageType("TEXT");
            aiMsg.setIsAiResponse(true);
            aiMsg.setTimestamp(LocalDateTime.now());

            aiMsg = messageRepository.save(aiMsg);
            messagingTemplate.convertAndSendToUser(sender, "/queue/messages", toResponse(aiMsg));
        } catch (Exception e) {
            log.error("AI file response error {}", e.getMessage(), e);
        }
    }

    private void broadcastStatusChange(String username, boolean online) {
        UserStatusDTO dto = new UserStatusDTO();
        dto.setUsername(username);
        dto.setOnline(online);
        messagingTemplate.convertAndSend("/topic/status", dto);
    }

    private MessageResponse toResponse(Message m) {
        MessageResponse r = new MessageResponse();
        r.setId(m.getId());
        r.setSender(m.getSender());
        r.setReceiver(m.getReceiver());
        r.setContent(m.getContent());
        r.setMessageType(m.getMessageType() != null ? m.getMessageType() : "TEXT");
        r.setFileName(m.getFileName());
        r.setFileSize(m.getFileSize());
        r.setIsAiResponse(m.getIsAiResponse());
        r.setTimestamp(m.getTimestamp());

        // If file exists in GridFS, set download URL instead of raw bytes
        if (m.getFileId() != null) {
            r.setFileId(m.getFileId());
            r.setFileUrl("/api/chat/files/" + m.getFileId());
        }

        return r;
    }

    private String getMimeTypeRaw(String messageType) {
        if (messageType == null) return "application/octet-stream";
        switch (messageType) {
            case "IMAGE":      return "image/jpeg";
            case "PDF":        return "application/pdf";
            case "WORD":       return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "EXCEL":      return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "POWERPOINT": return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "TXT":        return "text/plain";
            default:           return "application/octet-stream";
        }
    }
}
