# Change: Fix Timeout and Guardrail Limits

**Change ID**: `fix-timeout-and-guardrail-limits`  
**Status**: Proposed  
**Created**: 2025-11-25  
**Priority**: High  

---

## Why

Two critical issues block the image-to-code generation workflow:

**Issue 1: Frontend Timeout Mismatch**

The frontend SSE connection times out at 30 seconds while backend image processing takes 67+ seconds, causing users to see "抱歉,生成过程中出现了错误,请重试" even though the backend successfully completes the operation.

Evidence from production logs:
```
2025-11-24T23:48:54.905+08:00 INFO [...] c.y.y.s.impl.ImageAnalysisServiceImpl : 图片分析完成: imageIds=[52], duration=67903ms
```

**Issue 2: Guardrail Input Length Limit**

The `PromptSafetyInputGuardrail` enforces a 5000-character limit, but image-enhanced messages legitimately exceed this:
- Image analysis result: 5509 characters
- User message: ~500 characters
- Enhanced message: 5623 characters total

Evidence from production logs:
```
2025-11-24T23:48:54.907+08:00 INFO [...] c.y.y.service.impl.AppServiceImpl : 图片分析完成，增强后的消息长度: 5623 字符
2025-11-24T23:48:54.979+08:00 ERROR [...] dev.langchain4j.guardrail.InputGuardrailException: 输入内容过长，不要超过 5000 字
```

## What Changes

### Frontend Timeout Extension
- Increase EventSource timeout from 30s to 180s in `useCodeGeneration.ts`
- Add timeout reset logic on SSE event receipt
- Enhance error messages to suggest reducing images
- Improve error handler to distinguish normal close from actual errors

### Guardrail Enhancement
- Add `ValidationMode` enum to `PromptSafetyInputGuardrail` (USER_INPUT vs SYSTEM_ENHANCED)
- Validate user input (2000 chars) separately from enhanced messages (15000 chars)
- Add early validation in `AppServiceImpl.chatToGenCodeWithImages()` before image analysis
- Configure different modes for different validation points

### Technical Approach

**Timeout Fix:**
1. Frontend increases timeout to 180s (covers worst-case 10 images × 15s each)
2. Timeout resets on each SSE message (prevents false timeout during active processing)
3. Backend optionally sends status events for better UX

**Guardrail Fix:**
1. Validate user input (strict 2000-char limit) before enhancement
2. Validate enhanced message (relaxed 15000-char limit) before AI service
3. Separate user-controlled content from system-generated content

### Alternative Considered

**Frontend Timeout:**
- **Dynamic timeout by image count** (rejected): More complex, harder to predict
- **Chosen**: Fixed 180s with progress feedback (simpler, sufficient)

**Guardrail:**
- **Just increase limit to 15000** (rejected): Allows users to send huge prompts, security risk
- **Chosen**: Separate validation (maintains security, enables images)

## Impact

### Affected Specs
- `specs/timeout-configuration/spec.md` (new)
- `specs/guardrail-enhancement/spec.md` (new)

### Affected Code

**Frontend:**
- `yu-ai-code-mother-frontend/src/pages/app/composables/useCodeGeneration.ts`
  - Increase timeout from 30000ms to 180000ms
  - Add timeout reset in onmessage handler
  - Update error messages and handling logic

**Backend:**
- `src/main/java/com/yupi/yuaicodemother/ai/guardrail/PromptSafetyInputGuardrail.java`
  - Add ValidationMode enum
  - Add mode-specific character limits (2000 vs 15000)
  - Add mode-specific error messages
- `src/main/java/com/yupi/yuaicodemother/service/impl/AppServiceImpl.java`
  - Add user input validation before image analysis
  - Add logging for validation and enhancement
- `src/main/java/com/yupi/yuaicodemother/ai/AiCodeGeneratorServiceFactory.java`
  - Configure guardrail with SYSTEM_ENHANCED mode

### Breaking Changes
- None (all changes backward compatible)
- Default guardrail behavior unchanged for non-image flows
- Timeout increase doesn't break existing clients

### Risks & Mitigations
1. **Risk**: Longer timeouts strain server resources
   - **Mitigation**: Existing rate limiting (5 req/min per user)
2. **Risk**: Increased limit allows prompt injection
   - **Mitigation**: User input still limited to 2000 chars, sensitive word checks apply

## Migration

**Phase 1: Deploy Backend** (Guardrail enhancement)
- Add ValidationMode to PromptSafetyInputGuardrail
- Add user input validation to AppServiceImpl
- Configure AiCodeGeneratorServiceFactory
- Backward compatible with old frontend

**Phase 2: Deploy Frontend** (Timeout extension)
- Increase timeout to 180s
- Add timeout reset logic
- Works with old backend (just longer timeout)

**Rollback Plan:**
- Frontend: Revert timeout to 60s (compromise between 30s and 180s)
- Backend: Revert to single 5000-char limit, disable image feature temporarily

## Success Criteria
1. ✅ Users can upload 5+ images and complete code generation
2. ✅ No false timeout errors when backend is processing (< 180s)
3. ✅ User inputs > 2000 chars rejected with clear error
4. ✅ Enhanced messages < 15000 chars accepted
5. ✅ No security regressions (prompt injection still blocked)
6. ✅ Error messages clearly distinguish timeout vs guardrail vs other errors

## Related Changes
- Builds on: `fix-vision-model-base64-size-limit` (local file download enables larger images)
- Builds on: `increase-vision-model-langchain4j-timeout` (90s vision model timeout)
- Complements: `fix-image-analysis-error-propagation` (error handling)

## References
- Production error log: 2025-11-24T23:48:54
- Frontend timeout: `yu-ai-code-mother-frontend/src/pages/app/composables/useCodeGeneration.ts:75`
- Guardrail limit: `src/main/java/com/yupi/yuaicodemother/ai/guardrail/PromptSafetyInputGuardrail.java:35`
- Backend timeout config: `src/main/resources/application.yml:148`
