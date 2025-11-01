package com.yupi.yuaicodemother.model.dto.response;

import lombok.Data;

/**
 * Code Generation Response DTO
 */
@Data
public class CodeGenerationResponse {
    private Long generationId;
    private String status;
    private Integer estimatedTime;
}
