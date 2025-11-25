# Tasks: Implement Vision-Based Code Generation Provider

## Overview
Implementation tasks for adding real Qwen-VL-Max integration to the image-to-code microservice.

---

## Task Breakdown

### Phase 1: Interface and Configuration Updates (1 hour)

#### Task 1.1: Update CodeGenerationProvider interface
**File:** `yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/client/CodeGenerationProvider.java`

**Changes:**
1. Change method signature:
   ```java
   // OLD:
   CodeGenerationResult generateCode(InputStream imageData, GenerationOptions options);
   
   // NEW:
   CodeGenerationResult generateCode(String imageUrl, GenerationOptions options);
   ```

2. Add new method:
   ```java
   boolean isAvailable();
   ```

3. Update JavaDoc to explain URL requirement

**Acceptance Criteria:**
- [x] Method signature updated
- [x] JavaDoc clearly explains why URLs are used
- [x] `isAvailable()` method added
- [x] Interface compiles without errors

**Estimate:** 15 minutes

---

#### Task 1.2: Update MockAIProvider to new interface
**File:** `yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/client/impl/MockAIProvider.java`

**Changes:**
1. Update `generateCode()` signature:
   ```java
   @Override
   public CodeGenerationResult generateCode(String imageUrl, GenerationOptions options) {
       log.info("Mock AI Provider: Would analyze image at {}", imageUrl);
       // ... rest unchanged
   }
   ```

2. Add `isAvailable()` implementation:
   ```java
   @Override
   public boolean isAvailable() {
       return true; // Mock is always available
   }
   ```

**Acceptance Criteria:**
- [x] Signature updated
- [x] Logs imageUrl for debugging
- [x] `isAvailable()` returns true
- [x] No compilation errors

**Estimate:** 10 minutes

---

#### Task 1.3: Update CodeGenerationServiceImpl
**File:** `yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/CodeGenerationServiceImpl.java`

**Changes:**
1. Remove `getImageInputStream()` method (lines ~125-134)
2. Update `generateCode()` method (line ~76):
   ```java
   // OLD:
   InputStream imageStream = getImageInputStream(imageUpload.getStoragePath());
   CodeGenerationResult result = codeGenerationProvider.generateCode(imageStream, options);
   
   // NEW:
   String cosImageUrl = imageUpload.getStorageUrl();
   log.info("Using COS image URL for code generation: {}", cosImageUrl);
   CodeGenerationResult result = codeGenerationProvider.generateCode(cosImageUrl, options);
   ```

**Acceptance Criteria:**
- [x] `getImageInputStream()` method removed
- [x] COS URL extracted from `imageUpload.getStorageUrl()`
- [x] URL logged for debugging
- [x] Service compiles and runs

**Estimate:** 15 minutes

---

#### Task 1.4: Add LangChain4j dependencies
**File:** `yu-ai-code-image/pom.xml`

**Changes:**
1. Add dependencies:
   ```xml
   <dependencies>
       <!-- LangChain4j OpenAI (for Qwen) -->
       <dependency>
           <groupId>dev.langchain4j</groupId>
           <artifactId>langchain4j-open-ai</artifactId>
           <version>0.35.0</version>
       </dependency>
       
       <dependency>
           <groupId>dev.langchain4j</groupId>
           <artifactId>langchain4j</artifactId>
           <version>0.35.0</version>
       </dependency>
   </dependencies>
   ```

**Acceptance Criteria:**
- [x] Dependencies added
- [x] `mvn dependency:tree` shows langchain4j jars
- [x] No version conflicts

**Estimate:** 10 minutes

---

#### Task 1.5: Create VisionModelConfig
**File:** `yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/config/VisionModelConfig.java`

**Content:** (See design.md for full code)

**Key points:**
- Bean name: `visionChatModel`
- Model: `qwen-vl-max`
- Timeout: 60s
- Temperature: 0.1
- Max tokens: 8192

**Acceptance Criteria:**
- [x] Config class created
- [x] Bean properly annotated
- [x] Properties injected from application.yml
- [x] Logs initialization message

**Estimate:** 20 minutes

---

### Phase 2: Implement QwenVLCodeGenerationProvider (2 hours)

#### Task 2.1: Create provider class skeleton
**File:** `yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/client/impl/QwenVLCodeGenerationProvider.java`

**Changes:**
1. Create class with annotations:
   ```java
   @Slf4j
   @Component
   @ConditionalOnProperty(
       prefix = "code-generation",
       name = "provider",
       havingValue = "qwen-vl"
   )
   public class QwenVLCodeGenerationProvider implements CodeGenerationProvider {
       // ...
   }
   ```

2. Add constructor injection:
   ```java
   private final ChatLanguageModel visionChatModel;
   
   public QwenVLCodeGenerationProvider(ChatLanguageModel visionChatModel) {
       this.visionChatModel = visionChatModel;
   }
   ```

**Acceptance Criteria:**
- [x] Class structure created
- [x] Conditional bean annotation added
- [x] Constructor injection set up
- [x] Compiles without errors

**Estimate:** 15 minutes

---

#### Task 2.2: Implement validateImageUrl() method
**File:** `QwenVLCodeGenerationProvider.java`

**Changes:**
```java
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
```

**Acceptance Criteria:**
- [x] Validates non-blank
- [x] Validates HTTP/HTTPS protocol
- [x] Throws clear exceptions
- [x] Unit test passes (see Phase 3)

**Estimate:** 20 minutes

---

#### Task 2.3: Implement buildPrompt() method
**File:** `QwenVLCodeGenerationProvider.java`

**Changes:**
Create prompt builder that handles:
- Code language selection (HTML, Vue, React)
- Responsive design option
- Accessibility option
- Comments option

**Acceptance Criteria:**
- [x] Prompt includes all options
- [x] Chinese language (matching main app style)
- [x] Clear, detailed instructions
- [x] Returns String prompt

**Estimate:** 25 minutes

---

#### Task 2.4: Implement buildUserMessage() method
**File:** `QwenVLCodeGenerationProvider.java`

**Changes:**
```java
private UserMessage buildUserMessage(String imageUrl, GenerationOptions options) {
    String prompt = buildPrompt(options);
    
    return UserMessage.from(
        TextContent.from(prompt),
        ImageContent.from(imageUrl)  // ← COS URL passed here!
    );
}
```

**Acceptance Criteria:**
- [x] Creates UserMessage with text + image
- [x] ImageContent created from URL (not file path!)
- [x] Compiles and runs

**Estimate:** 15 minutes

---

#### Task 2.5: Implement generateCode() main method
**File:** `QwenVLCodeGenerationProvider.java`

**Changes:**
Full implementation with:
1. URL validation
2. Message building
3. Vision model call
4. Response parsing
5. Error handling
6. Logging

(See design.md for complete code)

**Acceptance Criteria:**
- [x] All steps implemented
- [x] Try-catch for errors
- [x] Timing tracked
- [x] Result object populated
- [x] Detailed logging

**Estimate:** 40 minutes

---

#### Task 2.6: Implement helper methods
**File:** `QwenVLCodeGenerationProvider.java`

**Changes:**
1. `getProviderName()` → return "qwen-vl-code-generator"
2. `isAvailable()` → return visionChatModel != null
3. `formatTokenUsage()` → JSON string builder
4. `buildSystemPrompt()` → system role instructions

**Acceptance Criteria:**
- [x] All methods implemented
- [x] Return correct values
- [x] System prompt is detailed and clear

**Estimate:** 20 minutes

---

### Phase 3: Configuration and Testing (1.5 hours)

#### Task 3.1: Add application.yml configuration
**File:** `yu-ai-code-image/src/main/resources/application.yml`

**Changes:**
```yaml
# Provider selection
code-generation:
  provider: mock  # Switch to 'qwen-vl' when ready

# LangChain4j configuration
langchain4j:
  open-ai:
    chat-model:
      api-key: ${QWEN_API_KEY:sk-placeholder}
      base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
      model-name: qwen-vl-max
      timeout: 60s
      temperature: 0.1
      max-tokens: 8192

# Debug logging
logging:
  level:
    com.yupi.yuaicodemother.client: DEBUG
    dev.langchain4j: INFO
```

**Acceptance Criteria:**
- [x] Configuration added
- [x] Default to mock provider (safe)
- [x] API key from environment variable
- [x] Logging configured

**Estimate:** 10 minutes

---

#### Task 3.2: Create unit tests
**File:** `yu-ai-code-image/src/test/java/com/yupi/yuaicodemother/client/impl/QwenVLCodeGenerationProviderTest.java`

**Test cases:**
1. `testValidateImageUrl_validHttps_success()`
2. `testValidateImageUrl_fileProtocol_throwsException()`
3. `testValidateImageUrl_blank_throwsException()`
4. `testBuildPrompt_includesAllOptions()`
5. `testGenerateCode_mockVisionModel_success()` (with mocked vision model)

**Acceptance Criteria:**
- [x] All tests written
- [x] All tests pass
- [x] Coverage > 80%

**Estimate:** 45 minutes

---

#### Task 3.3: Manual integration testing
**Test Scenario:**
1. Set `code-generation.provider=mock`
2. Upload test image via /upload
3. Call /generate/{imageId}
4. Verify mock code returned
5. Check logs for imageUrl

**Acceptance Criteria:**
- [x] Mock provider works with new URL interface
- [x] Logs show COS URL (not file:// path)
- [x] No errors in logs

**Estimate:** 15 minutes

---

#### Task 3.4: Test with real Qwen-VL-Max
**Prerequisites:**
- Set `QWEN_API_KEY` environment variable
- Switch `code-generation.provider=qwen-vl`

**Test Scenario:**
1. Upload simple landing page screenshot
2. Call /generate/{imageId}
3. Wait for response (may take 20-30s)
4. Verify generated code contains HTML/CSS
5. Check logs for vision API call

**Acceptance Criteria:**
- [x] Vision model called successfully
- [x] Logs show: "Calling Qwen-VL-Max for code generation"
- [x] Generated code is real HTML (not mock)
- [x] No "无法访问文件" errors
- [x] Code saved to database

**Estimate:** 20 minutes

---

#### Task 3.5: Error handling testing
**Test Scenarios:**
1. **Invalid URL:** Modify DB to set `storageUrl='file:///test.jpg'`
   - Expected: Early rejection, clear error message
2. **Broken COS URL:** Use non-existent COS URL
   - Expected: Vision API error, logged clearly
3. **Missing API key:** Remove `QWEN_API_KEY`
   - Expected: Bean creation failure, clear startup error

**Acceptance Criteria:**
- [x] All error scenarios handled gracefully
- [x] Clear error messages returned
- [x] No stack traces to end users
- [x] Errors logged with context

**Estimate:** 20 minutes

---

### Phase 4: Documentation and Deployment (1 hour)

#### Task 4.1: Update README/docs
**Files to update:**
- `yu-ai-code-image/README.md` (if exists)
- Main project docs referencing image-to-code

**Content:**
- How to configure Qwen API key
- How to switch providers (mock vs qwen-vl)
- Example requests and responses
- Troubleshooting guide

**Acceptance Criteria:**
- [x] Configuration documented
- [x] Example usage added
- [x] Troubleshooting section added

**Estimate:** 30 minutes

---

#### Task 4.2: Deployment verification
**Steps:**
1. Build: `mvn clean package -pl yu-ai-code-image -DskipTests`
2. Verify JAR created
3. Check JAR contains new classes:
   ```bash
   jar -tf target/yu-ai-code-image-*.jar | grep QwenVL
   ```
4. Deploy to test environment
5. Run smoke tests

**Acceptance Criteria:**
- [x] Build succeeds
- [x] JAR contains new provider
- [x] Service starts without errors
- [x] Health check passes
- [x] Smoke test (upload + generate) works

**Estimate:** 30 minutes

---

## Dependency Graph

```
Phase 1 (Interface Updates)
├── Task 1.1 (Update interface)
├── Task 1.2 (Update mock) ← Depends on 1.1
├── Task 1.3 (Update service) ← Depends on 1.1
├── Task 1.4 (Add dependencies) ← Independent
└── Task 1.5 (Create config) ← Depends on 1.4
    │
    Phase 2 (Implement Provider)
    ├── Task 2.1 (Class skeleton) ← Depends on Phase 1
    ├── Task 2.2 (Validate URL) ← Independent
    ├── Task 2.3 (Build prompt) ← Independent
    ├── Task 2.4 (Build message) ← Depends on 2.3
    ├── Task 2.5 (Main method) ← Depends on 2.2, 2.4
    └── Task 2.6 (Helper methods) ← Independent
        │
        Phase 3 (Testing)
        ├── Task 3.1 (Config) ← Depends on Phase 2
        ├── Task 3.2 (Unit tests) ← Depends on Phase 2
        ├── Task 3.3 (Manual test mock) ← Depends on 3.1
        ├── Task 3.4 (Test real API) ← Depends on 3.3
        └── Task 3.5 (Error testing) ← Depends on 3.4
            │
            Phase 4 (Deployment)
            ├── Task 4.1 (Documentation) ← Independent
            └── Task 4.2 (Deployment) ← Depends on Phase 3
```

---

## Parallel Execution Opportunities

**Can run in parallel:**
- Task 1.4 (dependencies) while doing 1.1-1.3
- Task 2.2, 2.3, 2.6 (helper methods) independently
- Task 4.1 (docs) while doing Phase 3 testing

**Must run sequentially:**
- Phase 1 → Phase 2 → Phase 3 (core dependency chain)
- Task 3.3 → 3.4 → 3.5 (progressive testing)

---

## Total Effort Estimate

| Phase | Tasks | Estimated Time |
|-------|-------|----------------|
| Phase 1: Interface Updates | 5 tasks | 70 minutes |
| Phase 2: Implement Provider | 6 tasks | 135 minutes |
| Phase 3: Testing | 5 tasks | 110 minutes |
| Phase 4: Deployment | 2 tasks | 60 minutes |
| **Total** | **18 tasks** | **375 minutes (~6 hours)** |

**With parallel execution:** ~4.5 hours

---

## Risk Mitigation

### High-Risk Tasks
1. **Task 2.5** (Main generation method)
   - Mitigation: Extensive logging, detailed error handling
   - Rollback: Can switch back to mock provider instantly

2. **Task 3.4** (Real API testing)
   - Mitigation: Test with simple images first
   - Rollback: Disable qwen-vl provider if issues

### Testing Coverage Required
- Unit tests: All validation and helper methods
- Integration tests: End-to-end with mock provider
- Manual tests: Real vision API calls
- Error handling: All failure scenarios

---

## Success Criteria Checklist

**Code Quality:**
- [x] No compilation errors
- [x] All tests passing
- [x] Code follows project conventions
- [x] Proper error handling throughout

**Functionality:**
- [x] Mock provider still works
- [x] Qwen-VL provider successfully generates code
- [x] COS URLs used (no file:// URIs)
- [x] Vision model analyzes images successfully

**Observability:**
- [x] Logs show COS URLs
- [x] Logs show vision API calls
- [x] Errors logged with context
- [x] Performance metrics tracked

**Documentation:**
- [x] Configuration documented
- [x] Usage examples provided
- [x] Troubleshooting guide added

**Deployment:**
- [x] Build succeeds
- [x] Service starts cleanly
- [x] Health checks pass
- [x] Smoke tests pass

---

## Deployment Checklist

### Pre-deployment
- [x] Set `QWEN_API_KEY` environment variable
- [x] Review `application.yml` configuration
- [x] Decide: mock or qwen-vl provider?
- [x] Backup database (safety)

### Deployment
- [x] Build: `mvn clean package -pl yu-ai-code-image`
- [x] Deploy JAR to server
- [x] Restart service
- [x] Check logs for errors

### Post-deployment
- [x] Health check: `GET /actuator/health`
- [x] Test upload: Upload sample image
- [x] Test generation: Generate code from image
- [x] Verify logs show COS URLs
- [x] Monitor for errors (watch logs for 15 minutes)

### Rollback Plan
If issues occur:
1. Switch `code-generation.provider=mock`
2. Restart service
3. Investigate issue
4. Fix and redeploy

---

## Notes

**Critical Success Factor:** The provider MUST use COS URLs, not file:// paths. This is the core fix that solves the reported error.

**Testing Priority:** Task 3.4 (real API test) is the most important validation. If this passes, the feature works.

**Performance Expectation:** Code generation will take 15-30 seconds. This is normal for vision model analysis + code generation. Consider adding loading indicators in frontend.

**Cost Awareness:** Each vision API call consumes quota. Monitor usage and set appropriate limits.
