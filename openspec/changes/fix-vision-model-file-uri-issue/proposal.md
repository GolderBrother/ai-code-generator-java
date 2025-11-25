# Change: Fix Vision Model File URI Issue

**Change ID**: `fix-vision-model-file-uri-issue`  
**Status**: Proposed  
**Created**: 2025-11-25  
**Priority**: Critical  

---

## Why

The vision model (Qwen-VL-Max) is failing to analyze images because it's receiving local `file://` URIs that a cloud-based API cannot access. 

**Error Evidence:**
```
由于当前环境无法直接访问或解析您提供的图片文件（`file:///var/folders/...`），我无法查看图像内容
```

**Root Cause:**
The recent change (`fix-vision-model-base64-size-limit`) switched from base64 encoding to local file paths to avoid payload size limits. However, **Qwen-VL-Max is a cloud API** that cannot access the server's local filesystem via `file://` URIs.

**Key Facts:**
- Qwen-VL-Max **DOES support** publicly accessible HTTP/HTTPS URLs
- Qwen-VL-Max **DOES support** base64-encoded data URLs
- Qwen-VL-Max **CANNOT access** local `file://` paths (it's a remote cloud service)
- Images are already stored in COS (Cloud Object Storage) with public HTTP URLs
- Current code downloads from COS to local disk unnecessarily, then passes unusable `file://` URIs

---

## What Changes

### Core Fix
**Switch from local file paths to direct COS HTTP URLs** for vision model input.

**Why This Works:**
1. ✅ Images are already uploaded to Tencent COS with publicly accessible URLs
2. ✅ Qwen-VL-Max natively supports fetching from HTTP/HTTPS URLs
3. ✅ No payload size limits when using URLs (vs base64)
4. ✅ No local disk I/O overhead
5. ✅ No temporary file cleanup needed

### Technical Approach

**Before (Broken Flow):**
```
COS Image URL 
  → Download to local /tmp file
    → Create file:///tmp/xxx.jpg URI
      → Pass to Qwen-VL-Max
        → ❌ API cannot access local filesystem
```

**After (Fixed Flow):**
```
COS Image URL
  → Validate URL accessibility
    → Pass URL directly to Qwen-VL-Max
      → ✅ API fetches from public COS URL
```

### Implementation Changes

1. **Remove local file download logic** in `ImageAnalysisServiceImpl`:
   - Remove `downloadToLocalFile()` method calls
   - Remove `createFileUri()` method calls
   - Remove temporary file cleanup logic
   
2. **Use ImageContent with HTTP URLs directly**:
   - `ImageContent.from(cosImageUrl)` instead of `ImageContent.from(fileUri)`
   - Validate COS URLs are publicly accessible
   - Add retry logic for transient network issues

3. **Simplify code**:
   - Remove 150+ lines of file management code
   - Faster execution (no download step)
   - No disk space concerns

### Alternative Considered

**Option 1: Base64 Encoding** (rejected)
- Pros: Works without URL access
- Cons: 33% size increase, hits 129KB payload limit, slower

**Option 2: Public Proxy Server** (rejected)
- Pros: Could serve local files via HTTP
- Cons: Complex infrastructure, security risks, unnecessary

**Option 3: Direct COS URLs** (✅ chosen)
- Pros: Simple, fast, reliable, already available
- Cons: Requires COS URLs to be publicly readable (already are)

---

## Impact

### Affected Specs
- `specs/vision-model-url-input/spec.md` (new)

### Affected Code

**Modified Files:**
- `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`
  - Remove `downloadToLocalFile()` method
  - Remove `createFileUri()` method
  - Remove `cleanupTempFiles()` method
  - Simplify `analyzeImages()` to use COS URLs directly
  - Remove file-related error handling
  - Remove `@PostConstruct init()` cleanup method

**Removed Code:**
- ~200 lines of file download/management/cleanup logic
- Temporary file handling utilities
- File URI creation logic

**Added Validation:**
- URL format validation (must be HTTP/HTTPS)
- URL accessibility check (optional, for better error messages)

### Breaking Changes
- None (external API unchanged)
- Internal implementation simplified

### Risk Assessment
- **Low Risk**: Simpler code, fewer failure points
- **COS Dependency**: Requires COS URLs remain publicly accessible (already required)
- **Network Reliability**: Vision API must be able to reach COS (standard cloud-to-cloud communication)

---

## Migration Path

### Deployment Steps
1. Deploy backend changes
2. Test with existing uploaded images
3. Monitor vision model success rate
4. Roll back if issues (simple revert)

### Rollback Plan
If COS URLs prove inaccessible for some reason:
1. Revert to previous commit
2. Investigate COS access policies
3. Fix COS configuration
4. Redeploy fix

### Verification
1. Upload test image
2. Trigger image analysis
3. Verify vision model returns valid description (not "无法访问" error)
4. Check logs for URL being passed (not file:// URI)

---

## Success Criteria

1. ✅ Vision model successfully analyzes images from COS URLs
2. ✅ No "无法访问或解析文件" errors in logs
3. ✅ Image analysis completes in < 10s (faster without download step)
4. ✅ No temporary files created on disk
5. ✅ Code generation succeeds with image-based prompts
6. ✅ Error messages clearly indicate URL accessibility issues (if any)

---

## Related Changes

- **Reverts**: `fix-vision-model-base64-size-limit` (file-based approach)
- **Builds on**: `switch-vision-model-url-support` (Qwen-VL-Max supports URLs)
- **Complements**: `fix-timeout-and-guardrail-limits` (timeout already handles long analysis)

---

## Timeline

**Total Duration**: 2 hours

- **Phase 1** (30 min): Remove file download logic
- **Phase 2** (30 min): Update to use COS URLs directly
- **Phase 3** (30 min): Testing with real images
- **Phase 4** (30 min): Documentation and validation

---

## Technical Notes

### Why File URIs Don't Work

**Cloud API Architecture:**
```
Your Server (Beijing)          Qwen-VL-Max API (Hangzhou)
    ↓                                 ↓
  file:///tmp/image.jpg     ← Cannot access remote filesystem
```

The vision model runs on Alibaba Cloud's servers in a different location. It **physically cannot** read files from your application server's disk.

### Why COS URLs Work

**Cloud-to-Cloud Communication:**
```
Your Server              COS Storage           Qwen-VL-Max API
    ↓                        ↓                       ↓
Pass COS URL  →  https://cos.ap-guangzhou.myqcloud.com/image.jpg
                            ↓                       ↓
                      Publicly accessible    ← Fetches successfully
```

Both COS and Qwen-VL-Max are internet-accessible cloud services, so the API can fetch from COS URLs.

### Performance Comparison

| Approach | Download Time | Analysis Time | Disk I/O | Cleanup |
|----------|---------------|---------------|----------|---------|
| **File URI** (current) | 5-10s | ❌ Failed | Yes | Yes |
| **COS URL** (proposed) | 0s | 5-15s | No | No |

**Net improvement**: ~5-10s faster + 100% success rate
