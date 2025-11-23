# Proposal: Fix Image Display and Code Generation Issues

## Overview
Fix two critical issues in the image-to-code functionality:
1. **Image Display Issue**: User-uploaded images display as broken blob URLs in chat history instead of COS URLs
2. **Code Generation Failure**: Vision model unable to analyze images, causing code generation to fail

## Problem Statement

### Issue 1: Image Display with Blob URLs
**Current Behavior:**
- When users upload images via ImageUploader component, the displayed image URLs in chat messages show as `blob:http://localhost:8000/ef4019e1-e615-496c-8fbe-99df91ff4bad`
- These blob URLs break when the page is refreshed or when viewing chat history
- The server successfully uploads images to COS and returns permanent URLs, but the frontend continues to use temporary blob URLs

**Expected Behavior:**
- Images should display using the permanent COS URLs returned from the server upload response
- Chat history should show persistent image URLs that work across sessions

**Root Cause:**
- `addUserMessage()` in `useChatMessages.ts` receives `ImageItem[]` with local blob URLs
- The `ImageItem` objects are not updated with server-returned COS URLs after successful upload
- Chat messages persist the blob URL instead of the permanent COS URL

### Issue 2: Vision Model Analysis Failure
**Current Behavior:**
- Vision model (qwen3-vl-plus) returns: "由于我无法直接查看或分析图片内容..."
- This suggests either:
  - Image URL format/accessibility issues
  - Vision model quota/configuration problems
  - Image content type mismatches

**Expected Behavior:**
- Vision model should successfully analyze uploaded images
- Generate detailed design analysis for code generation

**Root Cause Analysis from Logs:**
```
2025-11-23T16:36:22.122 - Vision model response indicates it cannot view the image
ImageContent { image = Image { url = "https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/..." }
```

The COS URL is correctly passed to the vision model, suggesting:
1. Potential CORS or network accessibility issues
2. Vision model quota exhausted (previous logs showed `insufficient_quota` errors)
3. Image format compatibility issues with vision model

## Proposed Solution

### Solution 1: Update Frontend Image URL Management

**Change Flow:**
1. User uploads image → creates `ImageItem` with blob URL (for preview)
2. Upload completes → server returns COS URL
3. **NEW**: Update `ImageItem.url` and `ImageItem.previewUrl` with COS URL
4. When sending message → use updated COS URLs in message images
5. Chat history loads → displays COS URLs

**Implementation Points:**
- Modify `uploadImageToServer()` in `AppChatPage.vue` to update image URLs after upload
- Update `ImageStore` to provide method for updating image URLs
- Ensure `addUserMessage()` receives images with COS URLs, not blob URLs

### Solution 2: Fix Vision Model Analysis

**Approach A: API Configuration**
- Verify COS bucket CORS settings allow vision model access
- Check vision model quota and billing status
- Configure proper HTTP client timeouts

**Approach B: Image Format Validation**
- Validate uploaded images are in supported formats (PNG, JPG)
- Check image size limits (vision model may have constraints)
- Add retry logic for transient failures

**Approach C: Fallback Strategy**
- Implement graceful degradation when vision analysis fails
- Allow users to proceed with manual text descriptions
- Show clear error messages with actionable guidance

## Impact Analysis

**User Impact:**
- ✅ Images persist correctly in chat history
- ✅ Code generation works reliably with image analysis
- ✅ Better error messages when analysis fails

**Technical Impact:**
- Frontend: Update image state management flow
- Backend: Add validation and error handling for vision model
- Minimal risk: Changes are scoped to image handling pipeline

## Success Criteria

1. **Image Display**: Uploaded images show COS URLs in chat messages
2. **Persistence**: Images remain visible after page refresh
3. **Code Generation**: Vision model successfully analyzes images OR provides clear fallback
4. **Error Handling**: Clear user feedback when vision analysis unavailable

## Dependencies
- COS bucket accessibility (already working for uploads)
- Vision model quota/billing (may need account top-up)
- Frontend image store refactoring

## Risks
- **Low**: Image URL update logic is isolated to image handling flow
- **Medium**: Vision model quota issues require external resolution (billing)
- **Mitigation**: Implement graceful fallback for quota exhaustion

## Alternatives Considered

### Alternative 1: Keep Blob URLs + Store Separately
- ❌ Complex: Requires mapping blob URLs to COS URLs
- ❌ Error-prone: Multiple sources of truth for image references

### Alternative 2: Server-Side Image Caching
- ❌ Unnecessary complexity for already-uploaded images
- ❌ Doesn't solve frontend display issue

## Open Questions
1. Is vision model quota the primary blocker? (requires checking billing)
2. Should we add image format conversion on upload?
3. Do we need to support offline image analysis fallback?

## Next Steps
1. Create detailed design document
2. Break down into implementation tasks
3. Implement frontend URL update flow
4. Add vision model error handling
5. Test end-to-end with real images
