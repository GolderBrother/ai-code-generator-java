# Spec: HTTP Client Configuration for Vision Model

## ADDED Requirements

### Requirement: HTTP client must have sufficient read timeout for vision model API

**Priority**: CRITICAL  
**Status**: New requirement to prevent read timeout during image analysis

The Spring HTTP client MUST be configured with a read timeout of at least 90 seconds to accommodate the time required for vision model API calls (image download + visual processing + analysis generation).

#### Scenario: Single image analysis completes within timeout

**Given** a user has uploaded a standard-sized image (<2MB)  
**And** the image is successfully stored in COS  
**When** the vision model analyzes the image  
**Then** the HTTP request should complete within 5-30 seconds  
**And** NO "Read timed out" exception should occur  
**And** the analysis result should be returned successfully  
**And** the HTTP client read timeout (90s) should NOT be exceeded

**Acceptance Criteria**:
- HTTP read timeout configured >= 90 seconds
- Single image analysis completes in 5-30 seconds typically
- No SocketTimeoutException thrown
- Vision model returns design analysis content

#### Scenario: Multiple images analysis completes within timeout

**Given** a user has uploaded 5 images for analysis  
**And** all images are valid and accessible from COS  
**When** the vision model analyzes all images in one request  
**Then** the HTTP request should complete within 30-90 seconds  
**And** NO "Read timed out" exception should occur  
**And** the analysis should cover all 5 images  
**And** the HTTP client read timeout (90s) should accommodate the longer processing time

**Acceptance Criteria**:
- Multiple images (up to 10) can be analyzed without timeout
- HTTP read timeout provides sufficient buffer (90s)
- Analysis completes before timeout threshold
- All images included in analysis result

#### Scenario: HTTP connect timeout prevents hanging connections

**Given** the vision model API endpoint is configured  
**When** the HTTP client attempts to connect to the API  
**Then** the connection must be established within 10 seconds  
**And** if connection cannot be established, a ConnectTimeoutException should be thrown  
**And** the request should NOT hang indefinitely

**Acceptance Criteria**:
- HTTP connect timeout configured to 10 seconds
- Connection failures are fast (< 10s)
- No indefinite hanging on network issues
- Clear timeout exception message

---

### Requirement: HTTP timeout configuration must be in application.yml

**Priority**: HIGH  
**Status**: New configuration requirement

The HTTP client timeout configuration MUST be specified in `application.yml` under `spring.http.client.timeout` to ensure it applies to all Spring RestClient instances including those used by LangChain4j.

#### Scenario: Configuration loaded on application startup

**Given** `application.yml` contains HTTP timeout configuration  
**When** the Spring Boot application starts  
**Then** the HTTP client should be configured with:
  - Connect timeout: 10 seconds
  - Read timeout: 90 seconds  
**And** the configuration should apply to LangChain4j's RestClient  
**And** startup logs should not show any configuration errors

**Acceptance Criteria**:
- Configuration present in `application.yml`:
  ```yaml
  spring:
    http:
      client:
        timeout:
          connect: 10s
          read: 90s
  ```
- Application starts successfully
- No YAML parsing errors
- HTTP client uses configured timeouts

#### Scenario: Invalid timeout configuration is rejected

**Given** `application.yml` contains invalid timeout value (e.g., "abc")  
**When** the Spring Boot application attempts to start  
**Then** the application should fail to start  
**And** an error message should indicate invalid timeout configuration  
**And** the administrator should be notified to fix the configuration

**Acceptance Criteria**:
- Invalid values rejected at startup
- Clear error messages
- Application does not start with invalid config
- YAML validation works correctly

---

## MODIFIED Requirements

### Requirement: Vision model API calls must complete within configured timeout

**Priority**: HIGH  
**Status**: Modified to account for HTTP client timeout layer

The vision model API calls MUST complete within the configured timeout, considering BOTH the LangChain4j timeout (30s) AND the HTTP client read timeout (90s).

**Previous behavior**: Only LangChain4j timeout was configured (30s), but HTTP client used default read timeout (~10s), causing premature timeouts.

**New behavior**: Two-layer timeout configuration:
1. HTTP client read timeout: 90s (primary timeout for vision API)
2. LangChain4j timeout: 30s (overall operation timeout, now effectively bypassed for vision calls)

#### Scenario: HTTP read timeout is the effective timeout

**Given** HTTP client read timeout is 90s  
**And** LangChain4j timeout is 30s  
**When** a vision model API call takes 45 seconds  
**Then** the HTTP client should wait up to 90 seconds  
**And** the call should complete successfully  
**And** NO timeout exception should be thrown

**Acceptance Criteria**:
- HTTP read timeout (90s) takes precedence
- Vision API calls up to 90s are allowed
- Successful completion logged with duration
- No premature timeout errors

**Note**: This means the LangChain4j 30s timeout is effectively overridden by the 90s HTTP timeout. This is acceptable because:
- Vision model analysis genuinely needs more time
- The Reactor-level timeout in `AppServiceImpl` (also 30s) will need adjustment in future if API calls regularly exceed 30s
- For now, we're addressing the immediate HTTP timeout issue

---

## Cross-References

**Related Capabilities**:
- `vision-model-integration` - Fixed in `fix-vision-model-image-format` change
- `image-analysis-service` - ImageAnalysisServiceImpl uses visionAnalysisService
- `http-client-configuration` - This spec

**Dependencies**:
- Spring Boot HTTP client configuration ⏳ **TO BE ADDED**
- LangChain4j using Spring RestClient ✅ **ALREADY IN USE**
- Vision model API requiring longer processing time ✅ **CONFIRMED** (real analysis takes 5-90s)

**Related Changes**:
- `fix-vision-model-image-format` - Fixed image format, now causing actual image analysis (which takes time)
- This change fixes the timeout issue exposed by the previous fix

**Configuration Files**:
- `src/main/resources/application.yml` - **MUST MODIFY** to add `spring.http.client.timeout`

**Testing Requirements**:
- Manual test: single image analysis ⏳ **TO BE PERFORMED**
- Manual test: multiple images analysis ⏳ **TO BE PERFORMED**
- Verify no timeout errors in logs ⏳ **TO BE VERIFIED**

---

## Performance Considerations

**Timeout Trade-offs**:
- **Too short** (e.g., 10s default): Causes premature timeouts during valid image analysis
- **Too long** (e.g., 300s): Delays error detection for genuinely failed requests
- **90s chosen**: Balances real analysis time (5-60s) with reasonable error detection

**Impact on Other HTTP Requests**:
- Code generation API: typically 5-15s, unaffected by 90s timeout
- File uploads: usually <5s, unaffected
- Database queries: N/A (not HTTP)

**Resource Usage**:
- HTTP connection held for up to 90s during vision API calls
- Connection pool should accommodate this (Spring Boot defaults are sufficient)
- No memory leak risk (timeout ensures eventual cleanup)

---

## Security Considerations

**Timeout as DoS Protection**:
- 90s timeout prevents indefinite resource holding
- Malicious slow responses will timeout after 90s
- Connection limits still apply (Spring Boot default: 5 connections per route)

**No Security Risks**:
- Increasing timeout does not expose new attack vectors
- Still protected by connection limits and overall request timeout

---

## Future Enhancements

**Short-term** (if 90s proves insufficient):
1. Increase read timeout to 120s
2. Add monitoring for vision API call duration distribution
3. Alert if >50% of calls exceed 60s

**Long-term** (1-3 months):
1. Implement async vision analysis with webhook callback
2. Add progress updates during long-running analysis
3. Cache analysis results to avoid re-analyzing same images
4. Optimize image preprocessing before sending to API (resize, compress)

---

**Last Updated**: 2025-11-23  
**Document Version**: 1.0  
**Change ID**: fix-vision-model-http-timeout
