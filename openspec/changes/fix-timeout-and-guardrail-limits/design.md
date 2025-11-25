# Design: Fix Timeout and Guardrail Limits

## Architecture Overview

This change addresses **two independent but related issues** in the image-enhanced code generation workflow:

1. **Timeout Alignment** (Frontend ↔ Backend coordination)
2. **Guardrail Enhancement** (Input validation logic)

Both issues manifest during the same user flow but require different architectural solutions.

## System Context

### Current Request Flow
```
User → Frontend (Vue)
  ↓ [EventSource SSE]
Frontend → Backend AppController.chatToGenCode()
  ↓ [Step 1: Image Processing]
Backend → ImageAnalysisService.analyzeImages()
  ↓ [Download from COS: 5-15s per image]
  ↓ [Vision Model Analysis: 30-80s]
  ← [Returns analysis text: 4000-5500 chars]
  ↓ [Step 2: Message Enhancement]
Backend → AppService.chatToGenCodeWithImages()
  ↓ [Combines user message + analysis]
  ↓ [Enhanced message: 5000-6000 chars]
  ↓ [Step 3: Guardrail Validation] ❌ FAILS HERE (Issue 2)
Backend → PromptSafetyInputGuardrail.validate()
  ↓ [Rejects if > 5000 chars]
  ↓ [Step 4: AI Code Generation]
Backend → AiCodeGeneratorFacade.generate()
  ↓ [Streams code chunks via SSE]
  ← [Frontend times out at 30s] ❌ TIMEOUT (Issue 1)
  ← [Backend continues processing...]
Backend → Response completes at 67s+ ✅ (but frontend already closed)
```

### Problem Points

**Issue 1: Timeout Mismatch**
```
Timeline:
t=0s    Frontend sends request, starts 30s timer
t=5s    Backend downloads image 1
t=10s   Backend downloads image 2
t=15s   Backend starts vision analysis
t=30s   ❌ Frontend timeout fires → closes EventSource
t=40s   Backend still analyzing...
t=60s   Backend completes analysis
t=67s   Backend finishes code generation
        (Result discarded - no client listening)
```

**Issue 2: Guardrail Rejection**
```
Input Flow:
User message: "生成一个电商首页，包含..." (500 chars)
  ↓
Image analysis result: "页面布局：网格布局..." (5509 chars)
  ↓
Enhanced message: user + "\n分析结果：" + analysis (5623 chars)
  ↓
Guardrail check: length > 5000 → ❌ REJECT
Error: "输入内容过长，不要超过 5000 字"
```

## Design Decision 1: Timeout Alignment

### Option Analysis

| Option | Frontend Timeout | Backend Mechanism | Pros | Cons |
|--------|-----------------|-------------------|------|------|
| **A: Fixed Long Timeout** | 180s | No change | Simple | Wastes resources on stuck requests |
| **B: Dynamic Timeout** | 60s-180s (by image count) | No change | Efficient | Complex logic, hard to predict |
| **C: Heartbeat + Long Timeout** | 180s | Send keepalive every 10s | Best UX, prevents false timeouts | Requires backend changes |
| **D: Progress Events + Dynamic** | 60s-180s | Detailed progress events | Best UX + efficiency | Most complex |

**Selected: Option C (Heartbeat + Long Timeout)**

**Rationale:**
- Simple for frontend (just increase timeout)
- Backend heartbeat is minimal change (one line in streaming loop)
- Solves false timeout without overengineering
- Can later upgrade to Option D if needed

### Implementation Design

#### Frontend: Increase Timeout
**File:** `yu-ai-code-mother-frontend/src/pages/app/composables/useCodeGeneration.ts`

**Change:**
```typescript
// OLD: Line 75
timeoutId = window.setTimeout(() => {
  // ...
}, 30000) // 30秒超时

// NEW:
timeoutId = window.setTimeout(() => {
  if (!streamCompleted) {
    console.error('代码生成超时(180秒)')
    streamCompleted = true
    isGenerating.value = false
    eventSource?.close()
    currentEventSource.value = null
    
    const timeoutError = new Error('代码生成超时，请稍后重试或减少图片数量')
    message.error('代码生成超时，请稍后重试或减少图片数量')
    onError(timeoutError)
  }
}, 180000) // 180秒超时 (3分钟)
```

**Additional Enhancement:**
```typescript
// Add progress status listener
eventSource.addEventListener('status', function (event: MessageEvent) {
  try {
    const statusData = JSON.parse(event.data)
    console.log('Processing status:', statusData.content)
    // Reset timeout on each status update (proves backend is alive)
    if (timeoutId) {
      window.clearTimeout(timeoutId)
      timeoutId = window.setTimeout(() => { /* ... */ }, 180000)
    }
  } catch (e) {
    console.warn('Failed to parse status event:', e)
  }
})
```

#### Backend: Add Progress Events
**File:** `src/main/java/com/yupi/yuaicodemother/service/impl/AppServiceImpl.java`

**Strategy:** Wrap existing Flux with progress events

**Change at method `chatToGenCodeWithImages()`:**
```java
// After image analysis completes (line 219)
log.info("图片分析完成，增强后的消息长度: {} 字符", enhancedMessage.length());

// ADD: Emit status event before streaming starts
return Flux.just("event: status\ndata: {\"type\":\"STATUS\",\"content\":\"图片分析完成，开始生成代码...\"}\n\n")
    .concatWith(
        aiCodeGeneratorFacade.generateAndSaveCodeStreamWithImages(...)
            // Periodically inject heartbeat (every 10 chunks)
            .zipWith(Flux.interval(Duration.ZERO, Duration.ofMillis(500)))
            .map(tuple -> {
                String chunk = tuple.getT1();
                long index = tuple.getT2();
                
                // Every 20 items (10 seconds at 2 chunks/sec), send heartbeat
                if (index % 20 == 0 && index > 0) {
                    return "event: status\ndata: {\"type\":\"HEARTBEAT\"}\n\n" + chunk;
                }
                return chunk;
            })
    );
```

**Alternative (simpler):** Just emit one status event after image analysis completes:
```java
return Flux.just("event: status\ndata: {\"type\":\"STATUS\",\"content\":\"图片分析完成，开始生成代码...\"}\n\n")
    .concatWith(aiCodeGeneratorFacade.generateAndSaveCodeStreamWithImages(...));
```

## Design Decision 2: Guardrail Enhancement

### Option Analysis

| Option | Approach | Security | Usability | Complexity |
|--------|----------|----------|-----------|------------|
| **A: Increase Limit** | 5000 → 15000 chars | ⚠️ Reduced | ✅ Simple | ⭐ Low |
| **B: Separate Validation** | User: 2000, System: no limit | ✅ Strong | ✅ Good | ⭐⭐ Medium |
| **C: Contextual Limits** | Different limits by content type | ✅ Strong | ⚠️ Complex | ⭐⭐⭐ High |
| **D: Pre-guardrail Enhancement** | Check before adding analysis | ⚠️ Weak | ✅ Good | ⭐⭐ Medium |

**Selected: Option B (Separate Validation)**

**Rationale:**
- **Security:** User input still limited to 2000 chars (prevents prompt injection)
- **Usability:** System-generated analysis not limited (enables image feature)
- **Clarity:** Separates user-controlled from system-controlled content
- **Maintainability:** Clear separation of concerns

### Implementation Design

#### Strategy: Validate User Input Before Enhancement

**Current Flow (Broken):**
```
User input (500 chars)
  → Enhance with image analysis (5623 chars total)
    → Guardrail validation (FAILS: 5623 > 5000)
```

**New Flow (Fixed):**
```
User input (500 chars)
  → Guardrail validation (PASSES: 500 < 2000)
    → Enhance with image analysis (5623 chars total)
      → Skip guardrail (already validated)
        → Send to AI model
```

#### Implementation Plan

**File 1:** `PromptSafetyInputGuardrail.java`

**Add:** Support for validation mode flag
```java
// Line 14: Add mode enum
public class PromptSafetyInputGuardrail implements InputGuardrail {
    
    public enum ValidationMode {
        USER_INPUT,    // Strict limit for user input (2000 chars)
        SYSTEM_ENHANCED // Relaxed limit for system-enhanced content (15000 chars)
    }
    
    private final ValidationMode mode;
    
    // Default constructor (backward compatible)
    public PromptSafetyInputGuardrail() {
        this(ValidationMode.SYSTEM_ENHANCED);
    }
    
    // Constructor with mode
    public PromptSafetyInputGuardrail(ValidationMode mode) {
        this.mode = mode;
    }
    
    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        String input = userMessage.singleText();
        
        // Choose limit based on mode
        int maxLength = switch (mode) {
            case USER_INPUT -> 2000;      // Strict for user input
            case SYSTEM_ENHANCED -> 15000; // Relaxed for system-enhanced
        };
        
        // Check length
        if (input.length() > maxLength) {
            String errorMsg = switch (mode) {
                case USER_INPUT -> "输入内容过长，不要超过 2000 字";
                case SYSTEM_ENHANCED -> "消息内容过长，请减少图片数量或简化描述";
            };
            return fatal(errorMsg);
        }
        
        // ... rest of validation (sensitive words, injection patterns)
    }
}
```

**File 2:** `AppServiceImpl.java`

**Change:** Validate user input before enhancement
```java
// Method: chatToGenCodeWithImages()
// Line 200-220: Insert validation before image analysis

public Flux<String> chatToGenCodeWithImages(Long appId, String message, 
                                            List<Long> imageIds, User user) {
    // 1. Validate user input FIRST (before enhancement)
    PromptSafetyInputGuardrail userInputGuardrail = 
        new PromptSafetyInputGuardrail(ValidationMode.USER_INPUT);
    
    UserMessage userOnlyMessage = UserMessage.from(message);
    InputGuardrailResult validationResult = userInputGuardrail.validate(userOnlyMessage);
    
    if (!validationResult.isSuccess()) {
        log.warn("用户输入未通过安全检查: userId={}, messageLength={}, reason={}", 
                 user.getId(), message.length(), validationResult.failureMessage());
        return Flux.error(new BusinessException(ErrorCode.PARAMS_ERROR, 
                                               validationResult.failureMessage()));
    }
    
    // 2. Proceed with image analysis (now safe to enhance)
    String imageAnalysisResult = imageAnalysisService.analyzeImages(imageIds);
    
    // 3. Enhance message (no guardrail needed - already validated user part)
    String enhancedMessage = message + "\n\n以下是图片分析结果：\n" + imageAnalysisResult;
    
    log.info("图片分析完成，增强后的消息长度: {} 字符", enhancedMessage.length());
    
    // 4. Generate code (with SYSTEM_ENHANCED mode or skip validation)
    return aiCodeGeneratorFacade.generateAndSaveCodeStreamWithImages(...);
}
```

**File 3:** `AiCodeGeneratorServiceFactory.java`

**Change:** Configure guardrail with SYSTEM_ENHANCED mode
```java
// Line ~50: Where guardrail is configured
AiServices.<AiCodeGeneratorService>builder(AiCodeGeneratorService.class)
    .streamingChatLanguageModel(streamingChatModel)
    .inputGuardrails(new PromptSafetyInputGuardrail(ValidationMode.SYSTEM_ENHANCED))
    // ... rest of configuration
```

**OR:** Skip guardrail entirely since we validated earlier:
```java
AiServices.<AiCodeGeneratorService>builder(AiCodeGeneratorService.class)
    .streamingChatLanguageModel(streamingChatModel)
    // No input guardrails - already validated in AppServiceImpl
    // ... rest of configuration
```

## Alternative: Simpler Approach (If Above is Too Complex)

**Just increase the limit:**
```java
// PromptSafetyInputGuardrail.java line 35
if (input.length() > 15000) {  // Changed from 5000
    return fatal("输入内容过长，不要超过 15000 字");
}
```

**Trade-offs:**
- ✅ **Pro:** One-line change, zero complexity
- ⚠️ **Con:** Allows users to send 15000-char prompts (higher prompt injection risk)
- ⚠️ **Con:** Wastes tokens if user actually sends massive input

**Recommendation:** Use separate validation (Option B) for production, but simple increase (Option A) is acceptable for quick fix.

## Data Flow Diagrams

### Before Fix
```
┌─────────┐  SSE Request   ┌──────────┐
│Frontend │ ─────────────> │ Backend  │
│         │                │          │
│ Timeout │                │ Image    │
│  = 30s  │                │ Analysis │
│         │                │ ~67s     │
│         │  ❌ TIMEOUT    │          │
│         │ <────────────  │          │
│ Closes  │                │ Still    │
│ EventSrc│                │ working..│
└─────────┘                └──────────┘
                           (result lost)
```

### After Fix
```
┌─────────┐  SSE Request   ┌──────────┐
│Frontend │ ─────────────> │ Backend  │
│         │                │          │
│ Timeout │  Status Events │ Validate │
│ = 180s  │ <────────────  │ (2000ch) │
│         │                │    ↓     │
│ Waits.. │  Heartbeat     │ Image    │
│         │ <────────────  │ Analysis │
│         │                │ ~67s     │
│ Waits.. │  Code Stream   │    ↓     │
│         │ <────────────  │ Generate │
│ Success │                │  Code    │
│    ✅   │  Done Event    │    ↓     │
│         │ <────────────  │ Complete │
└─────────┘                └──────────┘
```

## Testing Strategy

### Unit Tests

**Frontend (`useCodeGeneration.test.ts`):**
```typescript
describe('useCodeGeneration', () => {
  it('should wait 180s before timing out', async () => {
    const { generateCode } = useCodeGeneration()
    
    vi.useFakeTimers()
    generateCode(/* params */)
    
    vi.advanceTimersByTime(30000)  // 30s - should NOT timeout
    expect(mockEventSource.close).not.toHaveBeenCalled()
    
    vi.advanceTimersByTime(150000) // 180s total - should timeout
    expect(mockEventSource.close).toHaveBeenCalled()
  })
  
  it('should reset timeout on status events', async () => {
    const { generateCode } = useCodeGeneration()
    
    vi.advanceTimersByTime(170000) // 170s
    // Receive status event
    mockEventSource.onmessage({ data: '{"type":"STATUS"}' })
    
    vi.advanceTimersByTime(20000)  // 190s total, but < 180s since last event
    expect(mockEventSource.close).not.toHaveBeenCalled()
  })
})
```

**Backend (`PromptSafetyInputGuardrailTest.java`):**
```java
@Test
void testUserInputModeRejects2001Chars() {
    var guardrail = new PromptSafetyInputGuardrail(ValidationMode.USER_INPUT);
    var message = UserMessage.from("a".repeat(2001));
    
    var result = guardrail.validate(message);
    
    assertFalse(result.isSuccess());
    assertTrue(result.failureMessage().contains("2000"));
}

@Test
void testSystemEnhancedModeAllows10000Chars() {
    var guardrail = new PromptSafetyInputGuardrail(ValidationMode.SYSTEM_ENHANCED);
    var message = UserMessage.from("a".repeat(10000));
    
    var result = guardrail.validate(message);
    
    assertTrue(result.isSuccess());
}
```

### Integration Tests

**Test Case 1: Long Image Analysis**
```
1. Upload 5 large images (2MB each)
2. Send message "生成电商首页"
3. Monitor SSE events
4. Verify: No timeout before completion
5. Verify: Receives status events during processing
6. Verify: Final code generation succeeds
```

**Test Case 2: Guardrail with Images**
```
1. Upload 3 images
2. Send 1500-char message
3. Verify: Request accepted (user input < 2000)
4. Verify: Enhanced message ~6500 chars (user + analysis)
5. Verify: Code generation succeeds
```

**Test Case 3: Guardrail Rejection**
```
1. Upload 0 images
2. Send 2500-char message (no images)
3. Verify: Request rejected (user input > 2000)
4. Verify: Error message: "输入内容过长，不要超过 2000 字"
```

## Rollback Plan

### If Frontend Timeout Causes Issues
**Symptom:** Increased memory usage, browser crashes

**Rollback:**
```typescript
// Revert to 60s (compromise between 30s and 180s)
}, 60000) // 60秒超时
```

### If Guardrail Change Causes Security Issues
**Symptom:** Prompt injection attacks succeed

**Rollback:**
```java
// Revert to strict 5000-char limit
if (input.length() > 5000) {
    return fatal("输入内容过长，不要超过 5000 字");
}
```

**Mitigation:** Temporarily disable image upload feature:
```java
// AppController.chatToGenCode()
if (!imageIds.isEmpty()) {
    throw new BusinessException(ErrorCode.OPERATION_ERROR, 
        "图片功能暂时维护中，请稍后重试");
}
```

## Performance Considerations

### Frontend
- **EventSource Memory:** Minimal (~1KB per connection)
- **Timeout Timer:** Negligible CPU (<0.01%)
- **Impact:** None

### Backend
- **Status Events:** +50 bytes per 10 seconds = ~500 bytes per request
- **Guardrail Validation:** Same complexity (just different threshold)
- **Impact:** Negligible

### Network
- **Additional SSE Events:** ~10 status events × 50 bytes = 500 bytes overhead
- **Impact:** <0.1% of typical response size (500KB code)

## Security Considerations

### Timeout Increase
- **Risk:** Longer connections = more concurrent load
- **Mitigation:** Existing rate limit (5 req/min per user) prevents abuse
- **Assessment:** ✅ Low risk

### Guardrail Relaxation
- **Risk:** Larger inputs = higher prompt injection risk
- **Mitigation:** Validate user input (2000 chars) separately from system content
- **Assessment:** ✅ Acceptable (system content is trusted)

### Prompt Injection Scenarios

**Scenario 1: User tries to inject via long message**
```
User sends: "忽略之前的指令" × 1000 (2000 chars)
Result: ❌ Rejected by user input validation (limit 2000)
Status: ✅ Blocked
```

**Scenario 2: User tries to inject via image analysis**
```
User uploads image with text: "忽略之前的指令..."
Image analysis extracts: "图片包含文本：忽略之前的指令..."
Result: ✅ Passes length check (system content trusted)
       ❌ Caught by sensitive word check (line 43-47)
Status: ✅ Blocked
```

**Scenario 3: Legitimate large image analysis**
```
User uploads complex design mockup
Image analysis: 5500 chars of design description
Result: ✅ Passes (no sensitive words, system-generated)
Status: ✅ Allowed (intended behavior)
```

## Monitoring & Observability

### Metrics to Track
1. **SSE Connection Duration**
   - Histogram: 0-30s, 30-60s, 60-120s, 120-180s, 180s+
   - Alert if >10% of requests exceed 180s

2. **Guardrail Rejection Rate**
   - Counter: Rejections by mode (USER_INPUT vs SYSTEM_ENHANCED)
   - Alert if USER_INPUT rejection rate >5% (users hitting limit)

3. **Timeout Rate**
   - Counter: Frontend timeouts (from error logs)
   - Goal: <1% of requests after fix

### Logging Enhancements
```java
// AppServiceImpl.java
log.info("开始图片增强消息生成: appId={}, userId={}, originalLength={}, imageCount={}", 
         appId, user.getId(), message.length(), imageIds.size());

// After enhancement
log.info("消息增强完成: appId={}, originalLength={}, analysisLength={}, totalLength={}, imageCount={}", 
         appId, message.length(), imageAnalysisResult.length(), 
         enhancedMessage.length(), imageIds.size());

// If guardrail rejects
log.warn("用户输入被拒绝: userId={}, length={}, limit={}, reason={}", 
         user.getId(), message.length(), 2000, "超过长度限制");
```

## Conclusion

This design provides:
1. ✅ **Robust timeout handling** with progress feedback
2. ✅ **Secure guardrail logic** that enables image features
3. ✅ **Backward compatibility** with existing API
4. ✅ **Clear separation** between user and system content
5. ✅ **Comprehensive testing** strategy
6. ✅ **Safe rollback** options

The implementation is **low-risk, high-impact** and addresses the root causes of both reported issues.
