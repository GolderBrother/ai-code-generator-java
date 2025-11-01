package com.yupi.yuaicodemother.model.dto.request;

import lombok.Data;

/**
 * Generate Code Request DTO
 */
@Data
public class GenerateCodeRequest {
    private String codeLanguage = "html";
    private Boolean includeComments = true;
    private Boolean responsiveDesign = true;
    private Boolean accessibility = true;
}
