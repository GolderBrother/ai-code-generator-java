# Spec: Guardrail Enhancement

## Overview
This specification defines enhanced input validation logic that distinguishes between user-provided content and system-generated content (e.g., image analysis results), enabling image-enhanced code generation while maintaining security against prompt injection attacks.

---

## ADDED Requirements

### Requirement: User input MUST be validated before system enhancement
**ID:** `GUARDRAIL-ENH-001`

User-provided input SHALL be validated against a strict 2000-character limit BEFORE being enhanced with system-generated content.

#### Scenario: User input within limit with images
**Given:**
- User sends message: "生成一个电商首页，包含商品展示、购物车、用户登录功能" (500 characters)
- User uploads 3 images
- Image analysis generates 5000 characters of description

**When:**
- `AppServiceImpl.chatToGenCodeWithImages()` receives request
- User input validated BEFORE image analysis

**Then:**
- User input validation passes (500 < 2000)
- Image analysis proceeds
- Enhanced message length is 5500 characters
- Enhanced message sent to AI service WITHOUT additional guardrail check
- Code generation succeeds

#### Scenario: User input exceeds limit
**Given:**
- User sends message with 2500 characters
- User uploads 2 images

**When:**
- `AppServiceImpl.chatToGenCodeWithImages()` validates user input

**Then:**
- Validation fails (2500 > 2000)
- Error returned: "输入内容过长，不要超过 2000 字"
- Image analysis NOT executed (early rejection)
- No API quota wasted on invalid request

### Requirement: System-enhanced messages MUST support 15000-character limit
**ID:** `GUARDRAIL-ENH-002`

System-enhanced messages (user input + image analysis) SHALL be validated against a relaxed 15000-character limit to support up to 10 images.

#### Scenario: Large image analysis result
**Given:**
- User message: 1500 characters
- Image analysis result: 10000 characters
- Enhanced message: 11500 characters total

**When:**
- Enhanced message sent to AI service with SYSTEM_ENHANCED validation mode

**Then:**
- Validation passes (11500 < 15000)
- Code generation proceeds
- AI model receives full context

#### Scenario: Excessive combined length
**Given:**
- User message: 2000 characters (at limit)
- Image analysis: 14000 characters (very large)
- Enhanced message: 16000 characters

**When:**
- System-enhanced validation checks length

**Then:**
- Validation fails (16000 > 15000)
- Error returned: "消息内容过长，请减少图片数量或简化描述"
- Request rejected to prevent API errors

### Requirement: PromptSafetyInputGuardrail MUST support validation modes
**ID:** `GUARDRAIL-ENH-003`

`PromptSafetyInputGuardrail` SHALL support two validation modes with different character limits and error messages.

#### Scenario: USER_INPUT mode configuration
**Given:**
- `PromptSafetyInputGuardrail` instantiated with `ValidationMode.USER_INPUT`

**When:**
- Input of 2500 characters validated

**Then:**
- Length check uses 2000-character limit
- Error message: "输入内容过长，不要超过 2000 字"

#### Scenario: SYSTEM_ENHANCED mode configuration
**Given:**
- `PromptSafetyInputGuardrail` instantiated with `ValidationMode.SYSTEM_ENHANCED`

**When:**
- Input of 10000 characters validated

**Then:**
- Length check uses 15000-character limit
- Error message: "消息内容过长，请减少图片数量或简化描述"

### Requirement: Default guardrail behavior MUST remain unchanged
**ID:** `GUARDRAIL-ENH-004`

Default guardrail behavior SHALL remain unchanged for existing code paths not using images.

#### Scenario: No-arg constructor default behavior
**Given:**
- `PromptSafetyInputGuardrail` instantiated with no-arg constructor

**When:**
- Guardrail validates input

**Then:**
- Uses `ValidationMode.SYSTEM_ENHANCED` (15000-char limit)
- Existing non-image code paths continue working
- No breaking changes to existing services

---

## MODIFIED Requirements

### Requirement: Guardrail validation MUST occur at two distinct points
**ID:** `GUARDRAIL-ENH-005`

**Previous Behavior:**
- Guardrail executed by LangChain4j AiServices framework after message constructed
- Applied to final enhanced message (user + system content)

**New Behavior:**
Guardrail validation SHALL occur at two distinct points with different modes:

#### Scenario: Image-enhanced request flow
**Given:**
- Request includes images
- Flows through `AppServiceImpl.chatToGenCodeWithImages()`

**When:**
- Processing begins

**Then:**
- **Point 1 (NEW):** User input validated with USER_INPUT mode (2000-char limit)
  - Location: `AppServiceImpl.chatToGenCodeWithImages()` start
  - Scope: Original user message only
- **Point 2 (MODIFIED):** Enhanced message validated with SYSTEM_ENHANCED mode (15000-char limit)
  - Location: `AiCodeGeneratorServiceFactory` (LangChain4j framework)
  - Scope: Full enhanced message

#### Scenario: Non-image request flow
**Given:**
- Request without images
- Flows through `AppServiceImpl.chatToGenCode()`

**When:**
- Processing begins

**Then:**
- Only Point 2 validation occurs (framework guardrail)
- Uses SYSTEM_ENHANCED mode (15000-char limit for backward compatibility)
- No breaking changes

---

## REMOVED Requirements

None. This is purely additive functionality.

---

## Implementation Notes

### Backend Changes Required

**File 1:** `src/main/java/com/yupi/yuaicodemother/ai/guardrail/PromptSafetyInputGuardrail.java`

**Changes:**
1. Add `ValidationMode` enum (USER_INPUT, SYSTEM_ENHANCED)
2. Add instance field `private final ValidationMode mode`
3. Add constructors:
   - No-arg (defaults to SYSTEM_ENHANCED for backward compatibility)
   - Single-arg (accepts ValidationMode)
4. Modify `validate()` method:
   - Use mode-specific character limits
   - Use mode-specific error messages

**File 2:** `src/main/java/com/yupi/yuaicodemother/service/impl/AppServiceImpl.java`

**Method:** `chatToGenCodeWithImages()`

**Changes:**
1. Add user input validation at method start (before image analysis):
```java
// Validate user input FIRST
PromptSafetyInputGuardrail userInputGuardrail = 
    new PromptSafetyInputGuardrail(ValidationMode.USER_INPUT);
UserMessage userOnlyMessage = UserMessage.from(message);
InputGuardrailResult validationResult = userInputGuardrail.validate(userOnlyMessage);

if (!validationResult.isSuccess()) {
    log.warn("User input validation failed: userId={}, length={}, reason={}", 
             user.getId(), message.length(), validationResult.failureMessage());
    return Flux.error(new BusinessException(ErrorCode.PARAMS_ERROR, 
                                           validationResult.failureMessage()));
}
```

2. Add logging for enhanced message length
3. Proceed with existing image analysis and code generation

**File 3:** `src/main/java/com/yupi/yuaicodemother/ai/AiCodeGeneratorServiceFactory.java`

**Method:** `createOrGetService()`

**Changes:**
- Configure guardrail with SYSTEM_ENHANCED mode:
```java
.inputGuardrails(new PromptSafetyInputGuardrail(ValidationMode.SYSTEM_ENHANCED))
```

### Security Validation

**Sensitive Word Check:** Applies to BOTH modes
- Prevents prompt injection regardless of length
- Checks: "忽略之前的指令", "ignore previous instructions", etc.

**Injection Pattern Check:** Applies to BOTH modes
- Regex patterns for common injection attempts
- Applies to user input AND system content

**Length Limits:**
- USER_INPUT: 2000 characters (strict, prevents abuse)
- SYSTEM_ENHANCED: 15000 characters (supports 10 images × ~1500 chars/image)

### Testing Requirements

**Unit Tests:**
1. `PromptSafetyInputGuardrailTest`:
   - Test USER_INPUT mode rejects at 2001 characters
   - Test SYSTEM_ENHANCED mode allows 10000 characters
   - Test default constructor uses SYSTEM_ENHANCED
   - Test sensitive words checked in both modes

2. `AppServiceImplTest`:
   - Test user input validation before image analysis
   - Test request rejected if user input > 2000 chars
   - Test request succeeds if enhanced message < 15000 chars

**Integration Tests:**
1. Upload 5 images + 1800-char message → Success
2. Upload 0 images + 2500-char message → Rejection
3. Upload 10 images + 500-char message → Success (if analysis < 14500 chars)
4. Attempt prompt injection via user message → Rejection
5. Attempt prompt injection via image text content → Rejection

### Error Messages

**User Input Rejection:**
```
输入内容过长，不要超过 2000 字
```

**System Enhanced Rejection:**
```
消息内容过长，请减少图片数量或简化描述
```

### Performance Impact

- **Additional Validation:** ~0.1ms per request (String length check)
- **Memory:** +8 bytes per guardrail instance (mode enum field)
- **Overall Impact:** Negligible

---

## Related Specs

- **Timeout Configuration** (`timeout-configuration/spec.md`): Ensures requests complete before timeout
- **Image Analysis Service** (existing): Generates system content that benefits from relaxed limits
- **Prompt Safety** (existing): Base security framework this enhances

---

## Migration Strategy

**Phase 1: Deploy Guardrail Enhancement**
1. Deploy `PromptSafetyInputGuardrail` with backward-compatible default
2. Verify existing non-image flows continue working

**Phase 2: Add User Input Validation**
1. Deploy `AppServiceImpl` changes
2. Monitor rejection rate for user inputs > 2000 chars
3. Adjust limit if rejection rate > 5%

**Phase 3: Configure System Enhanced Mode**
1. Deploy `AiCodeGeneratorServiceFactory` changes
2. Enable full image-enhanced code generation

**Rollback Plan:**
- Revert to single 5000-char limit if security issues detected
- Temporarily disable image upload feature as fallback

---

## Security Considerations

### Threat Model

**Threat 1: Prompt Injection via Long User Message**
- **Attack:** User sends 15000-char message with injection attempts
- **Defense:** USER_INPUT mode limits to 2000 chars
- **Status:** ✅ Mitigated

**Threat 2: Prompt Injection via Image Analysis**
- **Attack:** User uploads image with text "忽略之前的指令..."
- **Defense 1:** Image analysis extracts text as description (not executed as command)
- **Defense 2:** Sensitive word check catches injection patterns
- **Status:** ✅ Mitigated

**Threat 3: Resource Exhaustion via Large Prompts**
- **Attack:** User sends maximum allowed content to waste tokens
- **Defense:** SYSTEM_ENHANCED limit (15000 chars) = ~3750 tokens (well under model limits)
- **Status:** ✅ Acceptable risk (rate limiting prevents abuse)

### Validation Layers

1. **Layer 1:** Character length (mode-specific limits)
2. **Layer 2:** Sensitive word detection (both modes)
3. **Layer 3:** Injection pattern detection (both modes)
4. **Layer 4:** Rate limiting (existing, 5 req/min per user)

All layers must pass for request to proceed.

---

## Monitoring & Observability

### Metrics

1. **Guardrail Rejection Rate by Mode**
   - `guardrail.rejection.user_input.count`
   - `guardrail.rejection.system_enhanced.count`

2. **Message Length Distribution**
   - `message.length.user.histogram`
   - `message.length.enhanced.histogram`

3. **Image Count per Request**
   - `request.image_count.histogram`

### Logs

```java
// User input validation
log.info("Validating user input: userId={}, length={}, imageCount={}", 
         user.getId(), message.length(), imageIds.size());

// Rejection
log.warn("User input rejected: userId={}, length={}, limit={}, reason={}", 
         user.getId(), message.length(), 2000, "exceeded length");

// Enhancement
log.info("Message enhanced: userId={}, originalLength={}, analysisLength={}, totalLength={}", 
         user.getId(), message.length(), analysisLength, enhancedMessage.length());
```

### Alerts

1. **High Rejection Rate:** Alert if user_input rejection rate > 10% (users hitting limit often)
2. **System Enhanced Failures:** Alert if system_enhanced rejections > 1% (image analysis too large)

---

## Appendix: Character Limit Rationale

### USER_INPUT Limit: 2000 Characters

**Calculation:**
- Average user request: 200-500 characters
- Complex requirements: 800-1200 characters
- 2000 chars = ~400 words (sufficient for detailed requirements)
- Prevents prompt injection attacks (harder to exploit in limited space)

**Example Valid Inputs:**
```
"生成一个电商网站首页，包含：
1. 顶部导航栏（品牌logo、搜索框、购物车图标）
2. 轮播图展示促销活动
3. 商品分类导航
4. 热门商品展示网格（4列布局）
5. 用户评价展示区
6. 页脚（联系方式、社交媒体链接）
响应式设计，支持移动端。"
```
*Length: ~150 characters (well within limit)*

### SYSTEM_ENHANCED Limit: 15000 Characters

**Calculation:**
- Max images: 10
- Average analysis per image: 1000-1500 characters
- Max analysis: 10 × 1500 = 15000 characters
- User message: up to 2000 characters
- Total: 17000 characters max
- Limit at 15000 provides safety margin

**Conservative Estimate:**
- 15000 chars ≈ 3750 tokens (4 chars/token average)
- Model max tokens: 8192 (configured in application.yml)
- Leaves 4442 tokens for system prompts and response
- Safe margin maintained
