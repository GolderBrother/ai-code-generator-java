# Spec: Vision Model Reliability

## MODIFIED Requirements

### Requirement: Vision Model Handles Transient Failures
**ID**: VIS-REL-001  
**Priority**: P0  
**Component**: Backend - ImageAnalysisService

**Description**:
The vision model integration must retry transient failures (network timeouts, temporary service unavailability) with exponential backoff to improve reliability.

#### Scenario: Vision Model Experiences Temporary Network Timeout
**Given**: Image analysis request sent to vision model API  
**When**: First request times out after 30 seconds  
**Then**: The system:
- Logs timeout error with context
- Waits 1 second (retry delay)
- Retries request (attempt 2/3)
- If succeeds, returns analysis result
- If fails, waits 2 seconds and retries (attempt 3/3)
- If all retries fail, throws clear timeout error

**Acceptance Criteria**:
- Maximum 3 retry attempts (configurable)
- Exponential backoff: 1s, 2s, 4s between retries
- Each retry logged with attempt number
- Success on any retry stops further attempts
- Final failure throws descriptive error

**Configuration**:
```yaml
vision:
  model:
    max-retries: 3
    retry-delay-ms: 1000
```

#### Scenario: Vision Model API Returns 5xx Server Error
**Given**: Vision model API experiencing temporary issues  
**When**: API returns 503 Service Unavailable  
**Then**: System:
- Identifies error as transient (5xx status)
- Retries with exponential backoff
- Logs each retry attempt
- Returns result if any retry succeeds

**Acceptance Criteria**:
- 5xx errors trigger retry logic
- 4xx errors (client errors) do NOT trigger retries
- Quota errors (insufficient_quota) do NOT trigger retries

---

### Requirement: Vision Model Categorizes Errors
**ID**: VIS-REL-002  
**Priority**: P0  
**Component**: Backend - ImageAnalysisService

**Description**:
Vision model errors must be categorized and mapped to user-friendly messages with actionable guidance.

#### Scenario: Vision Model Quota Exhausted
**Given**: Vision model API call made  
**When**: Response contains `"insufficient_quota"` error  
**Then**: System:
- Detects quota error in response
- Does NOT retry (quota won't recover immediately)
- Throws `BusinessException` with code `OPERATION_ERROR`
- Message: "AI 视觉服务配额已用尽，请联系管理员充值或稍后重试"
- Logs error for admin monitoring

**Acceptance Criteria**:
- Error detection by keyword: `insufficient_quota`, `Arrearage`
- No retries attempted for quota errors
- Clear user-facing error message
- Admin alerted via logs/monitoring

#### Scenario: Vision Model Cannot Access Image URL
**Given**: Vision model receives COS image URL  
**When**: Model response contains "无法直接查看或分析图片" or "cannot view the image"  
**Then**: System:
- Detects error phrase in response content
- Throws `VisionModelException` with descriptive message
- Message: "AI 无法访问图片，请检查图片格式和网络连接"
- Logs full response for debugging
- May retry (in case of transient issue)

**Acceptance Criteria**:
- Response content validation (not just HTTP status)
- Detection of error phrases in response body
- Logging includes first 200 chars of response
- Retry allowed for potential transient issues

#### Scenario: Vision Model Times Out
**Given**: Vision model request in progress  
**When**: Request exceeds 90-second timeout  
**Then**: System:
- Throws timeout exception
- Retries up to 3 times
- Message: "AI 服务响应超时，请稍后重试"
- Logs timeout duration and retry attempts

**Acceptance Criteria**:
- Timeout configured at 90 seconds (or from config)
- Timeout errors trigger retry logic
- Final error message clear about timeout cause

---

### Requirement: Vision Model Validates Response Quality
**ID**: VIS-REL-003  
**Priority**: P0  
**Component**: Backend - ImageAnalysisService

**Description**:
System must validate vision model responses to detect error messages disguised as successful responses.

#### Scenario: Vision Model Returns Generic Error as Content
**Given**: Vision model API returns HTTP 200  
**When**: Response body contains:
- "无法直接查看或分析图片内容"
- "cannot view the image"
- "I cannot"
- OR response length < 100 characters (suspiciously short)  
**Then**: System:
- Identifies response as invalid/error
- Logs response preview (first 200 chars)
- Throws `VisionModelException`
- Message: "图片分析结果异常，请重新上传图片或稍后重试"
- May retry (could be transient vision model issue)

**Acceptance Criteria**:
- Content validation beyond HTTP status
- Multiple error phrase detection
- Length heuristic (< 100 chars suspicious)
- Logging includes response preview
- Retry logic applies

#### Scenario: Vision Model Returns Valid Analysis
**Given**: Vision model API returns HTTP 200  
**When**: Response contains detailed analysis (>100 chars, no error phrases)  
**Then**: System:
- Validates response as successful
- Returns analysis content to caller
- Logs success with duration and result length
- No errors thrown

**Acceptance Criteria**:
- Valid responses pass through without errors
- Logging confirms successful analysis
- Response length and content meet quality bar

---

## ADDED Requirements

### Requirement: Vision Model URL Accessibility Check (Optional)
**ID**: VIS-REL-004  
**Priority**: P2 (Optional/Feature-Flagged)  
**Component**: Backend - ImageAnalysisService

**Description**:
Optionally validate that COS image URLs are accessible before sending to vision model to fail fast on invalid URLs.

#### Scenario: Validate COS URL Before Vision Model Call (Feature Enabled)
**Given**: Feature flag `vision.model.url-validation-enabled = true`  
**When**: Building vision model request with COS URL  
**Then**: System:
- Sends HTTP HEAD request to COS URL
- 5-second timeout for validation
- If 200 OK, proceeds with vision model call
- If non-200 (404, 403, etc.), throws error immediately
- Error message: "图片URL无法访问 (HTTP {code}): {url}"

**Acceptance Criteria**:
- HEAD request used (not GET, to avoid downloading image)
- Timeout enforced (5 seconds max)
- Success (200) allows vision model call
- Failure prevents unnecessary vision model API call
- Logs validation result

#### Scenario: URL Validation Disabled (Default)
**Given**: Feature flag `vision.model.url-validation-enabled = false`  
**When**: Building vision model request  
**Then**: System:
- Skips URL validation
- Proceeds directly to vision model call
- No additional network requests made

**Acceptance Criteria**:
- Default behavior is validation disabled (avoids latency)
- No HEAD requests when disabled
- Vision model call proceeds immediately

**Configuration**:
```yaml
vision:
  model:
    url-validation-enabled: false  # Default: disabled for performance
```

**Trade-offs**:
- **Enabled**: Fail fast on invalid URLs, but adds 100-500ms latency per image
- **Disabled**: Faster execution, but vision model may fail on invalid URLs

---

### Requirement: Vision Model Configuration Management
**ID**: VIS-REL-005  
**Priority**: P1  
**Component**: Backend - Configuration

**Description**:
Vision model retry behavior and timeouts must be configurable via application properties.

#### Scenario: Admin Tunes Retry Configuration
**Given**: Application deployed with default retry settings  
**When**: Admin updates `application.yml`:
```yaml
vision:
  model:
    max-retries: 5
    retry-delay-ms: 2000
    timeout: 120000
```  
**Then**: System:
- Uses new retry settings without code changes
- Max 5 retries instead of 3
- 2-second initial delay (2s, 4s, 8s, 16s, 32s backoff)
- 120-second timeout for vision model requests

**Acceptance Criteria**:
- Configuration loaded from `application.yml`
- Changes apply without recompilation
- Default values provided if config missing
- Invalid values rejected with clear error

**Default Configuration**:
```yaml
vision:
  model:
    max-retries: 3
    retry-delay-ms: 1000
    timeout: 90000
    url-validation-enabled: false
```

---

## Related Requirements

**Cross-references**:
- `image-url-management/spec.md`: COS URLs must be provided for vision model analysis (IMG-URL-003)
- Existing requirement: Vision model integration for image analysis

**Dependencies**:
- COS bucket configured with public read access (or signed URLs)
- Vision model API credentials configured
- Vision model API quota available (billing account topped up)

## Testing Criteria

### Unit Tests
1. **Retry Logic**:
   - Mock timeout → verify 3 retries
   - Mock 5xx error → verify retries
   - Mock quota error → verify 0 retries
   - Mock success on retry 2 → verify stops at success

2. **Error Categorization**:
   - Mock insufficient_quota response → verify error message
   - Mock "无法查看图片" response → verify exception thrown
   - Mock timeout → verify timeout error message

3. **Response Validation**:
   - Mock valid analysis (>100 chars) → verify success
   - Mock short response (<100 chars) → verify error
   - Mock error phrase in response → verify exception

### Integration Tests
1. **End-to-End Vision Analysis**:
   - Upload valid image → verify analysis succeeds
   - Upload with invalid URL → verify error handling
   - Trigger timeout (mock) → verify retry behavior

2. **Configuration**:
   - Update retry config → verify new settings applied
   - Invalid config → verify defaults used

### Performance Criteria
- Single vision model call: < 60 seconds (without retries)
- Retry sequence (3 failures): < 150 seconds total
- URL validation (if enabled): < 5 seconds per image

### Monitoring Criteria
- Vision model success rate tracked (target >90%)
- Retry rate tracked (monitor for degradation)
- Quota errors logged for admin alerts
- Average analysis duration tracked
