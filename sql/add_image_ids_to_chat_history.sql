-- Migration: Add imageIds column to chat_history table
-- Date: 2025-11-02
-- Purpose: Support storing image IDs with chat messages for image-to-code generation

-- Add imageIds column to chat_history table
ALTER TABLE chat_history
ADD COLUMN imageIds VARCHAR(500) COMMENT '图片ID列表(逗号分隔)' AFTER userId;

-- Add index for better query performance when filtering by image presence
CREATE INDEX idx_chat_history_image_ids ON chat_history(imageIds);

-- Update comment for table
ALTER TABLE chat_history COMMENT = '对话历史表,支持文本和图片消息';
