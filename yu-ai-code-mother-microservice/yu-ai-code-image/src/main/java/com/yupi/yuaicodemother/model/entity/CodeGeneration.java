package com.yupi.yuaicodemother.model.entity;

import com.yupi.yuaicodemother.model.enums.GenerationStatus;
import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Code Generation Entity
 */
@Entity
@Table(name = "code_generation")
@Data
public class CodeGeneration {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "image_id", nullable = false)
    private Long imageId;
    
    @Column(name = "user_id", nullable = false)
    private Long userId;
    
    @Lob
    @Column(name = "generated_code", nullable = false, columnDefinition = "TEXT")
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
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
    
    @Column(name = "quality_score", precision = 3, scale = 2)
    private BigDecimal qualityScore;
    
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
