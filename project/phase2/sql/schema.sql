-- ============================================================
-- DevLog — MySQL DDL Schema
-- Phase 2: Database setup for DevLog coding practice tracker.
-- Run this against MySQL 8.x to create the devlog database.
-- ============================================================

CREATE DATABASE IF NOT EXISTS devlog
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE devlog;

-- ---- Users ----
CREATE TABLE IF NOT EXISTS users (
  user_id      INT AUTO_INCREMENT PRIMARY KEY,
  email        VARCHAR(255) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  display_name VARCHAR(100) NOT NULL,
  created_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_users_email (email)
) ENGINE=InnoDB;

-- ---- Platform Links ----
-- Stores which platforms a user has connected, their handle,
-- and a snapshot of the last-synced stats.
CREATE TABLE IF NOT EXISTS platform_links (
  link_id                  INT AUTO_INCREMENT PRIMARY KEY,
  user_id                  INT NOT NULL,
  platform                 VARCHAR(50) NOT NULL,
  handle                   VARCHAR(100) NOT NULL,
  last_synced_solved_count INT DEFAULT 0,
  last_synced_easy         INT DEFAULT 0,
  last_synced_medium       INT DEFAULT 0,
  last_synced_hard         INT DEFAULT 0,
  last_synced_at           TIMESTAMP NULL DEFAULT NULL,
  sync_status              VARCHAR(20) DEFAULT 'idle',
  -- 'idle' | 'connecting' | 'connected' | 'partial' | 'failed'
  UNIQUE KEY uk_user_platform (user_id, platform),
  CONSTRAINT fk_platlinks_user FOREIGN KEY (user_id)
    REFERENCES users(user_id) ON DELETE CASCADE,
  INDEX idx_platlinks_user (user_id)
) ENGINE=InnoDB;

-- ---- Sessions ----
-- Manually logged or platform-synced practice sessions.
CREATE TABLE IF NOT EXISTS sessions (
  session_id      INT AUTO_INCREMENT PRIMARY KEY,
  user_id         INT NOT NULL,
  source          VARCHAR(50) NOT NULL,
  -- 'personal' | 'leetcode' | 'hackerrank' | 'coursework' | 'other'
  topic_tags      VARCHAR(500) DEFAULT NULL,
  -- comma-separated tag list (e.g. "arrays,dp,graphs")
  session_date    DATE NOT NULL,
  minutes_spent   INT NOT NULL DEFAULT 0,
  problems_solved INT NOT NULL DEFAULT 0,
  easy_count      INT NOT NULL DEFAULT 0,
  medium_count    INT NOT NULL DEFAULT 0,
  hard_count      INT NOT NULL DEFAULT 0,
  notes           VARCHAR(500) DEFAULT NULL,
  created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_sessions_user FOREIGN KEY (user_id)
    REFERENCES users(user_id) ON DELETE CASCADE,
  -- Primary query pattern is by user + date range
  INDEX idx_sessions_user_date (user_id, session_date),
  INDEX idx_sessions_source (user_id, source),
  INDEX idx_sessions_topic (user_id)
) ENGINE=InnoDB;

-- ---- Seed data (optional — for testing) ----
-- Uncomment to insert a test user:
-- INSERT INTO users (email, password_hash, display_name)
-- VALUES ('test@devlog.app', '$2a$10$placeholder', 'Test User');
