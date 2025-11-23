# Spec: Image Analysis Error Handling

## MODIFIED Requirements

### Requirement: Image analysis failures must propagate as errors

**Priority**: HIGH  
**Status**: Modified from degradation strategy to direct error propagation

The system MUST propagate image analysis errors directly to the frontend instead of using fallback/degradation strategies that continue code generation without image context.

#### Scenario: Image analysis fails due to inaccessible image URL

**Given** the user has uploaded an image to the system  
**And** the image URL in the database is invalid or inaccessible  
**When** the user requests code generation with that image  
**Then** the image analysis service should throw ImageProcessingException  
**And** the exception should propagate through the Reactor stream  
**And** the SSE stream should terminate with an error event  
**And** the frontend should display error: "无法访问图片：{url}，请检查图片链接是否有效"  
**And** NO code generation should occur  
**And** NO fallback Vue3 code should be generated

**Acceptance Criteria**:
- Exception thrown by imageAnalysisService is not caught by onErrorResume
- SSE returns error event with specific error message
- No "注意：图片分析服务暂时不可用..." degradation message
- No unrelated Vue3 code generated
- User can retry with valid images

#### Scenario: Image analysis times out after 30 seconds

**Given** the user has uploaded a very large image  
**And** image analysis takes longer than 30 seconds  
**When** the timeout threshold is exceeded  
**Then** a TimeoutException should be thrown  
**And** it should be converted to ImageProcessingException.analysisTimeout()  
**And** the SSE stream should return error: "图片分析超时，请稍后重试或检查网络连接"  
**And** the code generation flow should terminate  
**And** NO degradation to text-only generation should occur

**Acceptance Criteria**:
- Timeout configured at 30 seconds
- TimeoutException converted to ImageProcessingException
- Error message is user-friendly and actionable
- No code generated after timeout
- Resources (SSE connection, Reactor subscription) properly cleaned up

#### Scenario: Image analysis API account has insufficient balance

**Given** the image analysis API account is out of credits  
**When** the user requests code generation with images  
**Then** the API call should fail with an error  
**And** ImageProcessingException should be thrown  
**And** SSE should return error: "图片分析服务暂时不可用，可能是账户余额不足"  
**And** NO code generation should proceed  
**And** the user should be informed to contact support or retry later

**Acceptance Criteria**:
- API failure detected and wrapped in ImageProcessingException
- Error message hints at possible cause (account balance)
- No fallback code generation
- User sees actionable error message

#### Scenario: Image analysis succeeds and code generation proceeds normally

**Given** the user has uploaded valid images  
**And** image analysis service is functioning normally  
**When** the user requests code generation  
**Then** imageAnalysisService.analyzeImages() should return analysis results  
**And** the enhanced message should include: user request + image analysis results  
**And** code generation should proceed with enhanced context  
**And** SSE should stream generated code chunks to frontend  
**And** NO errors should occur

**Acceptance Criteria**:
- Image analysis completes within 30 seconds
- Enhanced message contains both user text and image analysis
- Code generation uses complete context
- SSE streams code successfully
- User receives relevant code based on images

---

### Requirement: Code generation failures must return errors directly

**Priority**: HIGH  
**Status**: Modified to ensure consistent error handling across entire flow

The system MUST return code generation errors directly to the frontend without attempting fallback strategies.

#### Scenario: Code generation API fails after successful image analysis

**Given** image analysis has completed successfully  
**And** enhanced message has been prepared with image context  
**When** the code generation API call fails (network error, API error, etc.)  
**Then** the error should propagate to the SSE stream  
**And** frontend should display the error message  
**And** NO partial or fallback code should be generated  
**And** the user should be able to retry the request

**Acceptance Criteria**:
- Code generation errors not caught by degradation handlers
- SSE error event sent to frontend
- Error message is clear and actionable
- User can retry with same images and context

#### Scenario: Code generation times out

**Given** code generation is in progress  
**When** the generation takes too long and times out  
**Then** a timeout exception should be thrown  
**And** SSE should return timeout error to frontend  
**And** the user should see: "代码生成超时，请稍后重试"  
**And** NO partial code should be displayed

**Acceptance Criteria**:
- Timeout configured appropriately for code generation
- Timeout error clearly communicated
- No partial/incomplete code shown
- User can retry

---

## REMOVED Requirements

### Requirement: System must degrade to text-only code generation when image analysis fails (DEPRECATED)

**Priority**: N/A  
**Status**: Removed - degradation violates user intent

~~When image analysis fails, the system should continue generating code based on text description only.~~ This requirement is removed because it generates code that doesn't match user expectations when images were provided.

**Rationale for Removal**:
- **Violates user intent**: User uploaded images expecting image-based code generation
- **Generates irrelevant code**: Text-only generation produces generic Vue3 templates unrelated to user needs
- **Hides real problems**: Users don't know that image analysis failed (API errors, account issues, etc.)
- **Poor UX**: User sees "我无法访问您提供的图片链接" followed by unrelated code
- **Difficult to debug**: User doesn't know if issue is temporary or permanent

**Code to Remove** (AppServiceImpl.java:181-190):
```java
// DELETE THIS BLOCK
.onErrorResume(ImageProcessingException.class, e -> {
    log.warn("图片分析失败，降级为不使用图片分析: {}", e.getMessage());
    return Mono.just("注意：图片分析服务暂时不可用（可能是API账户欠费或网络问题），将根据您的文字描述生成代码。建议您提供更详细的设计要求。");
})
.onErrorResume(Exception.class, e -> {
    log.warn("图片分析服务异常，降级为不使用图片分析: {}", e.getMessage());
    return Mono.just("注意：图片分析服务暂时不可用，将根据您的文字描述生成代码。建议您提供更详细的设计要求。");
})
```

**Migration Path**:
1. Remove the two `onErrorResume` blocks (lines 181-190)
2. Keep TimeoutException conversion (lines 175-179)
3. Rely on outer catch block (lines 206-214) to propagate exceptions
4. Ensure AppController handles ImageProcessingException via SSE error events
5. Update frontend to display error messages properly

**Expected Behavior After Removal**:
- Image analysis fails → Exception thrown → Caught by outer catch → Rethrown → SSE error event → User sees error message → No code generated ✅

---

## ADDED Requirements

### Requirement: Error messages must be user-friendly and actionable

**Priority**: MEDIUM  
**Status**: New requirement to improve error UX

All error messages returned to users MUST be clear, avoid technical jargon, and provide actionable next steps.

#### Scenario: User sees helpful error message for image access failure

**Given** image analysis fails due to inaccessible URL  
**When** the error is returned to frontend  
**Then** the message should be: "无法访问图片：{url}，请检查图片链接是否有效"  
**And** it should NOT say: "HTTP 404 Not Found at {url}"  
**And** it should NOT expose internal paths or API keys  
**And** the user should understand what went wrong and how to fix it

**Acceptance Criteria**:
- No technical HTTP status codes in user-facing messages
- No internal implementation details exposed
- Clear indication of what failed (image access)
- Actionable suggestion (check link validity)

#### Scenario: User sees helpful error message for timeout

**Given** image analysis times out  
**When** the timeout error is returned  
**Then** the message should be: "图片分析超时，请稍后重试或检查网络连接"  
**And** it should provide recovery options (retry, check network)  
**And** it should NOT say: "java.util.concurrent.TimeoutException after 30000ms"

**Acceptance Criteria**:
- No Java exception class names
- No millisecond values
- User-friendly Chinese language
- Multiple recovery suggestions provided

---

### Requirement: SSE connections must close properly on errors

**Priority**: HIGH  
**Status**: New requirement to prevent resource leaks

When an error occurs during image analysis or code generation, the SSE connection MUST be properly closed to prevent resource leaks.

#### Scenario: SSE connection closes after image analysis error

**Given** image analysis throws an exception  
**When** the error is sent via SSE  
**Then** the SSE connection should close immediately after error event  
**And** Reactor subscriptions should be cancelled  
**And** no memory leaks should occur  
**And** server resources should be freed

**Acceptance Criteria**:
- SSE connection closed after error event sent
- Reactor stream terminated (onError signal)
- No orphaned subscriptions
- Server logs show proper resource cleanup

#### Scenario: Frontend handles SSE error event correctly

**Given** backend sends SSE error event  
**When** frontend receives the error event  
**Then** frontend should close EventSource connection  
**And** display error message to user  
**And** reset UI state (stop loading spinner, etc.)  
**And** allow user to retry

**Acceptance Criteria**:
- EventSource.close() called on error
- Error message displayed via message.error()
- Loading state reset (generating.value = false)
- Retry button or action available

---

## Cross-References

**Related Capabilities**:
- `image-to-code-flow` - Complete image-to-code generation flow
- `sse-streaming` - Server-Sent Events streaming for code generation
- `error-handling` - Global error handling strategy

**Dependencies**:
- Reactor Mono/Flux for reactive error handling ✅ **IN USE**
- ImageProcessingException with user-friendly messages ✅ **EXISTS** (needs verification)
- AppController SSE error event handling ✅ **EXISTS** (needs verification)
- Frontend EventSource error listeners ✅ **EXISTS** (may need optimization)

**Impacted Components**:
- `AppServiceImpl.doChat()` - **PRIMARY CHANGE** (remove degradation logic)
- `AppController.doChat()` - **VERIFY** (SSE error handling)
- `ChatPage.vue` - **OPTIONAL** (optimize error display)
- `HomePage.vue` - **OPTIONAL** (optimize error display)

**Architecture Documentation**:
- `/docs/图片转代码功能架构设计文档.md` - **NEEDS UPDATE** (Section 3.2, 4.2.2, 8)

**Testing Requirements**:
- Unit tests for exception propagation ⏳ **TO BE ADDED**
- Integration tests for SSE error events ⏳ **TO BE ADDED**
- Manual tests for various error scenarios ⏳ **TO BE PERFORMED**

**Rollback Plan**:
- Simple git revert of code changes
- Temporary restoration of degradation logic if critical issues found
- Monitoring of error rates and user feedback

---

## Performance Considerations

**Error Response Time**:
- Image analysis errors should return to user in < 100ms (no code generation delay)
- Timeout errors return immediately after 30-second threshold
- No degradation processing overhead

**Resource Management**:
- SSE connections closed immediately on error (prevents resource leaks)
- Reactor streams properly terminated (prevents memory leaks)
- No zombie threads waiting for code generation that won't happen

**Monitoring**:
- Track ImageProcessingException count by type (timeout, access failure, API error)
- Alert if error rate > 10 per hour
- Monitor SSE connection cleanup (no orphaned connections)

---

## Security Considerations

**Information Disclosure**:
- Error messages MUST NOT expose internal URLs, API keys, or credentials
- Error messages MUST NOT reveal database schema or internal paths
- Stack traces MUST NOT be sent to frontend (log server-side only)

**Example - Secure Error Messages**:
- ✅ GOOD: "无法访问图片，请检查图片链接是否有效"
- ❌ BAD: "Failed to GET http://internal-api.example.com/images/12345?apiKey=sk-xxx"

- ✅ GOOD: "图片分析服务暂时不可用"
- ❌ BAD: "API Key expired: sk-abc123def456, renew at https://dashscope.aliyun.com/billing"

**DoS Protection**:
- 30-second timeout prevents long-running image analysis from consuming resources
- Consider rate limiting: max 5 image analysis requests per user per minute (future enhancement)
- Failed requests don't proceed to expensive code generation

---

## Future Enhancements

**Short-term (1-2 weeks)**:
1. Add error classification metrics (timeout vs. access failure vs. API error)
2. Implement smart retry for transient errors (network blips)
3. Add user-facing error codes for support troubleshooting

**Long-term (1-3 months)**:
1. Pre-validate images on upload (check accessibility before analysis)
2. Implement configurable degradation toggle (emergency use only)
3. Add user-visible image analysis logs/history for self-service debugging
4. Implement exponential backoff for API retries

---

**Last Updated**: 2025-11-23  
**Document Version**: 1.0  
**Change ID**: fix-image-analysis-error-propagation
