package com.yupi.yuaicodemother.client;

import java.io.InputStream;

/**
 * Code Generation Provider Interface
 * Supports multiple AI vision providers (Qwen-VL, Wenxin, GPT-4 Vision)
 */
public interface CodeGenerationProvider {
    
    /**
     * Generate code from image
     * @param imageData image input stream
     * @param options generation options
     * @return generated code result
     */
    CodeGenerationResult generateCode(InputStream imageData, GenerationOptions options);
    
    /**
     * Get provider name
     */
    String getProviderName();
    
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
