# Spec: Vision Model Timeout Configuration

## MODIFIED Requirements

### Requirement: LangChain4j vision model timeout must accommodate long-running image analysis

**Priority**: CRITICAL  
**Status**: Modified to support 90-second vision model API calls

The LangChain4j vision model timeout configuration MUST be increased from 30 seconds to 90 seconds to accommodate the time required for Qwen VL to download, process, and analyze images.

**Previous behavior**: `langchain4j.open-ai.vision-chat-model.timeout: 30s` caused premature timeouts during valid image analysis operations.

**New behavior**: `langchain4j.open-ai.vision-chat-model.timeout: 90s` allows sufficient time for vision model to complete analysis.

#### Scenario: Single image analysis completes within LangChain4j timeout

**Given** a user has uploaded a standard-sized image (<2MB)  
**And** the image is successfully stored in COS  
**And** the vision model begins analyzing the image  
**When** the analysis takes 25 seconds to complete  
**Then** LangChain4j should wait the full duration  
**And** NO timeout exception should be thrown at 30 seconds  
**And** the analysis result should be returned successfully  
**And** the LangChain4j timeout (90s) should NOT be exceeded

**Acceptance Criteria**:
- LangChain4j timeout configured >= 90 seconds
- Single image analysis completes in 5-30 seconds typically
- No LangChain4j TimeoutException at 30 seconds
- Vision model returns design analysis content

#### Scenario: Multiple images analysis completes within LangChain4j timeout

**Given** a user has uploaded 5 images for analysis  
**And** all images are valid and accessible from COS  
**And** the vision model begins analyzing all images  
**When** the analysis takes 60 seconds to complete  
**Then** LangChain4j should wait the full duration  
**And** NO timeout exception should be thrown at 30 seconds  
**And** the analysis should cover all 5 images  
**And** the result should be returned before 90-second timeout

**Acceptance Criteria**:
- Multiple images (up to 10) can be analyzed without timeout
- LangChain4j timeout provides sufficient buffer (90s)
- Analysis completes before timeout threshold
- All images included in analysis result

#### Scenario: LangChain4j timeout triggers if analysis genuinely exceeds 90 seconds

**Given** a vision model API call is stuck or taking excessively long  
**When** 90 seconds have elapsed since the request started  
**Then** LangChain4j should throw a TimeoutException  
**And** the exception message should clearly indicate the timeout  
**And** the request should be terminated gracefully  
**And** the user should receive an appropriate error message

**Acceptance Criteria**:
- Timeout triggers at 90 seconds (not indefinite wait)
- Clear error message: "TimeoutException"
- Request is terminated, not left hanging
- User receives actionable error feedback

---

### Requirement: Reactor layer timeout must not interfere with vision model analysis

**Priority**: HIGH  
**Status**: Modified to support longer vision analysis operations

The Reactor `Mono.timeout()` in `AppServiceImpl.chatToGenCodeWithImages()` MUST be increased from 30 seconds to 120 seconds to serve as a fallback timeout layer that doesn't interfere with LangChain4j's primary timeout control.

**Previous behavior**: `Mono.timeout(Duration.ofSeconds(30))` caused premature cancellation at exactly 30 seconds, preventing vision model from completing analysis.

**New behavior**: `Mono.timeout(Duration.ofSeconds(120))` provides fallback protection while allowing LangChain4j timeout (90s) to control the operation.

#### Scenario: Reactor timeout does not interfere with normal vision analysis

**Given** a vision model is analyzing images  
**And** LangChain4j timeout is set to 90 seconds  
**And** Reactor timeout is set to 120 seconds  
**When** the analysis completes in 60 seconds  
**Then** the operation should complete successfully  
**And** NO Reactor timeout should be triggered  
**And** NO LangChain4j timeout should be triggered  
**And** the result should be returned to the user

**Acceptance Criteria**:
- Analysis completes normally without any timeout
- Reactor timeout (120s) doesn't interfere
- LangChain4j timeout (90s) doesn't interfere
- User receives analysis result

#### Scenario: LangChain4j timeout triggers before Reactor timeout

**Given** a vision model API call takes longer than 90 seconds  
**And** LangChain4j timeout is set to 90 seconds  
**And** Reactor timeout is set to 120 seconds  
**When** 90 seconds have elapsed  
**Then** LangChain4j should throw a TimeoutException first  
**And** the Reactor timeout should NOT be reached  
**And** the error message should indicate LangChain4j timeout  
**And** the user receives clear timeout feedback

**Acceptance Criteria**:
- LangChain4j timeout (90s) triggers first
- Reactor timeout (120s) never reached in this case
- Error message clearly indicates LangChain4j timeout
- Operation terminated gracefully

#### Scenario: Reactor timeout serves as fallback protection

**Given** LangChain4j timeout mechanism fails or is bypassed  
**And** a vision model API call hangs indefinitely  
**And** Reactor timeout is set to 120 seconds  
**When** 120 seconds have elapsed  
**Then** Reactor should throw a TimeoutException  
**And** the operation should be terminated  
**And** the user should receive an error message  
**And** resources should be cleaned up

**Acceptance Criteria**:
- Reactor timeout (120s) acts as failsafe
- Operation doesn't hang indefinitely
- Clear timeout error propagated to user
- No resource leaks

---

## ADDED Requirements

### Requirement: Timeout configuration layers must be properly ordered

**Priority**: HIGH  
**Status**: New requirement to prevent timeout configuration conflicts

The system MUST maintain a proper ordering of timeout configurations across all layers to ensure the most specific timeout controls the operation and provides clear error messages.

**Timeout layer ordering** (from most specific to most general):
1. LangChain4j timeout: 90 seconds (primary control)
2. HTTP client read timeout: 90 seconds (network layer)
3. Reactor Mono timeout: 120 seconds (fallback protection)

#### Scenario: Timeout layers are correctly ordered and non-interfering

**Given** all timeout layers are configured  
**And** LangChain4j timeout is 90 seconds  
**And** HTTP client timeout is 90 seconds  
**And** Reactor timeout is 120 seconds  
**When** a vision model operation is executed  
**Then** the timeout layers should be ordered: 90s < 90s < 120s  
**And** the most specific timeout (LangChain4j) should control the operation  
**And** fallback timeouts should not interfere with normal operations

**Acceptance Criteria**:
- LangChain4j timeout (90s) is the primary control
- HTTP timeout (90s) works in conjunction with LangChain4j
- Reactor timeout (120s) only triggers if LangChain4j fails
- No premature timeout cancellations

#### Scenario: Configuration validation on application startup

**Given** `application.yml` contains all timeout configurations  
**When** the Spring Boot application starts  
**Then** the system should validate timeout ordering  
**And** log a warning if timeouts are misconfigured (e.g., Reactor < LangChain4j)  
**And** load all timeout values correctly  
**And** apply them to respective components

**Acceptance Criteria**:
- Application startup validates timeout configurations
- Warning logged if Reactor timeout < LangChain4j timeout
- All timeouts loaded from application.yml
- No hardcoded timeout values in code (except Reactor in AppServiceImpl)

---

## Cross-References

**Related Capabilities**:
- `vision-model-integration` - Fixed in `fix-vision-model-image-format` change
- `image-analysis-service` - ImageAnalysisServiceImpl uses visionAnalysisService
- `http-client-configuration` - Fixed in `fix-vision-model-http-timeout` change
- `vision-model-timeout-configuration` - **This spec**

**Dependencies**:
- LangChain4j OpenAI Spring Boot Starter ✅ **IN USE** (1.1.0-beta7)
- Spring HTTP client configuration ✅ **CONFIGURED** (90s read timeout)
- Qwen VL API requiring long processing time ✅ **CONFIRMED** (30-90 seconds for image analysis)
- Reactor Project ✅ **IN USE** (for Mono.timeout)

**Related Changes**:
- `fix-vision-model-image-format` - Fixed image format, enabled actual analysis (causing long duration)
- `fix-vision-model-http-timeout` - Fixed HTTP client timeout to 90s
- **This change** - Fixes LangChain4j and Reactor timeouts to match HTTP timeout

**Configuration Files**:
- `src/main/resources/application.yml` - **MUST MODIFY** `langchain4j.open-ai.vision-chat-model.timeout`
- `src/main/java/com/yupi/yuaicodemother/service/impl/AppServiceImpl.java` - **MUST MODIFY** `Mono.timeout()`

**Testing Requirements**:
- Manual test: single image analysis (5-30s) ⏳ **TO BE PERFORMED**
- Manual test: multiple images analysis (30-90s) ⏳ **TO BE PERFORMED**
- Manual test: verify no 30-second timeout ⏳ **TO BE PERFORMED**
- Log validation: no TimeoutException at 30s ⏳ **TO BE VERIFIED**

---

## Performance Considerations

**Timeout Trade-offs**:
- **Too short** (e.g., 30s): Causes premature timeouts during valid long-running analysis
- **Too long** (e.g., 300s): Delays error detection for genuinely failed requests, poor UX
- **90s chosen**: Balances real analysis time (30-90s max) with reasonable error detection

**Impact on User Experience**:
- **Fast analysis** (5-30s): No change in UX, completes quickly
- **Slow analysis** (30-90s): User waits longer, but gets valid result instead of error
- **Failed requests**: User waits up to 90s before seeing error (vs 30s before)

**Resource Usage**:
- HTTP connection held for up to 90 seconds during vision API calls
- Thread blocked in Reactor Mono for up to 120 seconds
- Connection pool should accommodate this (Spring Boot defaults sufficient)
- No memory leak risk (timeouts ensure eventual cleanup)

**Comparison with other AI model operations**:
- Code generation: typically 5-15s, timeout 30s (unchanged)
- Streaming generation: ongoing, no fixed timeout
- **Vision analysis**: 30-90s, **timeout now 90s** (changed from 30s)

---

## Security Considerations

**Timeout as DoS Protection**:
- 90s timeout prevents indefinite resource holding
- Even if malicious slow responses, will timeout after 90s
- Connection limits still apply (Spring Boot default: per route limits)
- Reactor fallback (120s) provides additional protection layer

**No Security Risks Introduced**:
- Increasing timeout does not expose new attack vectors
- Still protected by connection limits and overall request timeout
- Longer timeout vs. shorter timeout: trade-off between functionality and DoS protection
- 90s is reasonable for legitimate vision analysis operations

---

## Future Enhancements

**Short-term** (if 90s proves insufficient):
1. Increase LangChain4j timeout to 120s
2. Increase Reactor timeout to 180s (fallback)
3. Add monitoring for vision API call duration distribution
4. Alert if >50% of calls exceed 60s (indicates system performance issue)

**Medium-term** (1-3 months):
1. **Async vision analysis with progress updates**:
   - User uploads images → immediate response with task ID
   - Backend analyzes images asynchronously
   - Frontend polls for progress/completion
   - User sees progress bar instead of blocking wait
   
2. **Image preprocessing to reduce analysis time**:
   - Resize images before sending to Qwen VL (max 1920x1080)
   - Compress images (reduce file size by 50-70%)
   - Expected time reduction: 30-50%

3. **Caching analysis results**:
   - Hash image content
   - Cache analysis result by hash
   - Avoid re-analyzing identical images
   - TTL: 7 days

**Long-term** (3-6 months):
1. Implement timeout budgeting:
   - Allocate timeout based on number of images
   - Single image: 30s
   - Multiple images: 30s + (10s × num_images)
   - Max: 90s
   
2. Switch to streaming vision analysis:
   - Qwen VL streams partial analysis results
   - User sees incremental progress
   - Better UX for long-running analysis

3. Fallback to faster model if timeout approaching:
   - Primary: qwen3-vl-plus (high quality, slow)
   - Fallback: qwen3-vl-base (lower quality, faster)
   - Auto-switch at 60s mark

---

**Last Updated**: 2025-11-23  
**Document Version**: 1.0  
**Change ID**: increase-vision-model-langchain4j-timeout
