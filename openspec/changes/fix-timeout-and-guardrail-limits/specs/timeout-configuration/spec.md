# Spec: Timeout Configuration

## Overview
This specification defines the timeout configuration requirements for the SSE-based code generation workflow, ensuring frontend and backend timeout settings are properly aligned to support long-running image analysis operations.

---

## ADDED Requirements

### Requirement: Frontend EventSource connection timeout MUST be extended to 180 seconds
**ID:** `TIMEOUT-CONFIG-001`

The frontend EventSource connection timeout SHALL be extended from 30 seconds to 180 seconds to accommodate long-running image analysis and code generation operations.

#### Scenario: Multi-image analysis completes within timeout
**Given:**
- User uploads 5 images (2MB each)
- User sends message "生成一个电商网站首页"
- Image analysis takes 70 seconds total
- Code generation takes 30 seconds

**When:**
- Frontend initiates SSE connection with 180-second timeout
- Backend processes images and generates code
- Total operation time is 100 seconds

**Then:**
- Frontend does NOT timeout at 30 seconds
- Frontend continues listening for SSE events
- Frontend receives complete code generation response
- No "generation failed" error is displayed

#### Scenario: Timeout occurs for genuinely stuck requests
**Given:**
- User uploads 10 images
- Backend encounters network issue downloading images
- No SSE events received for 180 seconds

**When:**
- 180 seconds elapse with no SSE activity

**Then:**
- Frontend closes EventSource connection
- Frontend displays error: "代码生成超时，请稍后重试或减少图片数量"
- Frontend sets `isGenerating` state to `false`
- Timeout cleanup releases resources properly

### Requirement: Frontend timeout timer MUST reset on SSE events
**ID:** `TIMEOUT-CONFIG-002`

The frontend timeout timer SHALL reset whenever any SSE event is received, preventing premature timeout during active processing.

#### Scenario: Long operation with periodic status updates
**Given:**
- Frontend sets 180-second timeout
- Backend sends status event every 10 seconds
- Total operation takes 120 seconds

**When:**
- Status event received at t=10s
- Status event received at t=20s
- ...
- Status event received at t=110s
- Done event received at t=120s

**Then:**
- Timeout timer resets at each status event
- No timeout occurs (each reset gives another 180s window)
- Frontend successfully receives completion event

#### Scenario: Backend stalls mid-operation
**Given:**
- Frontend receives status event at t=60s
- Backend crashes/stalls at t=65s
- No further events sent

**When:**
- 180 seconds elapse after last event (t=245s)

**Then:**
- Frontend timeout triggers
- Connection closed
- Error message displayed

### Requirement: Timeout error messages MUST provide actionable guidance
**ID:** `TIMEOUT-CONFIG-003`

Timeout error messages SHALL provide actionable guidance to users on how to resolve the issue.

#### Scenario: Timeout with images
**Given:**
- User uploaded 8 images
- Request times out

**When:**
- Timeout handler executes

**Then:**
- Error message displayed: "代码生成超时，请稍后重试或减少图片数量"
- Console logs timeout duration: "代码生成超时(180秒)"
- User understands they can reduce images to avoid timeout

---

## MODIFIED Requirements

### Requirement: EventSource error handler MUST distinguish closure from errors
**ID:** `TIMEOUT-CONFIG-004`

**Previous Behavior:**
- EventSource `onerror` handler immediately displayed generic error
- No distinction between network error and normal completion

**New Behavior:**
The EventSource error handler SHALL distinguish between normal connection closure and actual errors.

#### Scenario: Normal stream completion
**Given:**
- Code generation completes successfully
- Backend sends "done" event
- EventSource connection closes

**When:**
- `onerror` handler fires with `readyState === EventSource.CONNECTING`

**Then:**
- Handler treats as normal completion
- Calls `onComplete()` callback
- No error message displayed
- Connection closed gracefully

#### Scenario: Actual network error
**Given:**
- Code generation in progress
- Network interruption occurs
- No events received

**When:**
- `onerror` handler fires with `readyState !== EventSource.CONNECTING`

**Then:**
- Handler treats as error
- Displays error: "连接已断开，请重试"
- Calls `onError()` callback
- Sets `streamCompleted = true`

---

## Implementation Notes

### Frontend Changes Required
**File:** `yu-ai-code-mother-frontend/src/pages/app/composables/useCodeGeneration.ts`

**Lines to modify:**
- Line 75: Change timeout from `30000` to `180000`
- Line 72: Update error message
- Lines 79-83: Add timeout reset logic in `onmessage` handler
- Lines 164-189: Update `onerror` handler logic

### Backward Compatibility
- ✅ Works with existing backend (no backend dependency)
- ✅ Gracefully degrades if backend doesn't send status events
- ✅ Existing timeout tests will need updates

### Testing Requirements
1. **Unit Test:** Verify timeout triggers at 180s (not 30s)
2. **Unit Test:** Verify timeout resets on message receipt
3. **Integration Test:** Upload 5 images, verify no premature timeout
4. **Integration Test:** Simulate backend stall, verify timeout occurs

### Monitoring Metrics
- Track SSE connection duration histogram
- Alert if >10% of requests exceed 180s
- Log timeout occurrences with context (image count, duration)

---

## Related Specs
- **Guardrail Enhancement** (`guardrail-enhancement/spec.md`): Ensures requests pass validation
- **Image Analysis Service** (existing): Provides image analysis that may take 60+ seconds
- **SSE Streaming** (existing): Base SSE implementation this extends

---

## Migration Strategy
**Phase 1:** Deploy frontend change only
- Increases timeout to 180s
- Works with current backend
- Low risk (just changes timeout value)

**Phase 2:** Deploy backend status events (optional enhancement)
- Adds progress feedback
- Enables timeout reset logic
- Better UX but not required for basic fix

**Rollback:** Revert timeout to 60s (compromise) if 180s causes issues
