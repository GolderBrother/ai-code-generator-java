package com.yupi.yuaicodemother.client;

/**
 * Code Generation Provider Interface
 * Supports multiple AI vision providers (Qwen-VL, Wenxin, GPT-4 Vision)
 * 
 * IMPORTANT: Implementations should use image URLs (HTTP/HTTPS), not local files,
 * since cloud vision APIs cannot access local filesystems. Images must be publicly
 * accessible URLs (e.g., from COS/S3/OSS).
 */
public interface CodeGenerationProvider {
    
    /**
     * Generate code from image URL
     * 
     * @param imageUrl Public HTTP/HTTPS URL of the uploaded image
     *                 (typically from COS/S3/OSS). Cloud vision models will
     *                 fetch the image directly from this URL.
     * @param options  Generation options (language, style, etc.)
     * @return Generated code result with metadata
     */
    CodeGenerationResult generateCode(String imageUrl, GenerationOptions options);
    
    /**
     * Get provider name for logging and monitoring
     */
    String getProviderName();
    
    /**
     * Check if provider is available (API key configured, quota available)
     * 
     * @return true if provider is ready to generate code, false otherwise
     */
    boolean isAvailable();
    
    /**
     * Generation options
     */
    class GenerationOptions {
        private String codeLanguage = "html";
        private boolean includeComments = true;
        private boolean responsiveDesign = true;
        private boolean accessibility = true;
        
        // Getters and setters
        public String getCodeLanguage() { return codeLanguage; }
        public void setCodeLanguage(String codeLanguage) { this.codeLanguage = codeLanguage; }
        public boolean isIncludeComments() { return includeComments; }
        public void setIncludeComments(boolean includeComments) { this.includeComments = includeComments; }
        public boolean isResponsiveDesign() { return responsiveDesign; }
        public void setResponsiveDesign(boolean responsiveDesign) { this.responsiveDesign = responsiveDesign; }
        public boolean isAccessibility() { return accessibility; }
        public void setAccessibility(boolean accessibility) { this.accessibility = accessibility; }
    }
    
    /**
     * Code generation result
     */
    class CodeGenerationResult {
        private String generatedCode;
        private String model;
        private int processingTimeMs;
        private String tokenUsage;
        private boolean success;
        private String errorMessage;
        
        // Getters and setters
        public String getGeneratedCode() { return generatedCode; }
        public void setGeneratedCode(String generatedCode) { this.generatedCode = generatedCode; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public int getProcessingTimeMs() { return processingTimeMs; }
        public void setProcessingTimeMs(int processingTimeMs) { this.processingTimeMs = processingTimeMs; }
        public String getTokenUsage() { return tokenUsage; }
        public void setTokenUsage(String tokenUsage) { this.tokenUsage = tokenUsage; }
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    }
}
