# Tasks: Fix Image Display and Code Generation Issues

## Overview
Ordered list of implementation tasks to fix image display (blob URLs) and vision model code generation issues.

## Phase 1: Frontend Image URL Management (Priority: P0)

### Task 1.1: Enhance ImageStore with COS URL Support
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 2 hours  
**Dependencies**: None

**Description**:
Update the `ImageStore` to track both blob URLs (for preview) and COS URLs (for persistence).

**Acceptance Criteria**:
- [ ] `ImageItem` interface includes `cosUrl` and `serverId` fields
- [ ] `updateImageUrl(imageId, cosUrl, serverId)` method implemented
- [ ] Method updates `url` field to COS URL when available
- [ ] Existing functionality preserved (blob preview still works)

**Files to Modify**:
- `yu-ai-code-mother-frontend/src/stores/imageStore.ts`

**Validation**:
```bash
# Run frontend tests
cd yu-ai-code-mother-frontend
npm run test:unit -- imageStore
```

---

### Task 1.2: Update Upload Handler to Store COS URLs
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 3 hours  
**Dependencies**: Task 1.1

**Description**:
Modify the `uploadImageToServer()` function to extract COS URL from server response and update the image store.

**Acceptance Criteria**:
- [ ] Extract `id` and `url` from upload response: `res.data.data`
- [ ] Call `imageStore.updateImageUrl(imageId, cosUrl, serverId)` after successful upload
- [ ] Handle missing or invalid response data gracefully
- [ ] Log COS URL update for debugging
- [ ] Error handling prevents partial state updates

**Files to Modify**:
- `yu-ai-code-mother-frontend/src/pages/app/AppChatPage.vue` (line ~1020-1045)

**Test Scenario**:
1. Upload an image
2. Check console logs for COS URL
3. Verify `imageStore` has `cosUrl` and `serverId` populated
4. Verify image preview still works with blob URL

---

### Task 1.3: Use COS URLs in Chat Messages
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 2 hours  
**Dependencies**: Task 1.2

**Description**:
Update `sendMessage()` to pass COS URLs (not blob URLs) to `addUserMessage()`.

**Acceptance Criteria**:
- [ ] Map uploaded images to prefer `cosUrl` over blob `url`
- [ ] Use `serverId` as image reference instead of local `id`
- [ ] Verify message display uses COS URLs
- [ ] Blob URLs removed from message payload sent to backend

**Files to Modify**:
- `yu-ai-code-mother-frontend/src/pages/app/AppChatPage.vue` (line ~730-758)

**Test Scenario**:
1. Upload image → send message
2. Inspect DOM: `<img src="https://...cos.ap-guangzhou.myqcloud.com/...">` ✅
3. Verify no `blob:` URLs in message HTML
4. Refresh page → image still displays ✅

---

### Task 1.4: Load Images in Chat History
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 4 hours  
**Dependencies**: Task 1.3

**Description**:
Implement loading of image URLs from `imageIds` field in chat history records.

**Acceptance Criteria**:
- [ ] Create API method `fetchImagesByIds(ids: number[])`
- [ ] Update `loadChatHistory()` to fetch images when `chat.imageIds` exists
- [ ] Map database image records to `ImageItem` format
- [ ] Handle errors when images are deleted/unavailable
- [ ] Display placeholder for missing images

**Files to Modify**:
- `yu-ai-code-mother-frontend/src/api/imageController.ts` (new API method)
- `yu-ai-code-mother-frontend/src/pages/app/composables/useChatMessages.ts` (line ~66-86)

**API Endpoint Needed**:
```typescript
// Backend: GET /api/app/images/batch?ids=1,2,3
export const getImagesByIds = async (ids: number[]) => {
  return request.get('/api/app/images/batch', { params: { ids: ids.join(',') } })
}
```

**Test Scenario**:
1. Send message with images
2. Refresh page
3. Verify chat history loads with images visible
4. Verify COS URLs used (not blob URLs)

---

## Phase 2: Backend Vision Model Hardening (Priority: P0)

### Task 2.1: Add Retry Logic for Transient Failures
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 3 hours  
**Dependencies**: None

**Description**:
Implement exponential backoff retry for vision model API calls to handle transient network/service errors.

**Acceptance Criteria**:
- [ ] Max 3 retries with exponential backoff (1s, 2s, 4s)
- [ ] Retry only for transient errors (timeout, connection)
- [ ] No retry for quota/auth errors
- [ ] Log each retry attempt with context
- [ ] Return clear error after exhausting retries

**Files to Modify**:
- `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java` (line ~99-170)

**Configuration**:
```yaml
# application.yml
vision:
  model:
    max-retries: 3
    retry-delay-ms: 1000
```

**Test Scenarios**:
1. Mock transient failure → verify 3 retries
2. Mock quota error → verify 0 retries
3. Mock success on retry 2 → verify stops at success

---

### Task 2.2: Categorize Vision Model Errors
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 2 hours  
**Dependencies**: Task 2.1

**Description**:
Enhance error handling to categorize vision model failures and provide actionable user messages.

**Acceptance Criteria**:
- [ ] Detect quota exhausted errors → specific message
- [ ] Detect image accessibility errors → specific message
- [ ] Detect timeout errors → retry or timeout message
- [ ] Detect invalid response (e.g., "无法查看图片") → specific error
- [ ] All errors logged with category for monitoring

**Files to Modify**:
- `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java` (line ~171-197)

**Error Messages**:
| Error Type | Message |
|------------|---------|
| Quota | "AI 视觉服务配额已用尽，请联系管理员充值" |
| Image Access | "AI 无法访问图片，请检查图片格式和网络" |
| Timeout | "AI 服务响应超时，请稍后重试" |
| Invalid Response | "图片分析结果异常，请重新上传图片或稍后重试" |

**Test Scenarios**:
1. Mock insufficient_quota error → verify message
2. Mock "无法查看图片" response → verify error thrown
3. Mock timeout → verify retry + final message

---

### Task 2.3: Validate Vision Model Response Content
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 2 hours  
**Dependencies**: Task 2.2

**Description**:
Add validation to detect when vision model returns generic "cannot view image" responses instead of actual analysis.

**Acceptance Criteria**:
- [ ] Check response for error phrases: "无法直接查看", "cannot view the image"
- [ ] Throw `VisionModelException` if error response detected
- [ ] Log full response for debugging
- [ ] Ensure retry logic handles this error type

**Files to Modify**:
- `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java` (after line ~163)

**Validation Logic**:
```java
if (analysisResult.contains("无法直接查看或分析图片") || 
    analysisResult.contains("cannot view the image") ||
    analysisResult.contains("I cannot") ||
    analysisResult.length() < 100) { // Suspiciously short response
    
    log.warn("Vision model returned error response: {}", 
            analysisResult.substring(0, Math.min(200, analysisResult.length())));
    throw new VisionModelException("Vision model cannot access image URL");
}
```

**Test Scenarios**:
1. Mock response with "无法查看" → verify exception thrown
2. Mock valid analysis → verify no exception
3. Mock empty/short response → verify exception

---

### Task 2.4: Add URL Accessibility Validation (Optional)
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 3 hours  
**Dependencies**: Task 2.2

**Description**:
Optionally validate that COS URLs are accessible before sending to vision model (feature-flagged to avoid latency).

**Acceptance Criteria**:
- [ ] Feature flag: `vision.model.url-validation-enabled`
- [ ] HTTP HEAD request to check image URL returns 200
- [ ] 5-second timeout for validation
- [ ] Log validation failures with URL
- [ ] Skip validation if flag disabled

**Files to Modify**:
- `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java` (line ~117-139)
- `src/main/resources/application.yml`

**Configuration**:
```yaml
vision:
  model:
    url-validation-enabled: false  # Default off to avoid latency
```

**Test Scenarios**:
1. Enable flag → upload image → verify HEAD request in logs
2. Mock 404 response → verify error thrown
3. Disable flag → verify no HEAD request made

---

## Phase 3: Backend API Enhancements (Priority: P1)

### Task 3.1: Create Batch Image Fetch Endpoint
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 2 hours  
**Dependencies**: None

**Description**:
Add REST API endpoint to fetch multiple images by IDs for chat history display.

**Acceptance Criteria**:
- [ ] Endpoint: `GET /api/app/images/batch?ids=1,2,3`
- [ ] Parse comma-separated IDs from query param
- [ ] Validate IDs are valid numbers
- [ ] Query database for matching records
- [ ] Return `List<ImageVO>` with `id`, `url`, `name`, `size`, `type`
- [ ] Handle missing images gracefully (skip or return null)

**Files to Create/Modify**:
- `src/main/java/com/yupi/yuaicodemother/controller/AppController.java` (new endpoint)
- `src/main/java/com/yupi/yuaicodemother/model/vo/ImageVO.java` (if not exists)

**API Contract**:
```json
// Request: GET /api/app/images/batch?ids=45,46,47

// Response:
{
  "code": 0,
  "data": [
    {
      "id": 45,
      "url": "https://...cos.../image1.png",
      "name": "blog.png",
      "size": 23500,
      "type": "image/png"
    },
    {
      "id": 46,
      "url": "https://...cos.../image2.png",
      "name": "hero.jpg",
      "size": 45200,
      "type": "image/jpeg"
    }
  ],
  "message": "ok"
}
```

**Test Scenarios**:
1. Request valid IDs → verify images returned
2. Request mixed valid/invalid IDs → verify only valid returned
3. Request no IDs → verify empty array
4. Request non-numeric IDs → verify error

---

### Task 3.2: Update ChatHistory to Store Image References
**Status**: Pending (Verification)  
**Assignee**: TBD  
**Estimated Time**: 1 hour  
**Dependencies**: None

**Description**:
Verify that `ChatHistory` table has `imageIds` column and is populated correctly when saving user messages with images.

**Acceptance Criteria**:
- [ ] `chat_history` table has `image_ids` column (JSON array or comma-separated)
- [ ] `AppServiceImpl.chatToGenCodeWithImages()` saves `imageIds` to chat history
- [ ] Query existing chat history to verify `imageIds` is populated
- [ ] If missing, add migration to support image references

**Files to Check**:
- `sql/create_table.sql` or migration files
- `src/main/java/com/yupi/yuaicodemother/service/impl/AppServiceImpl.java` (line ~207-208)

**Migration (if needed)**:
```sql
-- Add imageIds column if not exists
ALTER TABLE chat_history ADD COLUMN image_ids TEXT COMMENT '关联的图片ID列表（JSON数组）';
```

**Validation**:
```sql
-- Check recent chat history
SELECT id, message, image_ids, create_time 
FROM chat_history 
WHERE app_id = 350013976714928128 
ORDER BY create_time DESC 
LIMIT 10;
```

---

## Phase 4: Testing & Validation (Priority: P0)

### Task 4.1: End-to-End Testing
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 4 hours  
**Dependencies**: All above tasks

**Description**:
Comprehensive end-to-end testing of image upload → chat display → code generation flow.

**Test Cases**:
1. **Happy Path**:
   - [ ] Upload 1 image → verify COS URL preview
   - [ ] Send message → verify image displays with COS URL
   - [ ] Refresh page → verify image persists in chat history
   - [ ] Check backend logs → verify vision model receives COS URL
   - [ ] Verify code generated successfully

2. **Multiple Images**:
   - [ ] Upload 3 images → send message
   - [ ] Verify all 3 display with COS URLs
   - [ ] Verify vision model analyzes all 3

3. **Error Cases**:
   - [ ] Upload fails → verify error state, allow retry
   - [ ] Vision model quota exhausted → verify error message shown
   - [ ] Network timeout → verify retry logic triggered

4. **Chat History**:
   - [ ] Load chat with images → verify images display
   - [ ] Pagination → verify images load correctly
   - [ ] Deleted images → verify placeholder or graceful handling

**Environment**:
- Local development: `http://localhost:8000`
- Backend: `http://localhost:8123`

**Success Criteria**:
- [ ] All test cases pass
- [ ] No console errors
- [ ] Images display correctly in all scenarios
- [ ] Vision model successfully analyzes images (or shows clear error)

---

### Task 4.2: Performance & Monitoring
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 2 hours  
**Dependencies**: Task 4.1

**Description**:
Add logging and monitoring for image upload and vision model performance.

**Acceptance Criteria**:
- [ ] Log COS URL update events (frontend & backend)
- [ ] Log vision model retry attempts
- [ ] Track vision model success/failure rates
- [ ] Monitor image upload success rates
- [ ] Add dashboards for key metrics

**Metrics to Track**:
- Image upload success rate (target: >98%)
- COS URL update rate (target: 100%)
- Vision model success rate (target: >90%)
- Vision model retry rate
- Chat message image display rate

**Logging Examples**:
```javascript
// Frontend
console.log('[ImageStore] Updated image URL:', {
  imageId: image.id,
  serverId,
  cosUrl,
  previousUrl: image.url
})
```

```java
// Backend
log.info("Vision model analysis successful: imageIds={}, duration={}ms, resultLength={}", 
         imageIds, duration, analysisResult.length());

log.warn("Vision model retry attempt {}/{}: {}", 
         retryCount, MAX_RETRIES, e.getMessage());
```

---

## Phase 5: Documentation & Deployment (Priority: P2)

### Task 5.1: Update User Documentation
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 2 hours  
**Dependencies**: Task 4.1

**Description**:
Document the image upload and code generation feature for end users.

**Acceptance Criteria**:
- [ ] Add image upload guide to user docs
- [ ] Document supported image formats (PNG, JPG)
- [ ] Document image size limits (max 10MB)
- [ ] Document error messages and troubleshooting
- [ ] Add FAQ for vision model quota issues

**Files to Update**:
- `docs/用户手册.md` (if exists)
- `README.md` (user-facing features section)

---

### Task 5.2: Update Developer Documentation
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 2 hours  
**Dependencies**: Task 4.1

**Description**:
Document the technical implementation of image URL management and vision model integration.

**Acceptance Criteria**:
- [ ] Document `ImageStore` API
- [ ] Document image upload flow diagram
- [ ] Document vision model error handling strategy
- [ ] Document retry logic configuration
- [ ] Add troubleshooting guide for developers

**Files to Update**:
- `docs/图片转代码功能架构设计文档.md`
- `docs/11-图生代码技术设计.md`

---

### Task 5.3: Deploy to Production
**Status**: Pending  
**Assignee**: TBD  
**Estimated Time**: 3 hours  
**Dependencies**: Task 4.2, Task 5.1, Task 5.2

**Description**:
Deploy frontend and backend changes to production environment.

**Pre-Deployment Checklist**:
- [ ] All tests passing
- [ ] Code reviewed and approved
- [ ] Configuration validated (application.yml)
- [ ] Database migrations applied (if any)
- [ ] Monitoring dashboards configured
- [ ] Rollback plan prepared

**Deployment Steps**:
1. [ ] Deploy backend changes
2. [ ] Verify backend health checks
3. [ ] Deploy frontend changes
4. [ ] Smoke test: upload image → send message
5. [ ] Monitor error rates for 1 hour
6. [ ] Verify vision model working (or quota error expected)

**Rollback Criteria**:
- Image upload success rate drops below 90%
- COS URL update failures exceed 5%
- Vision model errors increase beyond baseline
- Critical bugs reported by users

---

## Summary

### Task Dependencies Graph

```
Phase 1 (Frontend):
  1.1 ImageStore Enhancement
   └─► 1.2 Upload Handler
        └─► 1.3 COS URLs in Messages
             └─► 1.4 Chat History Images

Phase 2 (Backend):
  2.1 Retry Logic
   ├─► 2.2 Error Categorization
   │    └─► 2.3 Response Validation
   └─► 2.4 URL Validation (optional)

Phase 3 (Backend API):
  3.1 Batch Image Fetch API
  3.2 ChatHistory Verification (parallel to 3.1)

Phase 4 (Testing):
  4.1 E2E Testing (requires all Phase 1-3)
   └─► 4.2 Monitoring

Phase 5 (Docs & Deploy):
  5.1 User Docs ────┐
  5.2 Dev Docs ─────┼─► 5.3 Production Deployment
  (4.2 Monitoring) ─┘
```

### Estimated Total Time
- **Phase 1 (Frontend)**: 11 hours
- **Phase 2 (Backend Vision)**: 10 hours
- **Phase 3 (Backend API)**: 3 hours
- **Phase 4 (Testing)**: 6 hours
- **Phase 5 (Docs & Deploy)**: 7 hours

**Total**: ~37 hours (~5 working days)

### Critical Path
1. Task 1.1 → 1.2 → 1.3 (Frontend image URL fix) - **7 hours**
2. Task 2.1 → 2.2 → 2.3 (Backend vision model fix) - **7 hours**
3. Task 4.1 (E2E testing) - **4 hours**

**Minimum Viable Fix**: ~18 hours (Phases 1-2 + basic testing)

### Success Metrics
- ✅ Images display with COS URLs in chat (not blob URLs)
- ✅ Images persist after page refresh
- ✅ Vision model successfully analyzes images (when quota available)
- ✅ Clear error messages when vision model fails
- ✅ No regressions in existing functionality
