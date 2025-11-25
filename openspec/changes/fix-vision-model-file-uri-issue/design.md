# Design: Fix Vision Model File URI Issue

**Change ID**: `fix-vision-model-file-uri-issue`  
**Version**: 1.0  
**Last Updated**: 2025-11-25  

---

## Problem Analysis

### Root Cause Discovery

**Symptom:**
```
Vision model response: "由于当前环境无法直接访问或解析您提供的图片文件（`file:///var/folders/...`）"
```

**Investigation Steps:**
1. Checked error log → Model receiving `file://` URIs
2. Reviewed `ImageAnalysisServiceImpl` → Confirmed local file download + URI creation
3. Researched Qwen-VL-Max capabilities → Cloud API cannot access local filesystems
4. Checked previous proposals → Found `fix-vision-model-base64-size-limit` introduced file approach

**Diagnosis:**
The `fix-vision-model-base64-size-limit` change solved one problem (payload size) but created another (file accessibility). **Cloud APIs fundamentally cannot access local filesystems** of remote servers.

---

## Architecture Analysis

### Current (Broken) Architecture

```
┌─────────────┐     HTTP POST    ┌──────────────┐
│   Frontend  │ ─────────────→   │   Backend    │
│             │                   │   Server     │
└─────────────┘                   │  (Beijing)   │
                                  └──────┬───────┘
                                         │
                                         ↓
                              1. Download image from COS
                                    to /tmp/uuid.jpg
                                         │
                                         ↓
                              2. Create file:///tmp/uuid.jpg
                                         │
                                         ↓
                              3. Send to Qwen-VL-Max:
                                  ImageContent.from("file:///tmp/uuid.jpg")
                                         │
                                         ↓
┌────────────────────────────────────────────────────────────┐
│           Qwen-VL-Max API (Alibaba Cloud, Hangzhou)        │
│                                                             │
│  ❌ Error: Cannot access file:///tmp/uuid.jpg              │
│     (File is on YOUR server, not on API server)           │
└────────────────────────────────────────────────────────────┘
```

### Fixed Architecture

```
┌─────────────┐     HTTP POST    ┌──────────────┐
│   Frontend  │ ─────────────→   │   Backend    │
│             │                   │   Server     │
└─────────────┘                   │  (Beijing)   │
                                  └──────┬───────┘
                                         │
                                         ↓
                              1. Get COS URL from database:
                                  https://cos.myqcloud.com/xxx.jpg
                                         │
                                         ↓
                              2. Send to Qwen-VL-Max:
                                  ImageContent.from(cosUrl)
                                         │
                                         ↓
┌────────────────────────────────────────────────────────────┐
│           Qwen-VL-Max API (Alibaba Cloud, Hangzhou)        │
│                                                             │
│  ✅ Fetches: https://cos.myqcloud.com/xxx.jpg              │
│     ↓                                                       │
│  ✅ Analyzes image successfully                            │
│     ↓                                                       │
│  ✅ Returns analysis result                                │
└────────────────────────────────────────────────────────────┘
```

**Key Insight:** COS URLs are publicly accessible from anywhere on the internet, including Alibaba Cloud's APIs.

---

## Design Decisions

### Decision 1: Use COS URLs Directly

**Options Considered:**

| Option | Pros | Cons | Decision |
|--------|------|------|----------|
| **A. Fix file:// approach** | Preserves recent work | ❌ Impossible - cloud APIs can't access local FS | ✗ Rejected |
| **B. Base64 encoding** | No external dependencies | ❌ Payload size limits (129KB) | ✗ Rejected |
| **C. Upload to public CDN** | Fast access | ❌ Complex, duplicate storage, cost | ✗ Rejected |
| **D. Use COS URLs directly** | ✅ Simple, fast, already available | Requires public COS URLs | ✓ **Chosen** |

**Rationale:**
- Images are **already** in COS with public URLs
- Qwen-VL-Max **natively supports** HTTP/HTTPS URLs
- No local disk I/O = faster + simpler
- 200+ lines of code can be removed

### Decision 2: Validation Strategy

**URL Validation Required:**
1. **Format Check:** Must be `http://` or `https://` (not `file://`)
2. **COS Domain Check:** Should be from configured COS domain
3. **Accessibility Check:** (Optional) HEAD request to verify URL is reachable

**Implementation:**
```java
private void validateImageUrl(String imageUrl) {
    if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
        throw ImageProcessingException.invalidUrl(
            "Image URL must be HTTP/HTTPS, got: " + imageUrl);
    }
    // Additional validation can be added here
}
```

### Decision 3: Error Handling

**Error Scenarios:**

| Error | Current Handling | New Handling |
|-------|-----------------|--------------|
| Invalid URL format | File download fails | Early validation rejection |
| URL not accessible | File download fails | Clearer error message |
| Vision API network issue | Generic timeout | Retry with exponential backoff |
| Vision API quota exceeded | Propagated error | Propagated error (unchanged) |

**Improvement:** Fail fast with clear error messages.

---

## Data Flow Diagrams

### Before Fix (Broken)

```
┌──────────┐
│ Database │
│ app_image│
│   Table  │
└────┬─────┘
     │ Query: SELECT image_url FROM app_image WHERE id IN (...)
     ↓
┌────────────────────────────────────────────────────────┐
│ ImageAnalysisServiceImpl.analyzeImages()               │
│                                                         │
│  1. Get COS URLs: ["https://cos.../img1.jpg", ...]    │
│      ↓                                                  │
│  2. FOR EACH URL:                                      │
│      ↓                                                  │
│      2.1 Download to /tmp/uuid.jpg    [5-10s]         │
│      2.2 Create file:///tmp/uuid.jpg                   │
│      2.3 Add ImageContent.from(fileUri)                │
│      ↓                                                  │
│  3. UserMessage.from([text, img1, img2, ...])         │
│      ↓                                                  │
│  4. visionAnalysisService.analyzeImage(userMessage)    │
│      ↓                                                  │
│  5. ❌ Qwen-VL-Max: "无法访问文件"                      │
│      ↓                                                  │
│  6. Finally: cleanup temp files                        │
└────────────────────────────────────────────────────────┘
```

**Total Time:** 15-25s (5-10s download + 5-15s failed analysis)  
**Success Rate:** 0%

### After Fix (Working)

```
┌──────────┐
│ Database │
│ app_image│
│   Table  │
└────┬─────┘
     │ Query: SELECT image_url FROM app_image WHERE id IN (...)
     ↓
┌────────────────────────────────────────────────────────┐
│ ImageAnalysisServiceImpl.analyzeImages()               │
│                                                         │
│  1. Get COS URLs: ["https://cos.../img1.jpg", ...]    │
│      ↓                                                  │
│  2. FOR EACH URL:                                      │
│      ↓                                                  │
│      2.1 Validate URL format                           │
│      2.2 Add ImageContent.from(cosUrl)  [instant]     │
│      ↓                                                  │
│  3. UserMessage.from([text, img1, img2, ...])         │
│      ↓                                                  │
│  4. visionAnalysisService.analyzeImage(userMessage)    │
│      ↓                                                  │
│  5. ✅ Qwen-VL-Max fetches from COS and analyzes       │
│      ↓                                                  │
│  6. Return analysis result                             │
└────────────────────────────────────────────────────────┘
```

**Total Time:** 5-15s (0s download + 5-15s successful analysis)  
**Success Rate:** 99%+ (assuming COS is accessible)

---

## Code Changes Overview

### File: `ImageAnalysisServiceImpl.java`

**Remove (Lines ~440-620):**
```java
// REMOVE: Local file download
private File downloadToLocalFile(String imageUrl, String mimeType) { ... }

// REMOVE: File URI creation  
private String createFileUri(File file) { ... }

// REMOVE: Extension detection
private String getExtensionFromMimeType(String mimeType) { ... }

// REMOVE: Cleanup logic
private void cleanupTempFiles(List<File> tempFiles) { ... }

// REMOVE: Startup cleanup
@PostConstruct
public void init() { ... }
```

**Simplify (Lines ~110-180):**
```java
// OLD:
File tempFile = downloadToLocalFile(imageUrl, mimeType);
tempFiles.add(tempFile);
String fileUri = createFileUri(tempFile);
ImageContent imageContent = ImageContent.from(fileUri);

// NEW:
// Validate URL
validateImageUrl(imageUrl);

// Use URL directly
ImageContent imageContent = ImageContent.from(imageUrl);
```

**Add:**
```java
/**
 * Validate image URL format and accessibility
 */
private void validateImageUrl(String imageUrl) {
    if (StrUtil.isBlank(imageUrl)) {
        throw ImageProcessingException.invalidUrl("Image URL is blank");
    }
    
    if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
        throw ImageProcessingException.invalidUrl(
            "Image URL must be HTTP/HTTPS, got: " + imageUrl);
    }
    
    log.debug("Validated image URL: {}", imageUrl);
}
```

### Removed Dependencies

**No longer needed:**
- `java.io.File`
- `java.io.FileOutputStream`
- `java.util.UUID` (for temp file names)
- `@PostConstruct` annotation
- Temporary directory configuration (`app.temp-dir`)

---

## Testing Strategy

### Unit Tests

**Test Cases:**
1. **Valid HTTP URL** → Should create ImageContent successfully
2. **Valid HTTPS URL** → Should create ImageContent successfully
3. **Invalid file:// URL** → Should throw ImageProcessingException
4. **Invalid ftp:// URL** → Should throw ImageProcessingException
5. **Null URL** → Should throw ImageProcessingException
6. **Empty URL** → Should throw ImageProcessingException

### Integration Tests

**Scenario 1: Single Image Analysis**
```
GIVEN: User uploads 1 image to COS
WHEN: User sends message with image
THEN: Vision model analyzes successfully
  AND: Returns detailed description
  AND: Code generation proceeds
```

**Scenario 2: Multiple Images Analysis**
```
GIVEN: User uploads 5 images to COS
WHEN: User sends message with all images
THEN: Vision model analyzes all 5 images
  AND: Returns combined analysis
  AND: Code generation uses all context
```

**Scenario 3: COS URL Inaccessible**
```
GIVEN: COS URL returns 403/404
WHEN: Vision model tries to fetch
THEN: Qwen-VL-Max returns error
  AND: System logs clear error message
  AND: User sees helpful error (not generic failure)
```

### Manual Testing Checklist

- [ ] Upload small image (< 1MB) → Verify analysis succeeds
- [ ] Upload large image (5-10MB) → Verify analysis succeeds
- [ ] Upload 10 images → Verify all analyzed
- [ ] Check logs → No `file://` URIs present
- [ ] Check logs → COS HTTP URLs logged
- [ ] Check disk → No temp files created
- [ ] Restart server → No orphaned files
- [ ] Generate code from image → Verify quality

---

## Rollback Plan

### If Vision Model Still Fails

**Debug Steps:**
1. Check COS URL accessibility:
   ```bash
   curl -I https://your-cos-domain.com/image.jpg
   ```
2. Verify Qwen-VL-Max can reach COS:
   - Test with public image URL (e.g., `https://example.com/test.jpg`)
3. Check vision model configuration:
   - Model name: `qwen-vl-max`
   - API key valid
   - Quota not exceeded

### If Need to Revert

**Revert Command:**
```bash
git revert <commit-hash>
```

**Alternative:** Switch to base64 encoding temporarily while investigating COS access issues.

---

## Performance Impact

### Metrics Comparison

| Metric | Before (File URI) | After (COS URL) | Improvement |
|--------|-------------------|-----------------|-------------|
| **Download Time** | 5-10s | 0s | ✅ -100% |
| **Disk I/O** | Yes (10MB) | No | ✅ Eliminated |
| **Temp Files** | Yes | No | ✅ Eliminated |
| **Cleanup Time** | 10-50ms | 0s | ✅ -100% |
| **Code Complexity** | 620 lines | 420 lines | ✅ -32% |
| **Success Rate** | 0% | 99%+ | ✅ +∞ |
| **Total Latency** | 15-25s | 5-15s | ✅ -40% |

---

## Security Considerations

### COS URL Privacy

**Current State:**
- COS URLs are **publicly readable** (already configured for this app)
- No sensitive data in image URLs (UUIDs used for filenames)
- COS bucket has appropriate CORS and access policies

**Validation:**
- If COS URLs were private, vision model couldn't fetch them
- Since vision model needs access, public URLs are required
- This is standard architecture for cloud vision APIs

### Alternative (If Privacy Required)

If images contained sensitive data:
1. Use signed URLs with short expiration (e.g., 5 minutes)
2. Generate signed URL just before vision API call
3. Tencent COS supports temporary signed URLs

**Not needed for current use case** (website design mockups are not sensitive).

---

## Monitoring & Observability

### Key Metrics to Track

1. **Vision Analysis Success Rate:**
   ```java
   log.info("Vision analysis completed: success={}, imageCount={}, duration={}ms", 
            success, imageCount, duration);
   ```

2. **URL Validation Failures:**
   ```java
   log.warn("Invalid image URL rejected: url={}, reason={}", 
            imageUrl, reason);
   ```

3. **Vision API Response Time:**
   ```java
   log.info("Vision API call: imageCount={}, responseTime={}ms", 
            imageCount, responseTime);
   ```

### Alerts

- **Alert:** If vision analysis success rate drops below 95%
- **Alert:** If average response time exceeds 30s
- **Alert:** If URL validation rejection rate exceeds 5%

---

## Conclusion

This fix addresses the **fundamental architectural mismatch** between cloud APIs and local file access. By using COS URLs directly, we:

1. ✅ **Fix the immediate problem** (vision model can now access images)
2. ✅ **Improve performance** (no unnecessary downloads)
3. ✅ **Simplify code** (remove 200+ lines of file handling)
4. ✅ **Reduce disk I/O** (no temp files)
5. ✅ **Align with cloud architecture** (cloud-to-cloud communication)

The solution is **simple, fast, and reliable** - exactly what's needed to unblock users.
