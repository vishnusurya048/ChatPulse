-- ==============================
-- AI Chat Application - Database Schema
-- ==============================

CREATE DATABASE IF NOT EXISTS aichatdb
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE aichatdb;

-- ==============================
-- TABLE: users
-- ==============================
CREATE TABLE IF NOT EXISTS users (
    id          BIGINT          NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)     NOT NULL,
    email       VARCHAR(100)    NOT NULL,
    password    VARCHAR(255)    NOT NULL,
    role        VARCHAR(20)     NOT NULL DEFAULT 'ROLE_USER',
    online      BOOLEAN         NOT NULL DEFAULT FALSE,
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ==============================
-- TABLE: messages
-- ==============================
CREATE TABLE IF NOT EXISTS messages (
    id          BIGINT          NOT NULL AUTO_INCREMENT,
    sender      VARCHAR(50)     NOT NULL,
    receiver    VARCHAR(50)     NOT NULL,
    content     TEXT            NOT NULL,
    is_ai_response BOOLEAN      NOT NULL DEFAULT FALSE,
    timestamp   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_messages PRIMARY KEY (id),
    INDEX idx_messages_sender   (sender),
    INDEX idx_messages_receiver (receiver),
    INDEX idx_messages_conversation (sender, receiver, timestamp),
    INDEX idx_messages_timestamp (timestamp)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ==============================
-- Seed: Insert AI_BOT user
-- ==============================
INSERT IGNORE INTO users (username, email, password, role, online)
VALUES (
    'AI_BOT',
    'ai_bot@aichat.internal',
    '$2a$12$dummyHashForAIBotNoLoginAllowed1234567890123456789012',
    'ROLE_BOT',
    TRUE
);
