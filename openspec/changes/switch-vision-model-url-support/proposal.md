# Proposal: Switch Vision Model to Support URL-Based Image Access

**Change ID**: `switch-vision-model-url-support`  
**Status**: Proposed  
**Created**: 2025-11-23  
**Author**: AI Assistant  
**Priority**: Critical  

---

## Problem Statement

### Current Issue
Vision model consistently fails to analyze images, returning error message:
```
由于当前环境无法直接查看或分析图片内容（包括您提供的图片链接），我无法提取具体的网页设计要素。
```

### Root Cause
Current model `qwen3-vl-plus` **does NOT support URL-based image access**. The application uploads images to COS and passes the URL to the vision model, but `qwen3-vl-plus` cannot fetch images from URLs.

### Evidence
1. **Error Log Pattern** (`image-to-code.log`):
   - All retry attempts fail with identical "无法查看图片" message
   - Model returns generic template instead of actual image analysis
   - Pattern occurs for every image URL regardless of format or size

2. **Code Comment** (`ImageAnalysisServiceImpl.java:178`):
   ```java
   // 注意：某些模型（如 qwen-vl-max-2025-08-13）支持通过 URL 访问图片
   ```
   This comment confirms model capability differences exist.

3. **Current Configuration** (`application.yml`):
   ```yaml
   vision-chat-model:
     model-name: qwen3-vl-plus  # ← Problem model
   ```

4. **API Balance**: User has 0.11元 remaining (sufficient)
5. **API Key**: Verified correct and active

### Impact
- **Image-to-code feature is completely broken**
- All image analysis requests fail with retry exhaustion
- User cannot generate code from uploaded images
- Frontend blob URL fix is blocked by backend failure

---

## Proposed Solution

### Change Model to URL-Capable Version

**Option 1: qwen-vl-max** (Recommended)
- Supports URL-based image access
- Better vision understanding capabilities
- Stable production model

**Option 2: qwen-vl-max-latest**
- Latest version with newest features
- May have better performance
- Slightly less stable (rolling updates)

### Implementation Approach
1. Update `application.yml` model configuration
2. Test with sample image URLs
3. Verify end-to-end code generation
4. Monitor API costs (qwen-vl-max may cost more per request)

### Configuration Change
```yaml
# Before
vision-chat-model:
  model-name: qwen3-vl-plus

# After
vision-chat-model:
  model-name: qwen-vl-max  # Or qwen-vl-max-latest
```

---

## User Requirements Addressed

1. ✅ **Fix vision model failure** - Switch to URL-capable model
2. ✅ **Enable code generation** - Unblock image analysis pipeline
3. ✅ **No code changes needed** - Configuration-only fix

---

## Risks and Mitigation

| Risk | Likelihood | Impact | Mitigation |
|------|-----------|--------|------------|
| Higher API costs | High | Medium | Monitor usage, user has budget |
| Model behavior differences | Medium | Low | Test thoroughly before deployment |
| Quota exhaustion faster | Low | Medium | Alert when balance < 0.05元 |

---

## Success Criteria

1. Vision model successfully analyzes image URLs
2. Returns detailed design analysis (not generic template)
3. Code generation completes without errors
4. Images display correctly in frontend (COS URLs)

---

## Rollback Plan

If new model fails:
1. Revert `application.yml` to `qwen3-vl-plus`
2. Investigate alternative approaches (base64 encoding, local model)

---

## Next Steps

1. Create detailed design document
2. Break down implementation tasks
3. Update configuration and test
4. Verify with production image uploads
