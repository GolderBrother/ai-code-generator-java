# Spec: Vision Model Integration

## MODIFIED Requirements

### Requirement: Image URLs must be sent to vision model in structured format

**Priority**: CRITICAL  
**Status**: Modified from plain text URL to ImageContent format

The system MUST send image URLs to Qwen VL vision model using LangChain4j's `ImageContent` format within a structured `UserMessage`, not as plain text within a prompt string.

#### Scenario: Single image analysis with correct API format

**Given** a user has uploaded an image to COS with URL "https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/123/test.png"  
**And** the image record exists in database with ID 1  
**When** the system analyzes the image  
**Then** `ImageAnalysisServiceImpl` should construct a `UserMessage` with:
  - One `TextContent` containing the analysis prompt
  - One `ImageContent` containing the image URL  
**And** `VisionAnalysisService.analyzeImage()` should be called with the `UserMessage`  
**And** LangChain4j should serialize it to JSON format:
```json
{
  "model": "qwen3-vl-plus",
  "messages": [{
    "role": "user",
    "content": [
      {
        "type": "text",
        "text": "请详细分析以下网页设计图片..."
      },
      {
        "type": "image_url",
        "image_url": {
          "url": "https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/123/test.png"
        }
      }
    ]
  }]
}
```
**And** Qwen VL API should successfully download and analyze the image  
**And** the response should contain actual design analysis, NOT "无法访问图片"

**Acceptance Criteria**:
- `content` field is an array, not a plain string
- Image URL is in `image_url` type content
- API returns meaningful image analysis
- No "cannot access image" errors

#### Scenario: Multiple images analysis with structured format

**Given** a user has uploaded 3 images with IDs [1, 2, 3]  
**And** all images have valid HTTPS URLs from COS  
**When** the system analyzes these images  
**Then** `ImageAnalysisServiceImpl` should construct a `UserMessage` with:
  - One `TextContent` for the prompt
  - Three `ImageContent` objects, one per image  
**And** the serialized API request should have a `content` array with 4 elements  
**And** Qwen VL should receive and process all 3 images  
**And** the analysis result should reference all 3 images

**Acceptance Criteria**:
- Content array size = 1 (text) + N (images)
- Each image has separate `image_url` content entry
- All images successfully analyzed in single API call
- Analysis covers content from all images

#### Scenario: Relative URL conversion before ImageContent creation

**Given** an image stored in database with relative URL "/images/350013976714928128/test.png"  
**And** `app.base-url` is configured as "https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com"  
**When** the system prepares the image for analysis  
**Then** `ImageAnalysisServiceImpl` should convert the relative URL to absolute:  
  "https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/350013976714928128/test.png"  
**And** create `ImageContent` with the absolute URL  
**And** log the URL conversion  
**And** the final API request should contain the absolute HTTPS URL

**Acceptance Criteria**:
- Relative paths (starting with "/") are detected
- Conversion uses configured base URL
- Result is a valid HTTPS URL
- URL validation passes before ImageContent creation

#### Scenario: Invalid URL format rejected before API call

**Given** an image record with URL "file:///local/image.jpg"  
**When** the system attempts to analyze the image  
**Then** `ImageAnalysisServiceImpl` should detect the invalid protocol  
**And** throw `ImageProcessingException.invalidUrl("图片URL必须是完整的HTTP/HTTPS地址: file:///local/image.jpg")`  
**And** NOT call the vision model API  
**And** the error should propagate to frontend via SSE  
**And** user should see "图片URL必须是完整的HTTP/HTTPS地址" error

**Acceptance Criteria**:
- file:// protocol rejected
- ftp:// protocol rejected
- Only http:// and https:// allowed
- Error thrown before UserMessage construction
- No wasted API calls

---

### Requirement: VisionAnalysisService interface must accept UserMessage parameter

**Priority**: HIGH  
**Status**: Modified from String prompt to UserMessage parameter

The `VisionAnalysisService` interface MUST accept a `UserMessage` parameter containing structured multimodal content, replacing the previous `String prompt` parameter.

#### Scenario: Interface accepts UserMessage with @V annotation

**Given** `VisionAnalysisService` interface is defined  
**When** the service is invoked via LangChain4j AiServices proxy  
**Then** the `analyzeImage` method signature should be:
```java
String analyzeImage(@V("userMessage") UserMessage userMessage);
```
**And** the `@UserMessage` annotation should be removed (only for String params)  
**And** the `@V` annotation should name the parameter "userMessage"  
**And** LangChain4j should serialize the `UserMessage` to API request format  
**And** the method should return the analysis result as String

**Acceptance Criteria**:
- Parameter type is `dev.langchain4j.data.message.UserMessage`
- `@V("userMessage")` annotation present
- No `@UserMessage` annotation (removed)
- Method compiles and LangChain4j proxy works
- Returns String analysis result

#### Scenario: UserMessage contains mixed text and image content

**Given** a `UserMessage` is constructed with:
  - `TextContent.from("Analyze this design")`
  - `ImageContent.from("https://example.com/design.png")`  
**When** `visionAnalysisService.analyzeImage(userMessage)` is called  
**Then** LangChain4j should serialize it to:
```json
{
  "content": [
    {"type": "text", "text": "Analyze this design"},
    {"type": "image_url", "image_url": {"url": "https://example.com/design.png"}}
  ]
}
```
**And** send HTTP POST to Qwen VL API endpoint  
**And** receive and return the analysis result

**Acceptance Criteria**:
- Both text and image content preserved
- Correct JSON structure generated
- API call succeeds
- Result returned to caller

---

## REMOVED Requirements

### Requirement: Image URLs must be concatenated into text prompt (DEPRECATED)

**Priority**: N/A  
**Status**: Removed - causes vision model to fail

~~Image URLs should be appended to the text prompt as plain strings.~~ This requirement is removed because it violates Qwen VL API specifications and causes image analysis failures.

**Rationale for Removal**:
- **API specification violation**: Qwen VL requires structured `content` array format, not plain text
- **Breaks vision functionality**: Model returns "无法访问图片" errors with plain text URLs
- **Not portable**: Won't work with other OpenAI-compatible vision models
- **No semantic differentiation**: Model cannot distinguish between text mentioning a URL and actual image input

**Previous Implementation** (ImageAnalysisServiceImpl.java:103-148):
```java
// DEPRECATED: Plain text URL concatenation
StringBuilder promptBuilder = new StringBuilder();
promptBuilder.append(ANALYSIS_PROMPT);
promptBuilder.append("\n\n请分析以下图片：\n\n");

for (AppImage image : images) {
    String imageUrl = image.getImageUrl();
    promptBuilder.append(String.format("图片 %d：%s\n", i + 1, imageUrl));
}

String prompt = promptBuilder.toString();
String result = visionAnalysisService.analyzeImage(prompt);  // ❌ String parameter
```

**Migration Path**:
1. Replace `StringBuilder` with `List<Content>`
2. Use `TextContent.from()` for text prompts
3. Use `ImageContent.from(url)` for each image URL
4. Construct `UserMessage.from(contents)`
5. Update `VisionAnalysisService` interface to accept `UserMessage`
6. Remove all `StringBuilder` concatenation logic

**Evidence of Failure**:
From `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/image-to-code.log`:
```json
{
  "choices": [{
    "message": {
      "content": "由于当前环境无法直接访问或加载外部图片（如：https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/...），我无法对您提供的图片进行视觉分析。"
    }
  }]
}
```

---

## ADDED Requirements

### Requirement: LangChain4j version must support ImageContent

**Priority**: HIGH  
**Status**: New dependency requirement

The project MUST use LangChain4j version >= 0.26.0 to ensure `ImageContent` and multimodal message support.

#### Scenario: LangChain4j version validation

**Given** the project uses LangChain4j for AI integration  
**When** `pom.xml` is inspected  
**Then** `langchain4j-open-ai` dependency version should be >= 0.26.0  
**And** the version should support `dev.langchain4j.data.message.ImageContent` class  
**And** the version should support `dev.langchain4j.data.message.TextContent` class  
**And** the version should support `UserMessage.from(List<Content>)` constructor  
**And** compilation should succeed with these classes imported

**Acceptance Criteria**:
- `langchain4j-open-ai` version >= 0.26.0 (preferably >= 0.35.0)
- Can import `ImageContent`, `TextContent`, `UserMessage`
- No compilation errors
- Maven build succeeds

#### Scenario: Upgrade LangChain4j if version too old

**Given** current `langchain4j-open-ai` version is < 0.26.0  
**When** attempting to import `ImageContent`  
**Then** compilation should fail with "cannot find symbol" error  
**And** developer should upgrade `pom.xml`:
```xml
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-open-ai</artifactId>
    <version>0.35.0</version>
</dependency>
```
**And** run `mvn clean install`  
**And** verify imports work  
**And** run all tests to ensure compatibility

**Acceptance Criteria**:
- Version upgraded to 0.35.0 or newer
- All tests pass after upgrade
- No breaking changes in other AI integrations
- Vision model integration works

---

### Requirement: Image analysis logs must include content count

**Priority**: MEDIUM  
**Status**: New requirement for observability

Image analysis logs MUST include the count of content items (text + images) in the UserMessage to facilitate debugging and monitoring.

#### Scenario: Log content count when analyzing images

**Given** a user uploads 2 images for analysis  
**When** `ImageAnalysisServiceImpl.analyzeImages()` is called  
**Then** the log should include:
```
INFO ImageAnalysisServiceImpl - 调用视觉模型分析图片，imageIds=[1, 2], imageCount=2, contentCount=3
```
**And** `contentCount=3` indicates 1 TextContent + 2 ImageContent  
**And** if there are user descriptions, contentCount should increase accordingly  
**And** the log should be at INFO level for successful analysis

**Acceptance Criteria**:
- Log includes `contentCount` parameter
- Count accurately reflects List<Content>.size()
- Log appears before API call
- INFO level for normal operation

#### Scenario: Log analysis duration for performance monitoring

**Given** image analysis completes successfully  
**When** the analysis result is returned  
**Then** the log should include:
```
INFO ImageAnalysisServiceImpl - 图片分析完成: imageIds=[1, 2], duration=5234ms, resultLength=1024
```
**And** `duration` is measured from API call start to response received  
**And** `resultLength` is the character count of analysis result  
**And** duration should help identify slow API calls (e.g., > 10 seconds)

**Acceptance Criteria**:
- Duration measured in milliseconds
- Logged at INFO level
- Includes imageIds, duration, resultLength
- Helps identify performance issues

---

## Cross-References

**Related Capabilities**:
- `image-upload-flow` - Image upload to COS with Content-Disposition headers
- `image-to-code-generation` - Complete flow from image to generated code
- `vision-model-integration` - This spec (vision model API integration)

**Dependencies**:
- LangChain4j >= 0.26.0 for `ImageContent` support ⏳ **TO BE VERIFIED**
- Qwen VL API compatible with OpenAI Vision format ✅ **CONFIRMED**
- COS images must be publicly accessible (200 OK response) ✅ **VERIFIED** (curl test passed)
- Content-Disposition: inline set on COS uploads ✅ **IMPLEMENTED**

**Impacted Components**:
- `VisionAnalysisService.java` - **MUST MODIFY** interface signature
- `ImageAnalysisServiceImpl.java` - **MUST MODIFY** message construction logic
- `VisionChatModelConfig.java` - **VERIFY** no changes needed (OpenAiChatModel already supports multimodal)

**Related Issues**:
- User reported: "由于当前环境无法直接访问或加载外部图片...我无法对您提供的图片进行视觉分析"
- Root cause: Plain text URL format instead of `image_url` content type
- Symptom: API returns generic response instead of image analysis

**Testing Requirements**:
- Unit tests for `UserMessage` construction ⏳ **TO BE ADDED**
- Integration tests with real Qwen VL API ⏳ **TO BE ADDED**
- End-to-end tests from image upload to code generation ⏳ **TO BE PERFORMED**

**Documentation Updates**:
- `/docs/图片转代码功能架构设计文档.md` section 4.2 needs update with ImageContent usage
- Add FAQ: "Why can't I just put the URL in text?" → Explain API format requirements

---

## Performance Considerations

**Message Construction Overhead**:
- Creating `List<Content>` + `ImageContent` objects: < 1ms per image
- Negligible compared to 5-30s API call duration
- No performance impact vs. old StringBuilder approach

**API Request Size**:
- Plain text URL format: ~200 bytes per image
- Structured ImageContent format: ~250 bytes per image
- Increase: ~50 bytes per image (negligible)
- Max 10 images: ~500 bytes total increase (acceptable)

**Network Efficiency**:
- URL-based approach (not Base64): ✅ Efficient
- Qwen VL downloads images directly from COS
- No need to proxy through our backend
- Bandwidth savings vs. Base64: ~73% (2MB image → 500 bytes URL)

---

## Security Considerations

**URL Validation**:
- MUST reject non-HTTP/HTTPS protocols (file://, ftp://, etc.)
- MUST validate URL format before creating ImageContent
- SHOULD NOT log complete URLs with sensitive query parameters (e.g., signatures)
- Example secure logging:
  ```java
  String imagePath = extractPathFromUrl(imageUrl);  // "/images/123/test.png"
  log.info("Adding image to analysis: {}", imagePath);
  ```

**API Key Protection**:
- VisionChatModelConfig loads API key from `application.yml`
- Never log API keys (LangChain4j handles this in `logRequests` mode)
- Ensure `logRequests=false` in production unless debugging

**COS Access Control**:
- Images must be publicly readable for Qwen VL to download
- OR use pre-signed URLs with expiration (future enhancement)
- Current approach: public-read bucket + inline Content-Disposition

---

## Future Enhancements

**Short-term (1-2 weeks)**:
1. Add retry logic for transient network errors (exponential backoff)
2. Support image descriptions as additional TextContent per image
3. Add metrics for image analysis success rate and duration

**Long-term (1-3 months)**:
1. Support Base64-encoded images as fallback (for restricted networks)
2. Implement image caching to avoid re-analyzing same images
3. Support batch analysis optimization (group similar images)
4. Add pre-signed URL support for enhanced COS security

---

**Last Updated**: 2025-11-23  
**Document Version**: 1.0  
**Change ID**: fix-vision-model-image-format
