package com.yupi.yuaicodemother.model.entity;

import com.yupi.yuaicodemother.model.enums.BatchStatus;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * Batch Generation Entity
 */
@Entity
@Table(name = "batch_generation")
@Data
public class BatchGeneration {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "user_id", nullable = false)
    private Long userId;
    
    @Column(name = "batch_name")
    private String batchName;
    
    @Column(name = "total_images", nullable = false)
    private Integer totalImages;
    
    @Column(name = "completed_count", nullable = false)
    private Integer completedCount = 0;
    
    @Column(name = "failed_count", nullable = false)
    private Integer failedCount = 0;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private BatchStatus status = BatchStatus.PENDING;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @Column(nullable = false)
    private Boolean deleted = false;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
