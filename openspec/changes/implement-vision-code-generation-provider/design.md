# Design: Implement Vision-Based Code Generation Provider

**Change ID**: `implement-vision-code-generation-provider`  
**Version**: 1.0  
**Last Updated**: 2025-11-25  

---

## Problem Analysis

### Current State

**What Exists:**
- ✅ Image upload to COS (working)
- ✅ Database storage of image metadata (working)
- ✅ REST API endpoints (working)
- ❌ **Only MockAIProvider** - returns hardcoded HTML
- ❌ **No vision model integration** - can't analyze real images
- ❌ **Wrong interface design** - accepts InputStream, vision models need URLs

**Error Analysis:**

From `image-to-code.log`:
```json
{
  "content": "由于当前环境无法直接访问或解析您提供的图片文件(`file:///var/folders/...`)"
}
```

This error comes from **Qwen-VL-Max** saying it can't access local `file://` paths. But wait - **the image service doesn't even call Qwen yet!** 

**Hypothesis:** The log might be from the **main app** (`yu-ai-code-mother`), not the image microservice. The image microservice probably just returns mock data.

**Verification Needed:** Check which service generated the log.

### Root Cause

**Primary Issue:** Missing real AI provider implementation in `yu-ai-code-image` microservice.

**Secondary Issue:** If we implement it naively (using InputStream), we'll hit the same file:// URI problem.

**Solution:** Implement provider with URL-based architecture from the start.

---

## Architecture Design

### System Context

```
┌──────────────────────────────────────────────────────────────────┐
│                    AI Code Generator System                      │
│                                                                  │
│  ┌─────────────────┐              ┌─────────────────────────┐  │
│  │  Main App       │              │  Image-to-Code Service  │  │
│  │  (yu-ai-code-   │              │  (yu-ai-code-image)     │  │
│  │   mother)       │              │                         │  │
│  │                 │              │  ┌──────────────────┐   │  │
│  │  - Chat UI      │              │  │ NEW: QwenVL      │   │  │
│  │  - Text gen     │              │  │ CodeGeneration   │   │  │
│  │  - Image        │              │  │ Provider         │   │  │
│  │    analysis     │              │  └──────────────────┘   │  │
│  │    (working)    │              │                         │  │
│  └─────────────────┘              └─────────────────────────┘  │
│         │                                    │                 │
│         │ Uses                               │ Uses            │
│         ↓                                    ↓                 │
│  ┌──────────────────────────────────────────────────────┐     │
│  │         Shared: Qwen-VL-Max Vision Model             │     │
│  │         (Alibaba Cloud DashScope API)                │     │
│  └──────────────────────────────────────────────────────┘     │
└──────────────────────────────────────────────────────────────────┘
```

**Key Insight:** Both services should use the same vision model pattern, just with different prompts.

### Component Architecture

```
yu-ai-code-image/
├── controller/
│   └── ImageToCodeController
│       ├── POST /upload → ImageUploadService
│       └── POST /generate/{imageId} → CodeGenerationService
│
├── service/
│   ├── ImageUploadService (existing, working)
│   │   ├── Validates image
│   │   ├── Uploads to COS
│   │   └── Saves to database
│   │
│   └── CodeGenerationService
│       ├── Gets ImageUpload from DB
│       ├── Extracts COS URL
│       ├── Calls CodeGenerationProvider ← **CORE CHANGE**
│       └── Saves generated code
│
├── client/
│   ├── CodeGenerationProvider (interface) ← **MODIFY**
│   ├── impl/
│   │   ├── MockAIProvider ← **UPDATE**
│   │   └── QwenVLCodeGenerationProvider ← **NEW**
│   └── factory/
│       └── ProviderFactory ← **NEW**
│
└── config/
    ├── VisionModelConfig ← **NEW**
    └── ProviderConfig ← **NEW**
```

---

## Interface Design

### Updated Interface

```java
package com.yupi.yuaicodemother.client;

import java.net.URL;

/**
 * Code Generation Provider Interface
 * 
 * Supports multiple AI vision providers (Qwen-VL, Wenxin, GPT-4 Vision)
 * 
 * IMPORTANT: Implementations should use image URLs, not local files,
 * since cloud vision APIs cannot access local filesystems.
 */
public interface CodeGenerationProvider {
    
    /**
     * Generate code from image URL
     * 
     * @param imageUrl Public HTTP/HTTPS URL of the uploaded image
     *                 (typically from COS/S3/OSS)
     * @param options  Generation options (language, style, etc.)
     * @return Generated code result with metadata
     * @throws AIServiceException if vision API call fails
     * @throws ImageValidationException if imageUrl is invalid
     */
    CodeGenerationResult generateCode(String imageUrl, GenerationOptions options);
    
    /**
     * Get provider name for logging and monitoring
     */
    String getProviderName();
    
    /**
     * Check if provider is available (API key configured, quota available)
     */
    boolean isAvailable();
    
    // ... (GenerationOptions and CodeGenerationResult classes unchanged)
}
```

**Key Changes:**
1. `InputStream imageData` → `String imageUrl`
2. Added JavaDoc explaining why URLs are required
3. Added `isAvailable()` for health checks

---

## Implementation Design

### QwenVLCodeGenerationProvider

```java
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
```

**Design Highlights:**
1. **URL Validation**: Early check, clear error messages
2. **Prompt Engineering**: Detailed instructions for quality code
3. **Error Handling**: Graceful degradation, detailed logging
4. **Metrics**: Track processing time and token usage
5. **Configuration**: Conditional bean based on properties

---

## Configuration Design

### VisionModelConfig

```java
package com.yupi.yuaicodemother.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Slf4j
@Configuration
public class VisionModelConfig {
    
    @Value("${langchain4j.open-ai.chat-model.api-key}")
    private String apiKey;
    
    @Value("${langchain4j.open-ai.chat-model.base-url}")
    private String baseUrl;
    
    @Value("${langchain4j.open-ai.chat-model.model-name:qwen-vl-max}")
    private String modelName;
    
    @Value("${langchain4j.open-ai.chat-model.timeout:60s}")
    private Duration timeout;
    
    @Value("${langchain4j.open-ai.chat-model.temperature:0.1}")
    private Double temperature;
    
    @Value("${langchain4j.open-ai.chat-model.max-tokens:8192}")
    private Integer maxTokens;
    
    @Bean(name = "visionChatModel")
    public ChatLanguageModel visionChatModel() {
        log.info("Initializing vision chat model: model={}, baseUrl={}", 
                 modelName, baseUrl);
        
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .timeout(timeout)
                .temperature(temperature)
                .maxTokens(maxTokens)
                .logRequests(true)
                .logResponses(true)
                .build();
    }
}
```

### Application Configuration

**File:** `yu-ai-code-image/src/main/resources/application.yml`

```yaml
# Code Generation Provider
code-generation:
  provider: qwen-vl  # Options: qwen-vl, mock
  
# LangChain4j OpenAI (Qwen) Configuration
langchain4j:
  open-ai:
    chat-model:
      api-key: ${QWEN_API_KEY:sk-your-key-here}
      base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
      model-name: qwen-vl-max
      timeout: 60s
      temperature: 0.1
      max-tokens: 8192

# Logging
logging:
  level:
    com.yupi.yuaicodemother.client: DEBUG
    dev.langchain4j: DEBUG
```

---

## Data Flow Design

### Complete Request Flow

```
┌─────────┐
│ User    │
└────┬────┘
     │ 1. Upload screenshot.png
     ↓
┌────────────────────┐
│ POST /api/v1/      │
│ image-to-code/     │
│ upload             │
└────┬───────────────┘
     │ 2. Validate & upload to COS
     ↓
┌────────────────────────────────┐
│ ImageUploadService             │
│  - Validate file (PNG/JPG)     │
│  - Upload to COS               │
│  - Save to database:           │
│    {                           │
│      id: 123,                  │
│      storageUrl:               │
│        "https://cos.../img.jpg"│
│    }                           │
└────┬───────────────────────────┘
     │ 3. Return imageId=123
     ↓
┌─────────┐
│ Frontend│
│ displays│
│ preview │
└────┬────┘
     │ 4. User clicks "Generate Code"
     ↓
┌────────────────────┐
│ POST /api/v1/      │
│ image-to-code/     │
│ generate/123       │
└────┬───────────────┘
     │ 5. Trigger code generation
     ↓
┌─────────────────────────────────────┐
│ CodeGenerationService               │
│  - Get ImageUpload(id=123)          │
│  - Extract storageUrl               │
│  - Call provider.generateCode(url)  │
└────┬────────────────────────────────┘
     │ 6. Pass COS URL
     ↓
┌───────────────────────────────────────┐
│ QwenVLCodeGenerationProvider          │
│  1. validateImageUrl(cosUrl)          │
│  2. buildPrompt(options)              │
│  3. UserMessage.from(                 │
│       TextContent("生成代码..."),      │
│       ImageContent.from(cosUrl)       │
│     )                                 │
│  4. visionChatModel.generate(msg)     │
└────┬──────────────────────────────────┘
     │ 7. HTTP POST with COS URL
     ↓
┌──────────────────────────────────┐
│ Qwen-VL-Max API                  │
│  1. Fetch image from COS URL     │
│  2. Analyze UI elements          │
│  3. Generate HTML/CSS/JS         │
│  4. Return code                  │
└────┬─────────────────────────────┘
     │ 8. Generated code response
     ↓
┌─────────────────────────────────────┐
│ QwenVLCodeGenerationProvider        │
│  - Extract code from response       │
│  - Build CodeGenerationResult       │
└────┬────────────────────────────────┘
     │ 9. Return result
     ↓
┌─────────────────────────────────────┐
│ CodeGenerationService               │
│  - Save to database:                │
│    {                                │
│      id: 456,                       │
│      imageId: 123,                  │
│      generatedCode: "<html>...",    │
│      status: COMPLETED              │
│    }                                │
└────┬────────────────────────────────┘
     │ 10. Return generationId=456
     ↓
┌─────────┐
│ Frontend│
│ displays│
│ code    │
└─────────┘
```

---

## Error Handling Design

### Error Scenarios

| Error | Detection Point | Handling Strategy |
|-------|----------------|-------------------|
| **Invalid image URL** | `validateImageUrl()` | Throw `ImageValidationException` early |
| **COS URL not accessible** | Qwen API call | Vision model returns error → log + return to user |
| **Vision API timeout** | LangChain4j client | Retry once, then fail with timeout message |
| **Vision API quota exceeded** | API response | Return clear quota error, suggest upgrade |
| **Invalid API key** | First API call | Fail fast, log configuration error |
| **Network failure** | HTTP client | Retry with exponential backoff (3 attempts) |
| **Malformed generated code** | (No validation) | Return as-is, user can edit/fix |

### Error Response Format

```java
{
  "success": false,
  "errorMessage": "Vision API timeout after 60s. Please try again.",
  "errorCode": "VISION_API_TIMEOUT",
  "processingTimeMs": 60000
}
```

---

## Testing Strategy

### Unit Tests

**File:** `QwenVLCodeGenerationProviderTest.java`

```java
@Test
void testGenerateCode_validUrl_success() {
    String imageUrl = "https://cos.ap-guangzhou.myqcloud.com/test.jpg";
    GenerationOptions options = new GenerationOptions();
    
    CodeGenerationResult result = provider.generateCode(imageUrl, options);
    
    assertThat(result.isSuccess()).isTrue();
    assertThat(result.getGeneratedCode()).isNotBlank();
    assertThat(result.getModel()).isEqualTo("qwen-vl-max");
}

@Test
void testGenerateCode_fileUrl_throwsException() {
    String fileUrl = "file:///tmp/test.jpg";
    
    assertThatThrownBy(() -> provider.generateCode(fileUrl, new GenerationOptions()))
        .isInstanceOf(ImageValidationException.class)
        .hasMessageContaining("must be HTTP/HTTPS");
}
```

### Integration Tests

**Scenario:** End-to-end code generation
```
1. Upload real UI screenshot
2. Verify COS upload succeeds
3. Call /generate/{imageId}
4. Verify Qwen-VL-Max called with COS URL
5. Verify generated code contains HTML/CSS
6. Verify code saved to database
```

### Manual Testing Checklist

- [ ] Upload simple landing page screenshot → Generates HTML
- [ ] Upload complex dashboard screenshot → Generates structured code
- [ ] Upload mobile app screenshot → Generates responsive code
- [ ] Test with invalid URL (file://) → Rejects with clear error
- [ ] Test with broken COS URL → Returns API error gracefully
- [ ] Monitor logs → No file:// URIs, only https:// URLs

---

## Deployment Design

### Deployment Sequence

1. **Pre-deployment:**
   - Set `QWEN_API_KEY` environment variable
   - Configure `code-generation.provider=qwen-vl` in application.yml

2. **Deploy:**
   - Build: `mvn clean package -pl yu-ai-code-image`
   - Deploy JAR to server
   - Restart service

3. **Post-deployment:**
   - Health check: `GET /actuator/health`
   - Test upload: `POST /api/v1/image-to-code/upload`
   - Test generation: `POST /api/v1/image-to-code/generate/{imageId}`
   - Monitor logs for vision API calls

### Rollback Plan

**If generation fails:**
1. Switch provider: `code-generation.provider=mock`
2. Restart service
3. Investigate Qwen API issues
4. Fix and redeploy

---

## Performance Considerations

### Expected Performance

| Metric | Target | Notes |
|--------|--------|-------|
| Image upload | < 3s | COS upload time |
| Code generation | 10-30s | Vision model analysis + code gen |
| Total flow | < 35s | Upload + generation |
| Success rate | > 90% | For valid UI screenshots |

### Optimization Opportunities

1. **Caching:** Cache generated code for identical images (MD5 hash)
2. **Parallel processing:** Generate multiple code variants simultaneously
3. **Streaming:** Stream generated code as it's produced
4. **Queue:** Use async queue for batch processing

---

## Conclusion

This design provides a **robust, URL-based architecture** for vision-powered code generation. By using COS URLs directly, we avoid the file:// URI problem entirely and align with cloud API requirements.

The implementation follows proven patterns from the main app, ensuring reliability and maintainability.
