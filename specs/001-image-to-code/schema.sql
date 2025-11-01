-- Image to Code Generation Database Schema
-- Database: yuai_code
-- Created: 2025-11-01

USE yuai_code;

-- Table 1: image_upload
-- Stores metadata for uploaded images
CREATE TABLE IF NOT EXISTS image_upload (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT 'Reference to user table',
    filename VARCHAR(255) NOT NULL COMMENT 'Original filename',
    file_size BIGINT NOT NULL COMMENT 'File size in bytes',
    file_type VARCHAR(50) NOT NULL COMMENT 'MIME type: image/png, image/jpeg, image/webp',
    storage_path VARCHAR(500) NOT NULL COMMENT 'OSS path or local filesystem path',
    storage_url VARCHAR(1000) NULL COMMENT 'Presigned URL for frontend access (temp)',
    upload_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, UPLOADING, COMPLETED, FAILED',
    width INT NULL COMMENT 'Image width in pixels',
    height INT NULL COMMENT 'Image height in pixels',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Soft delete flag',
    
    INDEX idx_user_id (user_id),
    INDEX idx_created_at (created_at),
    INDEX idx_upload_status (upload_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Uploaded image metadata';

-- Table 2: code_generation
-- Stores generated code and processing metadata
CREATE TABLE IF NOT EXISTS code_generation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    image_id BIGINT NOT NULL COMMENT 'FK to image_upload',
    user_id BIGINT NOT NULL COMMENT 'Reference to user table',
    generated_code TEXT NOT NULL COMMENT 'Generated HTML/CSS/JS code',
    code_language VARCHAR(50) NOT NULL DEFAULT 'html' COMMENT 'html, vue, react, etc.',
    generation_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, PROCESSING, COMPLETED, FAILED, TIMEOUT',
    ai_provider VARCHAR(50) NOT NULL COMMENT 'qwen-vl, wenxin, gpt4-vision',
    ai_model VARCHAR(100) NULL COMMENT 'Specific model version',
    processing_time_ms INT NULL COMMENT 'Processing duration in milliseconds',
    token_usage JSON NULL COMMENT '{"prompt_tokens": 100, "completion_tokens": 500}',
    error_message TEXT NULL COMMENT 'Error details if generation failed',
    quality_score DECIMAL(3,2) NULL COMMENT 'Optional quality assessment 0.00-1.00',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    
    INDEX idx_image_id (image_id),
    INDEX idx_user_id (user_id),
    INDEX idx_status (generation_status),
    INDEX idx_created_at (created_at),
    
    FOREIGN KEY (image_id) REFERENCES image_upload(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Generated code records';

-- Table 3: generation_history
-- Audit log for user interactions with generations
CREATE TABLE IF NOT EXISTS generation_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT 'Reference to user table',
    generation_id BIGINT NOT NULL COMMENT 'FK to code_generation',
    action_type VARCHAR(20) NOT NULL COMMENT 'VIEW, COPY, DOWNLOAD, DELETE, REGENERATE',
    action_timestamp DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    metadata JSON NULL COMMENT 'Additional action context',
    ip_address VARCHAR(45) NULL COMMENT 'User IP for audit',
    user_agent VARCHAR(500) NULL COMMENT 'Browser user agent',
    
    INDEX idx_user_id (user_id),
    INDEX idx_generation_id (generation_id),
    INDEX idx_action_timestamp (action_timestamp),
    
    FOREIGN KEY (generation_id) REFERENCES code_generation(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='User action audit log';

-- Table 4: batch_generation
-- Groups multiple image generations into a single batch
CREATE TABLE IF NOT EXISTS batch_generation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT 'Reference to user table',
    batch_name VARCHAR(255) NULL COMMENT 'Optional user-provided name',
    total_images INT NOT NULL COMMENT 'Total number of images in batch',
    completed_count INT NOT NULL DEFAULT 0 COMMENT 'Successfully completed generations',
    failed_count INT NOT NULL DEFAULT 0 COMMENT 'Failed generations',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, PROCESSING, COMPLETED, PARTIAL_FAILED, FAILED',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT NOT NULL DEFAULT 0,
    
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Batch upload tracking';

-- Table 5: batch_generation_item
-- Links individual generations to their parent batch
CREATE TABLE IF NOT EXISTS batch_generation_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    batch_id BIGINT NOT NULL COMMENT 'FK to batch_generation',
    generation_id BIGINT NOT NULL COMMENT 'FK to code_generation',
    sequence_number INT NOT NULL COMMENT 'Order in batch (1-10)',
    item_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, PROCESSING, COMPLETED, FAILED',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_batch_id (batch_id),
    INDEX idx_generation_id (generation_id),
    
    FOREIGN KEY (batch_id) REFERENCES batch_generation(id) ON DELETE CASCADE,
    FOREIGN KEY (generation_id) REFERENCES code_generation(id) ON DELETE CASCADE,
    
    UNIQUE KEY uk_batch_sequence (batch_id, sequence_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Batch item relationships';

-- Verify tables created
SELECT 'Schema creation completed' AS status;
