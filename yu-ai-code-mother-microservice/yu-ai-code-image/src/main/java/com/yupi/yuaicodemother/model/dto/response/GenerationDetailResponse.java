package com.yupi.yuaicodemother.model.dto.response;

import lombok.Data;

/**
 * Generation Detail Response DTO
 */
@Data
public class GenerationDetailResponse {
    private Long generationId;
    private Long imageId;
    private String imageUrl;
    private String generatedCode;
    private String codeLanguage;
    private String status;
    private String aiProvider;
    private Integer processingTimeMs;
    private Double qualityScore;
    private String errorMessage;
    private String createdAt;
}
