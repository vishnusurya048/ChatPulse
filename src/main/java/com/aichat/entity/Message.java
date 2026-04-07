package com.aichat.entity;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "messages")
public class Message {

    @Id
    private String id;

    @Indexed
    private String sender;

    @Indexed
    private String receiver;

    private String content;

    private String messageType = "TEXT";

    // GridFS file reference ID
    private String fileId;

    private String fileName;

    private Long fileSize;

    private Boolean isAiResponse = false;

    @CreatedDate
    @Indexed
    private LocalDateTime timestamp;

    // ── Constructors ──────────────────────────────────────────────────────────

    public Message() {}

    public Message(String id, String sender, String receiver, String content,
                   String messageType, String fileId, String fileName,
                   Long fileSize, Boolean isAiResponse, LocalDateTime timestamp) {
        this.id = id;
        this.sender = sender;
        this.receiver = receiver;
        this.content = content;
        this.messageType = messageType;
        this.fileId = fileId;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.isAiResponse = isAiResponse;
        this.timestamp = timestamp;
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSender() { return sender; }
    public void setSender(String sender) { this.sender = sender; }

    public String getReceiver() { return receiver; }
    public void setReceiver(String receiver) { this.receiver = receiver; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getMessageType() { return messageType; }
    public void setMessageType(String messageType) { this.messageType = messageType; }

    public String getFileId() { return fileId; }
    public void setFileId(String fileId) { this.fileId = fileId; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }

    public Boolean getIsAiResponse() { return isAiResponse; }
    public void setIsAiResponse(Boolean isAiResponse) { this.isAiResponse = isAiResponse; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    // ── Builder ───────────────────────────────────────────────────────────────

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String id;
        private String sender;
        private String receiver;
        private String content;
        private String messageType = "TEXT";
        private String fileId;
        private String fileName;
        private Long fileSize;
        private Boolean isAiResponse = false;
        private LocalDateTime timestamp;

        public Builder id(String id) { this.id = id; return this; }
        public Builder sender(String sender) { this.sender = sender; return this; }
        public Builder receiver(String receiver) { this.receiver = receiver; return this; }
        public Builder content(String content) { this.content = content; return this; }
        public Builder messageType(String messageType) { this.messageType = messageType; return this; }
        public Builder fileId(String fileId) { this.fileId = fileId; return this; }
        public Builder fileName(String fileName) { this.fileName = fileName; return this; }
        public Builder fileSize(Long fileSize) { this.fileSize = fileSize; return this; }
        public Builder isAiResponse(Boolean isAiResponse) { this.isAiResponse = isAiResponse; return this; }
        public Builder timestamp(LocalDateTime timestamp) { this.timestamp = timestamp; return this; }

        public Message build() {
            return new Message(id, sender, receiver, content, messageType,
                               fileId, fileName, fileSize, isAiResponse, timestamp);
        }
    }
}
