package com.aichat.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class ChatDTOs {

    // ── ChatMessage ───────────────────────────────────────────────────────────

    public static class ChatMessage {
        @Size(max = 50)
        private String receiver;
        @Size(max = 2000)
        private String content;
        private String sender;
        private String messageType;
        private String fileData;
        private String fileName;
        private Long fileSize;

        public ChatMessage() {}

        public String getReceiver() { return receiver; }
        public void setReceiver(String receiver) { this.receiver = receiver; }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }

        public String getSender() { return sender; }
        public void setSender(String sender) { this.sender = sender; }

        public String getMessageType() { return messageType; }
        public void setMessageType(String messageType) { this.messageType = messageType; }

        public String getFileData() { return fileData; }
        public void setFileData(String fileData) { this.fileData = fileData; }

        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName; }

        public Long getFileSize() { return fileSize; }
        public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    }

    // ── MessageResponse ───────────────────────────────────────────────────────

    public static class MessageResponse {
        private String id;
        private String sender;
        private String receiver;
        private String content;
        private Boolean isAiResponse;
        private String messageType;
        private String fileId;
        private String fileUrl;
        private String fileName;
        private Long fileSize;

        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        private LocalDateTime timestamp;

        public MessageResponse() {}

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getSender() { return sender; }
        public void setSender(String sender) { this.sender = sender; }

        public String getReceiver() { return receiver; }
        public void setReceiver(String receiver) { this.receiver = receiver; }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }

        public Boolean getIsAiResponse() { return isAiResponse; }
        public void setIsAiResponse(Boolean isAiResponse) { this.isAiResponse = isAiResponse; }

        public String getMessageType() { return messageType; }
        public void setMessageType(String messageType) { this.messageType = messageType; }

        public String getFileId() { return fileId; }
        public void setFileId(String fileId) { this.fileId = fileId; }

        public String getFileUrl() { return fileUrl; }
        public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }

        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName; }

        public Long getFileSize() { return fileSize; }
        public void setFileSize(Long fileSize) { this.fileSize = fileSize; }

        public LocalDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private String id, sender, receiver, content, messageType, fileId, fileUrl, fileName;
            private Boolean isAiResponse;
            private Long fileSize;
            private LocalDateTime timestamp;

            public Builder id(String id) { this.id = id; return this; }
            public Builder sender(String sender) { this.sender = sender; return this; }
            public Builder receiver(String receiver) { this.receiver = receiver; return this; }
            public Builder content(String content) { this.content = content; return this; }
            public Builder isAiResponse(Boolean v) { this.isAiResponse = v; return this; }
            public Builder messageType(String v) { this.messageType = v; return this; }
            public Builder fileId(String fileId) { this.fileId = fileId; return this; }
            public Builder fileUrl(String fileUrl) { this.fileUrl = fileUrl; return this; }
            public Builder fileName(String fileName) { this.fileName = fileName; return this; }
            public Builder fileSize(Long fileSize) { this.fileSize = fileSize; return this; }
            public Builder timestamp(LocalDateTime timestamp) { this.timestamp = timestamp; return this; }

            public MessageResponse build() {
                MessageResponse r = new MessageResponse();
                r.id = id; r.sender = sender; r.receiver = receiver;
                r.content = content; r.isAiResponse = isAiResponse;
                r.messageType = messageType; r.fileId = fileId;
                r.fileUrl = fileUrl; r.fileName = fileName;
                r.fileSize = fileSize; r.timestamp = timestamp;
                return r;
            }
        }
    }

    // ── UserStatusDTO ─────────────────────────────────────────────────────────

    public static class UserStatusDTO {
        private String username;
        private Boolean online;
        private String email;

        public UserStatusDTO() {}

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public Boolean getOnline() { return online; }
        public void setOnline(Boolean online) { this.online = online; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private String username, email;
            private Boolean online;

            public Builder username(String username) { this.username = username; return this; }
            public Builder online(Boolean online) { this.online = online; return this; }
            public Builder email(String email) { this.email = email; return this; }

            public UserStatusDTO build() {
                UserStatusDTO d = new UserStatusDTO();
                d.username = username; d.online = online; d.email = email;
                return d;
            }
        }
    }
}
