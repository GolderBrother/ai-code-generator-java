# Change: Implement Vision-Based Code Generation Provider

**Change ID**: `implement-vision-code-generation-provider`  
**Status**: Proposed  
**Created**: 2025-11-25  
**Priority**: Critical  

---

## Why

The `yu-ai-code-image` microservice is currently non-functional due to missing real AI integration. The error log reveals:

**Error Evidence:**
```
"content" : "帮我生成应用\n\n[用户上传了 1 张图片,请根据图片内容生成相应的网站代码]\n\n=== 图片分析结果 ===\n由于当前环境无法直接访问或解析您提供的图片文件(`file:///var/folders/...`)"
```

**Root Cause Analysis:**

1. **Missing Real AI Provider**: Only `MockAIProvider` exists; no actual vision model integration
2. **Wrong Interface Design**: `CodeGenerationProvider.generateCode()` accepts `InputStream`, but vision models (Qwen-VL-Max) require **HTTP/HTTPS URLs**, not file streams
3. **File URI Problem**: Even if implemented, passing `file://` URIs to cloud APIs fails (they can't access local filesystems)
4. **No Vision Model Configuration**: The image service lacks LangChain4j vision model beans and configuration

**Key Facts:**
- Images are already uploaded to Tencent COS with public HTTPS URLs
- Qwen-VL-Max supports URL-based image input natively
- The main app (`yu-ai-code-mother`) successfully uses vision models with COS URLs
- The image-to-code microservice needs the same architecture

---

## What Changes

### Core Solution

**Implement `QwenVLCodeGenerationProvider`** that:
1. Accepts image **URLs** instead of `InputStream`
2. Uses LangChain4j's `VisionChatModel` with Qwen-VL-Max
3. Passes COS image URLs directly to the vision model
4. Generates HTML/CSS/JavaScript code from UI screenshots

### Technical Approach

**Architecture:**
```
┌──────────────┐      ┌────────────────────────────┐      ┌──────────────┐
│   Frontend   │──┬──→│  ImageToCodeController     │      │  Tencent COS │
│              │  │   │                            │      │  (Images)    │
└──────────────┘  │   └────────┬───────────────────┘      └──────────────┘
                  │            ↓                                  ↑
         Upload   │   CodeGenerationServiceImpl                  │
         Image    │            ↓                                  │
                  │   QwenVLCodeGenerationProvider                │
                  └──→         ├─ Get COS URL from ImageUpload   │
                               ├─ Create UserMessage with        │
                               │  ImageContent.from(cosUrl) ─────┘
                               │
                               ↓
                      ┌────────────────────┐
                      │  Qwen-VL-Max API   │
                      │  (Alibaba Cloud)   │
                      │                    │
                      │  1. Fetches image  │
                      │  2. Analyzes UI    │
                      │  3. Generates code │
                      └────────────────────┘
```

### Implementation Changes

#### 1. Modify `CodeGenerationProvider` Interface

**Change signature** from `InputStream` to URL-based approach:

```java
public interface CodeGenerationProvider {
    /**
     * Generate code from image URL
     * @param imageUrl COS image URL (HTTP/HTTPS)
     * @param options generation options
     * @return generated code result
     */
    CodeGenerationResult generateCode(String imageUrl, GenerationOptions options);
    
    String getProviderName();
}
```

#### 2. Create `QwenVLCodeGenerationProvider`

**New file:** `yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/client/impl/QwenVLCodeGenerationProvider.java`

**Responsibilities:**
- Validate image URL (must be HTTP/HTTPS)
- Build vision model prompt for code generation
- Call Qwen-VL-Max with COS image URL
- Parse and format generated code
- Handle errors and retries

#### 3. Add Vision Model Configuration

**New file:** `yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/config/VisionModelConfig.java`

**Beans:**
- `ChatLanguageModel visionChatModel` (Qwen-VL-Max)
- Configured with API key, timeout, temperature
- Same configuration as main app's vision model

#### 4. Update `CodeGenerationServiceImpl`

**Change:** Pass COS URL instead of file stream:

```java
// OLD:
InputStream imageStream = getImageInputStream(imageUpload.getStoragePath());
CodeGenerationResult result = codeGenerationProvider.generateCode(imageStream, options);

// NEW:
String cosImageUrl = imageUpload.getStorageUrl(); // Already in database!
CodeGenerationResult result = codeGenerationProvider.generateCode(cosImageUrl, options);
```

#### 5. Update `MockAIProvider` for Testing

**Change signature** to match new interface:

```java
@Override
public CodeGenerationResult generateCode(String imageUrl, GenerationOptions options) {
    log.info("Mock AI Provider: Would analyze image at {}", imageUrl);
    // ... return mock code
}
```

### Alternative Considered

**Option 1: Keep InputStream, convert internally** (rejected)
- Cons: Still requires downloading image locally first
- Cons: Cannot pass to cloud vision API
- Cons: Slower, more complex

**Option 2: Support both InputStream and URL** (rejected)
- Cons: Interface complexity
- Cons: No use case for InputStream with cloud APIs
- Cons: Dead code path

**Option 3: Use URL-based interface** (✅ chosen)
- Pros: Simple, direct, fast
- Pros: Aligns with cloud API requirements
- Pros: No local file handling needed
- Cons: None (images already in COS)

---

## Impact

### Affected Specs
- `specs/image-to-code-vision-provider/spec.md` (new)

### Affected Code

**Modified Files:**
1. `CodeGenerationProvider.java` - Interface signature change
2. `MockAIProvider.java` - Update to new signature  
3. `CodeGenerationServiceImpl.java` - Pass URL instead of stream
4. `ImageUpload.java` - Ensure `storageUrl` field populated

**New Files:**
1. `QwenVLCodeGenerationProvider.java` - Real AI implementation
2. `VisionModelConfig.java` - LangChain4j configuration
3. `application-image.yml` - Vision model properties

**Removed Code:**
- `getImageInputStream()` method (no longer needed)
- Local file reading logic

### Breaking Changes
- `CodeGenerationProvider` interface signature change (internal API only)
- `MockAIProvider` must be updated (simple 1-line change)

### Dependencies Added
```xml
<!-- In yu-ai-code-image/pom.xml -->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-open-ai</artifactId>
</dependency>
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-core</artifactId>
</dependency>
```

### Risk Assessment
- **Medium Risk**: Interface change affects all providers (only 1 exists currently)
- **Low Risk**: New implementation follows proven pattern from main app
- **Mitigation**: Thorough testing with real images before production

---

## Migration Path

### Deployment Steps
1. Build and deploy updated image microservice
2. Configure Qwen API key in environment
3. Enable new provider (disable mock if needed)
4. Test with sample UI screenshots
5. Monitor success rate and code quality

### Rollback Plan
If vision model integration fails:
1. Re-enable `MockAIProvider` via configuration
2. Investigate API credentials/quota
3. Check COS URL accessibility
4. Verify vision model configuration
5. Redeploy fix

### Configuration Required

**Environment Variables:**
```bash
# Qwen Vision Model
QWEN_API_KEY=sk-xxx...
QWEN_VISION_MODEL=qwen-vl-max
QWEN_VISION_TIMEOUT=60000
QWEN_VISION_TEMPERATURE=0.1

# Provider Selection
CODE_GENERATION_PROVIDER=qwen-vl  # or "mock" for testing
```

**Application Properties:**
```yaml
langchain4j:
  open-ai:
    chat-model:
      api-key: ${QWEN_API_KEY}
      base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
      model-name: ${QWEN_VISION_MODEL:qwen-vl-max}
      timeout: ${QWEN_VISION_TIMEOUT:60s}
      temperature: ${QWEN_VISION_TEMPERATURE:0.1}
      max-tokens: 8192
```

---

## Success Criteria

1. ✅ Image-to-code API returns real generated code (not mock)
2. ✅ Vision model successfully analyzes UI screenshots
3. ✅ Generated code includes HTML/CSS/JavaScript
4. ✅ No "无法访问文件" errors in logs
5. ✅ COS URLs passed directly to vision model (no file:// URIs)
6. ✅ Code generation completes in < 30 seconds
7. ✅ Success rate > 90% for valid UI screenshots
8. ✅ Error messages are clear and actionable

---

## Related Changes

- **Depends on**: COS image upload (already working)
- **Builds on**: Main app's vision model architecture
- **Complements**: `fix-vision-model-file-uri-issue` (same root cause)
- **Enables**: Future enhancements (multi-image support, style transfer, etc.)

---

## Timeline

**Total Duration**: 4-6 hours

- **Phase 1** (1h): Update interface and configuration
- **Phase 2** (2h): Implement QwenVLCodeGenerationProvider
- **Phase 3** (1h): Testing with real UI screenshots
- **Phase 4** (1h): Documentation and validation
- **Buffer** (1h): Edge cases and error handling

---

## Technical Notes

### Why URLs, Not Streams?

**Cloud Vision APIs require publicly accessible URLs:**

```java
// ❌ DOESN'T WORK - Cloud API can't read your server's files
InputStream stream = new FileInputStream("/tmp/image.jpg");
visionModel.analyze(stream); // No such API method!

// ✅ WORKS - Cloud API fetches from public URL
String publicUrl = "https://cos.ap-guangzhou.myqcloud.com/image.jpg";
ImageContent image = ImageContent.from(publicUrl);
UserMessage message = UserMessage.from(image);
Response<AiMessage> response = visionModel.generate(message);
```

### Prompt Engineering for Code Generation

**System Prompt:**
```
You are an expert frontend developer. Analyze the provided UI screenshot and generate clean, production-ready code.

Requirements:
- Generate HTML with semantic markup
- Include CSS for exact visual reproduction
- Add JavaScript for any interactive elements
- Use modern best practices
- Include responsive design (mobile-first)
- Add accessibility attributes (ARIA labels)
- Write clean, commented code

Output only the code, no explanations.
```

**User Message:**
```
Generate {codeLanguage} code for this UI design:
[Image: <COS_URL>]

Options:
- Language: {html|vue|react}
- Include comments: {true|false}
- Responsive: {true|false}
- Accessibility: {true|false}
```

### Error Handling Strategy

| Error Scenario | Handling |
|----------------|----------|
| Invalid COS URL | Validate early, return clear error |
| COS URL not accessible | Retry 3x, then fail with guidance |
| Vision API timeout | Extend timeout to 60s, log warning |
| Vision API quota exceeded | Return quota error, suggest upgrade |
| Invalid generated code | Log warning, return code anyway (user can edit) |
| Network failure | Retry with exponential backoff |

---

## Security Considerations

### API Key Management
- Store Qwen API key in environment variables (never in code)
- Use Spring's `@Value` injection for configuration
- Rotate keys regularly
- Monitor quota usage

### COS URL Validation
- Verify URL format (http/https only)
- Check URL domain (must be from configured COS bucket)
- Prevent SSRF attacks (no localhost, internal IPs)
- Log all URLs for audit trail

### Generated Code Safety
- Do NOT execute generated code on server
- Return code as plain text to frontend
- Frontend renders in sandboxed iframe (if previewing)
- Warn users to review code before using in production

---

## Future Enhancements

After this change is deployed, we can consider:

1. **Multi-Image Support**: Analyze multiple screenshots for complete website
2. **Style Transfer**: Apply design system/theme to generated code
3. **Component Library Integration**: Generate code using Ant Design Vue/Element Plus
4. **Code Refinement**: Allow users to request modifications via chat
5. **Version History**: Track code generation iterations
6. **Quality Scoring**: Rate generated code quality automatically

---

## Conclusion

This change fixes the fundamental missing piece: **actual AI integration in the image-to-code service**. 

By implementing `QwenVLCodeGenerationProvider` with URL-based image input, we:

1. ✅ Enable real code generation (currently only mock data)
2. ✅ Fix the file:// URI problem (use COS URLs directly)
3. ✅ Align with cloud API requirements (URLs, not streams)
4. ✅ Reuse proven architecture from main app
5. ✅ Deliver value to users (working image-to-code feature)

The implementation is straightforward, low-risk, and unblocks a key product feature.
