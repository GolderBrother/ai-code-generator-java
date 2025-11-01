# Data Model: Image to Code Generation

**Feature**: 001-image-to-code  
**Date**: 2025-11-01  
**Database**: MySQL 8.0+

## Overview

This document defines the database schema and entity relationships for the image-to-code generation feature.

## Entity Relationship Diagram

```text
┌─────────────┐
│    User     │ (existing in yu-ai-code-user)
│  (id, ...)  │
└──────┬──────┘
       │ 1
       │
       │ N
┌──────┴──────────────┐
│   ImageUpload       │
│  - id (PK)          │
│  - user_id (FK)     │
│  - filename         │
│  - file_size        │
│  - file_type        │
│  - storage_path     │
│  - upload_status    │
│  - created_at       │
│  - updated_at       │
└──────┬──────────────┘
       │ 1
       │
       │ 1
┌──────┴──────────────┐
│  CodeGeneration     │
│  - id (PK)          │
│  - image_id (FK)    │
│  - user_id (FK)     │
│  - generated_code   │
│  - code_language    │
│  - generation_status│
│  - ai_provider      │
│  - ai_model         │
│  - processing_time  │
│  - error_message    │
│  - created_at       │
└──────┬──────────────┘
       │ N
       │
       │ 1
┌──────┴──────────────┐
│ GenerationHistory   │
│  - id (PK)          │
│  - user_id (FK)     │
│  - generation_id(FK)│
│  - action_type      │
│  - action_timestamp │
│  - metadata (JSON)  │
└─────────────────────┘

┌─────────────────────┐
│  BatchGeneration    │
│  - id (PK)          │
│  - user_id (FK)     │
│  - batch_name       │
│  - total_images     │
│  - completed_count  │
│  - failed_count     │
│  - status           │
│  - created_at       │
│  - updated_at       │
└──────┬──────────────┘
       │ 1
       │
       │ N
┌──────┴──────────────┐
│ BatchGenerationItem │
│  - id (PK)          │
│  - batch_id (FK)    │
│  - generation_id(FK)│
│  - sequence_number  │
│  - item_status      │
└─────────────────────┘
```

## Table Definitions

### 1. image_upload

Stores metadata for uploaded images.

```sql
CREATE TABLE image_upload (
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
```

**Validation Rules**:
- `file_size` ≤ 10,485,760 bytes (10MB)
- `file_type` IN ('image/png', 'image/jpeg', 'image/webp')
- `upload_status` IN ('PENDING', 'UPLOADING', 'COMPLETED', 'FAILED')

**Lifecycle**:
- Created when user initiates upload
- Updated to COMPLETED after successful OSS upload
- Auto-deleted after 30 days via scheduled job

---

### 2. code_generation

Stores generated code and processing metadata.

```sql
CREATE TABLE code_generation (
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
```

**Validation Rules**:
- `generation_status` IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'TIMEOUT')
- `processing_time_ms` ≤ 180,000 (3 minutes max per spec)
- `ai_provider` IN ('qwen-vl', 'wenxin', 'gpt4-vision', 'claude3-vision')

**State Transitions**:
```
PENDING → PROCESSING → COMPLETED
                     → FAILED
                     → TIMEOUT (after 3 minutes)
```

---

### 3. generation_history

Audit log for user interactions with generations (view, copy, download, delete).

```sql
CREATE TABLE generation_history (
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
```

**Retention**: Auto-delete records older than 90 days (longer than generation retention for audit purposes).

**Use Cases**:
- Display user's recent conversions (FR-011)
- Track most frequently copied/downloaded generations
- Analytics on feature usage patterns

---

### 4. batch_generation

Groups multiple image generations into a single batch for batch processing feature.

```sql
CREATE TABLE batch_generation (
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
```

**Validation Rules**:
- `total_images` ≤ 10 (per spec FR-009)
- `status` IN ('PENDING', 'PROCESSING', 'COMPLETED', 'PARTIAL_FAILED', 'FAILED')

---

### 5. batch_generation_item

Links individual generations to their parent batch.

```sql
CREATE TABLE batch_generation_item (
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
```

---

## Domain Models (Java Entities)

### ImageUpload.java

```java
@Entity
@Table(name = "image_upload")
public class ImageUpload {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "user_id", nullable = false)
    private Long userId;
    
    @Column(nullable = false)
    private String filename;
    
    @Column(name = "file_size", nullable = false)
    private Long fileSize;
    
    @Column(name = "file_type", nullable = false)
    private String fileType;
    
    @Column(name = "storage_path", nullable = false)
    private String storagePath;
    
    @Column(name = "storage_url")
    private String storageUrl;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "upload_status", nullable = false)
    private UploadStatus uploadStatus = UploadStatus.PENDING;
    
    private Integer width;
    private Integer height;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @Column(nullable = false)
    private Boolean deleted = false;
    
    // One-to-one relationship with CodeGeneration
    @OneToOne(mappedBy = "imageUpload", cascade = CascadeType.ALL)
    private CodeGeneration codeGeneration;
}
```

### CodeGeneration.java

```java
@Entity
@Table(name = "code_generation")
public class CodeGeneration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "image_id", nullable = false)
    private Long imageId;
    
    @Column(name = "user_id", nullable = false)
    private Long userId;
    
    @Lob
    @Column(name = "generated_code", nullable = false)
    private String generatedCode;
    
    @Column(name = "code_language", nullable = false)
    private String codeLanguage = "html";
    
    @Enumerated(EnumType.STRING)
    @Column(name = "generation_status", nullable = false)
    private GenerationStatus generationStatus = GenerationStatus.PENDING;
    
    @Column(name = "ai_provider", nullable = false)
    private String aiProvider;
    
    @Column(name = "ai_model")
    private String aiModel;
    
    @Column(name = "processing_time_ms")
    private Integer processingTimeMs;
    
    @Column(name = "token_usage", columnDefinition = "JSON")
    private String tokenUsage;
    
    @Lob
    @Column(name = "error_message")
    private String errorMessage;
    
    @Column(name = "quality_score")
    private BigDecimal qualityScore;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @Column(nullable = false)
    private Boolean deleted = false;
    
    // Relationships
    @OneToOne
    @JoinColumn(name = "image_id", insertable = false, updatable = false)
    private ImageUpload imageUpload;
    
    @OneToMany(mappedBy = "codeGeneration", cascade = CascadeType.ALL)
    private List<GenerationHistory> historyRecords;
}
```

### Enums

```java
public enum UploadStatus {
    PENDING,
    UPLOADING,
    COMPLETED,
    FAILED
}

public enum GenerationStatus {
    PENDING,
    PROCESSING,
    COMPLETED,
    FAILED,
    TIMEOUT
}

public enum ActionType {
    VIEW,
    COPY,
    DOWNLOAD,
    DELETE,
    REGENERATE
}

public enum BatchStatus {
    PENDING,
    PROCESSING,
    COMPLETED,
    PARTIAL_FAILED,
    FAILED
}
```

---

## Data Access Patterns

### Query Examples

**1. Get user's recent generations (for history feature)**
```sql
SELECT 
    g.id, g.generated_code, g.code_language, g.generation_status,
    i.filename, i.storage_url, i.width, i.height,
    g.created_at
FROM code_generation g
INNER JOIN image_upload i ON g.image_id = i.id
WHERE g.user_id = ? 
  AND g.deleted = 0 
  AND g.generation_status = 'COMPLETED'
ORDER BY g.created_at DESC
LIMIT 50;
```

**2. Get batch processing progress**
```sql
SELECT 
    b.id, b.batch_name, b.total_images, 
    b.completed_count, b.failed_count, b.status,
    COUNT(bi.id) as processed_count
FROM batch_generation b
LEFT JOIN batch_generation_item bi ON b.id = bi.batch_id
WHERE b.id = ? AND b.deleted = 0
GROUP BY b.id;
```

**3. Check user daily generation quota**
```sql
SELECT COUNT(*) as today_count
FROM code_generation
WHERE user_id = ?
  AND created_at >= CURDATE()
  AND deleted = 0;
```

---

## Data Retention and Cleanup

### Scheduled Jobs

**1. Delete old images (30-day retention)**
```sql
-- Mark as deleted
UPDATE image_upload 
SET deleted = 1 
WHERE created_at < DATE_SUB(NOW(), INTERVAL 30 DAY) 
  AND deleted = 0;

-- Cascade deletion to code_generation via FK
```

**2. Delete old history records (90-day retention)**
```sql
DELETE FROM generation_history 
WHERE action_timestamp < DATE_SUB(NOW(), INTERVAL 90 DAY);
```

**3. Cleanup orphaned records**
```sql
-- Delete code_generation records without image_upload
DELETE FROM code_generation 
WHERE image_id NOT IN (SELECT id FROM image_upload WHERE deleted = 0);
```

---

## Indexing Strategy

- **Primary Lookups**: All tables have indexed `user_id` for user-scoped queries
- **Temporal Queries**: `created_at` and `action_timestamp` indexed for history/audit queries
- **Status Filtering**: `upload_status`, `generation_status`, `status` indexed for filtering
- **Foreign Keys**: All FK columns indexed for join performance

---

## Estimated Storage

**Assumptions**:
- 10,000 generations/day
- Average image: 2MB
- Average generated code: 5KB
- 30-day retention

**Calculations**:
- Images: 10,000 × 2MB × 30 days = 600GB (OSS storage)
- Database:
  - image_upload: 10,000 × 1KB × 30 = 300MB
  - code_generation: 10,000 × 5KB × 30 = 1.5GB
  - generation_history: 50,000 × 0.5KB × 90 = 2.25GB
  - **Total DB: ~4GB/month**

**Scaling Considerations**:
- Add partitioning on `created_at` when tables exceed 10M rows
- Consider moving `generated_code` to separate blob storage if code size grows significantly
- Archive completed batches older than 7 days to cold storage
