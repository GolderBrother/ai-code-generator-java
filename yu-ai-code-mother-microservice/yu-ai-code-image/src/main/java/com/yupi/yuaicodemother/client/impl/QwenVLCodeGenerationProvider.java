package com.yupi.yuaicodemother.client.impl;

import cn.hutool.core.util.StrUtil;
import com.yupi.yuaicodemother.client.CodeGenerationProvider;
import com.yupi.yuaicodemother.exception.AIServiceException;
import com.yupi.yuaicodemother.exception.ImageValidationException;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.output.Response;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Qwen-VL Code Generation Provider
 * 
 * Uses Qwen-VL-Max vision model to analyze UI screenshots
 * and generate corresponding frontend code (HTML/CSS/JavaScript).
 */
@Slf4j
@Component
@ConditionalOnProperty(
    prefix = "code-generation",
    name = "provider",
    havingValue = "qwen-vl"
)
public class QwenVLCodeGenerationProvider implements CodeGenerationProvider {
    
    private final ChatLanguageModel visionChatModel;
    private final String systemPrompt;
    
    public QwenVLCodeGenerationProvider(ChatLanguageModel visionChatModel) {
        this.visionChatModel = visionChatModel;
        this.systemPrompt = buildSystemPrompt();
    }
    
    @Override
    public CodeGenerationResult generateCode(String imageUrl, GenerationOptions options) {
        long startTime = System.currentTimeMillis();
        
        try {
            // 1. Validate image URL
            validateImageUrl(imageUrl);
            
            // 2. Build user message
            UserMessage userMessage = buildUserMessage(imageUrl, options);
            
            // 3. Call vision model
            log.info("Calling Qwen-VL-Max for code generation: url={}, language={}", 
                     imageUrl, options.getCodeLanguage());
            
            Response<AiMessage> response = visionChatModel.generate(userMessage);
            
            // 4. Extract generated code
            String generatedCode = response.content().text();
            
            // 5. Build result
            CodeGenerationResult result = new CodeGenerationResult();
            result.setSuccess(true);
            result.setGeneratedCode(generatedCode);
            result.setModel("qwen-vl-max");
            result.setProcessingTimeMs((int) (System.currentTimeMillis() - startTime));
            result.setTokenUsage(formatTokenUsage(response.tokenUsage()));
            
            log.info("Code generation completed: codeLength={}, time={}ms", 
                     generatedCode.length(), result.getProcessingTimeMs());
            
            return result;
            
        } catch (Exception e) {
            log.error("Code generation failed: url={}, error={}", imageUrl, e.getMessage(), e);
            
            CodeGenerationResult result = new CodeGenerationResult();
            result.setSuccess(false);
            result.setErrorMessage(e.getMessage());
            result.setProcessingTimeMs((int) (System.currentTimeMillis() - startTime));
            
            return result;
        }
    }
    
    @Override
    public String getProviderName() {
        return "qwen-vl-code-generator";
    }
    
    @Override
    public boolean isAvailable() {
        return visionChatModel != null;
    }
    
    /**
     * Validate image URL format
     * 
     * @param imageUrl Image URL to validate
     * @throws ImageValidationException if URL is invalid
     */
    private void validateImageUrl(String imageUrl) {
        if (StrUtil.isBlank(imageUrl)) {
            throw new ImageValidationException("Image URL is blank", "INVALID_URL");
        }
        
        if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
            throw new ImageValidationException(
                "Image URL must be HTTP/HTTPS, got: " + imageUrl,
                "INVALID_URL_PROTOCOL"
            );
        }
        
        log.debug("Image URL validated: {}", imageUrl);
    }
    
    /**
     * Build user message with image and instructions
     * 
     * @param imageUrl Image URL
     * @param options Generation options
     * @return UserMessage containing prompt and image
     */
    private UserMessage buildUserMessage(String imageUrl, GenerationOptions options) {
        String prompt = buildPrompt(options);
        
        return UserMessage.from(
            TextContent.from(prompt),
            ImageContent.from(imageUrl)
        );
    }
    
    /**
     * Build generation prompt based on options
     * 
     * @param options Generation options
     * @return Formatted prompt
     */
    private String buildPrompt(GenerationOptions options) {
        StringBuilder prompt = new StringBuilder();
        
        prompt.append("分析这个UI设计截图,生成完整的").append(options.getCodeLanguage()).append("代码。\n\n");
        prompt.append("要求:\n");
        prompt.append("1. 精确还原UI设计的布局、颜色、字体、间距\n");
        prompt.append("2. 使用语义化的HTML标签\n");
        prompt.append("3. CSS样式要完整、现代化\n");
        
        if (options.isResponsiveDesign()) {
            prompt.append("4. 实现响应式设计,支持移动端和PC端\n");
        }
        
        if (options.isAccessibility()) {
            prompt.append("5. 添加无障碍属性(ARIA labels, alt text等)\n");
        }
        
        if (options.isIncludeComments()) {
            prompt.append("6. 添加代码注释,说明关键部分\n");
        }
        
        prompt.append("\n只返回代码,不要其他解释。");
        
        return prompt.toString();
    }
    
    /**
     * Build system prompt for code generation
     * 
     * @return System prompt
     */
    private String buildSystemPrompt() {
        return """
            你是一位资深前端开发专家,擅长将UI设计精确转换为高质量代码。
            
            你的职责:
            - 分析UI截图,识别所有视觉元素
            - 生成干净、可维护的代码
            - 遵循最佳实践和现代Web标准
            - 确保代码可以直接使用,无需修改
            
            代码风格:
            - 使用语义化HTML5标签
            - CSS采用BEM命名规范或语义化类名
            - 避免内联样式,统一使用<style>标签
            - JavaScript使用ES6+语法
            - 代码格式规范,缩进一致
            """;
    }
    
    /**
     * Format token usage for storage
     * 
     * @param tokenUsage Token usage from response
     * @return JSON string
     */
    private String formatTokenUsage(dev.langchain4j.model.output.TokenUsage tokenUsage) {
        if (tokenUsage == null) return null;
        
        return String.format(
            "{\"prompt_tokens\": %d, \"completion_tokens\": %d, \"total_tokens\": %d}",
            tokenUsage.inputTokenCount(),
            tokenUsage.outputTokenCount(),
            tokenUsage.totalTokenCount()
        );
    }
}
