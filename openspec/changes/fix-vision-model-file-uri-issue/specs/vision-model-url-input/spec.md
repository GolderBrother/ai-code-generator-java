# Spec: Vision Model URL Input

## Overview
This specification defines the requirements for passing image URLs directly to the vision model API, replacing the broken file URI approach with publicly accessible HTTP/HTTPS URLs from Cloud Object Storage (COS).

---

## ADDED Requirements

### Requirement: Vision model MUST receive HTTP/HTTPS URLs for image analysis
**ID:** `VISION-URL-001`

**Priority**: CRITICAL  
**Status**: New requirement to fix cloud API file access issue

The vision model API SHALL receive publicly accessible HTTP/HTTPS URLs from COS instead of local file:// URIs, enabling the cloud-based API to fetch and analyze images.

#### Scenario: Single image analysis with COS URL
**Given:**
- User has uploaded an image to COS
- COS URL is: `https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/123/abc.jpg`
- Image is publicly readable

**When:**
- Backend retrieves image URL from database
- Backend calls `ImageAnalysisService.analyzeImages([imageId])`

**Then:**
- Image URL SHALL be validated as HTTP/HTTPS format
- `ImageContent.from(cosUrl)` SHALL be created with the COS URL
- Vision model SHALL successfully fetch the image from COS
- Vision model SHALL return detailed analysis (not "无法访问文件" error)
- Analysis result SHALL contain design description

**Acceptance Criteria:**
- No `file://` URIs passed to vision API
- COS URL logged in format: `https://cos.ap-guangzhou.myqcloud.com/...`
- Vision model response contains actual image analysis
- No "无法访问或解析文件" errors

#### Scenario: Multiple images analysis with COS URLs
**Given:**
- User has uploaded 5 images to COS
- All COS URLs are publicly accessible
- URLs stored in `app_image` table

**When:**
- Backend retrieves all image URLs from database
- Backend calls `ImageAnalysisService.analyzeImages([id1, id2, id3, id4, id5])`

**Then:**
- All 5 COS URLs SHALL be validated
- All 5 `ImageContent` objects SHALL be created with COS URLs
- Vision model SHALL fetch all 5 images from COS
- Vision model SHALL return combined analysis covering all images
- No local file downloads SHALL occur

**Acceptance Criteria:**
- 5 COS URLs passed to vision API
- No temporary files created on disk
- Analysis result references all 5 images
- Total latency < 20 seconds (no download overhead)

### Requirement: Image URLs MUST be validated before vision API call
**ID:** `VISION-URL-002`

**Priority**: HIGH  
**Status**: New validation requirement

Image URLs SHALL be validated to ensure they are HTTP/HTTPS format before being passed to the vision model API, providing early failure detection and clear error messages.

#### Scenario: Valid HTTP URL accepted
**Given:**
- Image URL is: `http://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/image.jpg`

**When:**
- `validateImageUrl()` is called with this URL

**Then:**
- Validation SHALL pass without throwing exception
- URL SHALL be logged for debugging
- Image analysis SHALL proceed

**Acceptance Criteria:**
- HTTP URLs accepted
- No exceptions thrown
- Debug log shows: "Validated image URL: http://..."

#### Scenario: Valid HTTPS URL accepted
**Given:**
- Image URL is: `https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/image.jpg`

**When:**
- `validateImageUrl()` is called with this URL

**Then:**
- Validation SHALL pass without throwing exception
- URL SHALL be logged for debugging
- Image analysis SHALL proceed

**Acceptance Criteria:**
- HTTPS URLs accepted (preferred over HTTP)
- No exceptions thrown
- Debug log shows: "Validated image URL: https://..."

#### Scenario: Invalid file:// URL rejected
**Given:**
- Image URL is: `file:///var/folders/tmp/image.jpg`

**When:**
- `validateImageUrl()` is called with this URL

**Then:**
- Validation SHALL throw `ImageProcessingException.invalidUrl()`
- Exception message SHALL be: "Image URL must be HTTP/HTTPS, got: file:///var/folders/tmp/image.jpg"
- Image analysis SHALL NOT proceed
- Error SHALL be propagated to user

**Acceptance Criteria:**
- file:// URLs rejected immediately
- Clear error message displayed
- No vision API call attempted
- User informed URL format is invalid

#### Scenario: Invalid ftp:// URL rejected
**Given:**
- Image URL is: `ftp://server.com/image.jpg`

**When:**
- `validateImageUrl()` is called with this URL

**Then:**
- Validation SHALL throw `ImageProcessingException.invalidUrl()`
- Exception message SHALL be: "Image URL must be HTTP/HTTPS, got: ftp://server.com/image.jpg"
- Image analysis SHALL NOT proceed

**Acceptance Criteria:**
- ftp:// and other protocols rejected
- Early failure before API call
- Clear error message

#### Scenario: Null URL rejected
**Given:**
- Image URL is `null`

**When:**
- `validateImageUrl()` is called with null

**Then:**
- Validation SHALL throw `ImageProcessingException.invalidUrl()`
- Exception message SHALL be: "Image URL is blank"
- No null pointer exceptions

**Acceptance Criteria:**
- Null URLs rejected gracefully
- Meaningful error message
- No NPE

#### Scenario: Empty URL rejected
**Given:**
- Image URL is empty string `""`

**When:**
- `validateImageUrl()` is called with empty string

**Then:**
- Validation SHALL throw `ImageProcessingException.invalidUrl()`
- Exception message SHALL be: "Image URL is blank"

**Acceptance Criteria:**
- Empty URLs rejected
- Same handling as null

---

## REMOVED Requirements

### Requirement: Vision model SHALL use local file URIs (REMOVED)
**ID:** `VISION-FILE-001` (deprecated)

**Previous Behavior:**
- Images downloaded to local temporary directory
- File URIs created with `file://` protocol
- Passed to vision model API

**Reason for Removal:**
- Cloud-based vision APIs cannot access local filesystem
- Caused "无法访问文件" errors
- Unnecessary disk I/O overhead

**Status**: Removed - replaced by `VISION-URL-001`

### Requirement: Temporary files MUST be cleaned up (REMOVED)
**ID:** `VISION-FILE-002` (deprecated)

**Previous Behavior:**
- Temporary files created in `/tmp/ai-code-gen/vision-analysis/`
- Cleanup in finally blocks
- Startup cleanup for orphaned files

**Reason for Removal:**
- No longer creating temporary files
- Cleanup logic no longer needed
- Simplifies codebase

**Status**: Removed - no longer applicable

---

## MODIFIED Requirements

### Requirement: ImageContent MUST be created from HTTP/HTTPS URLs
**ID:** `VISION-URL-003`

**Previous Behavior:**
- Created from file URIs: `ImageContent.from("file:///tmp/uuid.jpg")`
- Resulted in "无法访问文件" errors

**New Behavior:**
The `ImageContent` object SHALL be created directly from COS HTTP/HTTPS URLs instead of local file URIs.

#### Scenario: ImageContent creation with COS URL
**Given:**
- Image uploaded to COS
- COS URL: `https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/123/test.jpg`

**When:**
- `ImageContent.from(cosUrl)` is called

**Then:**
- `ImageContent` object SHALL be created successfully
- Internal representation SHALL use the COS URL
- No file system access SHALL occur
- Object ready to be added to UserMessage

**Acceptance Criteria:**
- ImageContent contains COS URL
- No file download triggered
- No temporary files created
- Memory footprint minimal (just URL string)

---

## Implementation Notes

### Backend Changes Required

**File:** `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`

**Remove methods:**
- `downloadToLocalFile(String imageUrl, String mimeType)`
- `createFileUri(File file)`
- `getExtensionFromMimeType(String mimeType)`
- `cleanupTempFiles(List<File> tempFiles)`
- `init()` (@PostConstruct method)

**Add method:**
```java
/**
 * Validate image URL format
 * @param imageUrl COS image URL
 * @throws ImageProcessingException if URL is invalid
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

**Modify method:** `analyzeImages(List<Long> imageIds)`
```java
// OLD (lines 140-162):
String mimeType = detectMimeType(imageUrl);
File tempFile = downloadToLocalFile(imageUrl, mimeType);
tempFiles.add(tempFile);
String fileUri = createFileUri(tempFile);
ImageContent imageContent = ImageContent.from(fileUri);

// NEW:
validateImageUrl(imageUrl);
ImageContent imageContent = ImageContent.from(imageUrl);
```

### Configuration Changes

**Remove from `application.yml`:**
```yaml
app:
  temp-dir: ${java.io.tmpdir}/ai-code-gen  # No longer needed
```

### Error Messages

**Before:**
```
下载图片到本地文件失败: url=https://..., error=Connection timeout
图片下载成功: url=https://..., localFile=/tmp/uuid.jpg, size=2048576 bytes
Vision analysis failed: 无法访问或解析文件 file:///tmp/uuid.jpg
```

**After:**
```
Validated image URL: https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/...
Vision analysis completed: imageIds=[52], duration=8503ms, resultLength=4509
```

### Logging Enhancements

**Add:**
```java
log.info("使用COS URL进行图片分析: url={}, imageId={}", imageUrl, image.getId());
```

**Remove:**
```java
log.info("下载图片到本地文件: url={}, mimeType={}", imageUrl, mimeType);
log.info("图片下载成功: url={}, localFile={}, size={} bytes", ...);
log.info("创建文件URI: {} -> {}", absolutePath, fileUri);
log.info("临时文件清理完成: 成功={}, 失败={}, 总数={}", ...);
```

---

## Testing Requirements

### Unit Tests

**File:** `ImageAnalysisServiceImplTest.java`

**Tests to Add:**
1. `testValidateHttpUrl()` - Verify HTTP URLs accepted
2. `testValidateHttpsUrl()` - Verify HTTPS URLs accepted
3. `testValidateFileUrlRejected()` - Verify file:// URLs rejected
4. `testValidateFtpUrlRejected()` - Verify ftp:// URLs rejected
5. `testValidateNullUrlRejected()` - Verify null URLs rejected
6. `testValidateEmptyUrlRejected()` - Verify empty URLs rejected

**Tests to Remove:**
1. `testDownloadToLocalFile()` - No longer applicable
2. `testCreateFileUri()` - No longer applicable
3. `testCleanupTempFiles()` - No longer applicable
4. `testStartupCleanup()` - No longer applicable

### Integration Tests

**Test Scenario 1: End-to-end with real COS URL**
```
1. Upload test image to COS
2. Store URL in app_image table
3. Call analyzeImages([imageId])
4. Verify: No file:// in logs
5. Verify: COS URL in logs
6. Verify: Analysis result is valid
7. Verify: No temp files on disk
```

**Test Scenario 2: Multiple images**
```
1. Upload 5 test images to COS
2. Store URLs in app_image table
3. Call analyzeImages([id1, id2, id3, id4, id5])
4. Verify: All 5 COS URLs used
5. Verify: Analysis covers all 5 images
6. Verify: No temp files created
```

### Manual Testing

- [ ] Upload image via frontend
- [ ] Check database for COS URL
- [ ] Trigger image analysis
- [ ] Verify vision model returns valid analysis
- [ ] Check logs for COS URL (not file://)
- [ ] Verify no temp files in `/tmp/ai-code-gen/`
- [ ] Generate code using image
- [ ] Verify code quality

---

## Performance Expectations

| Metric | Expected Value |
|--------|----------------|
| URL validation time | < 1ms |
| No download overhead | 0s (previously 5-10s) |
| Vision API response time | 5-15s (unchanged) |
| Total image analysis time | 5-16s (40% faster) |
| Disk I/O | 0 operations |
| Temp file cleanup time | 0s (no files) |
| Memory usage per request | < 10KB (just URLs) |

---

## Monitoring Metrics

**Track:**
1. Vision analysis success rate (target: >99%)
2. Average response time (target: <15s)
3. URL validation rejection rate (target: <1%)
4. Temp file count on disk (target: 0)

**Alerts:**
- Alert if success rate drops below 95%
- Alert if average response time exceeds 30s
- Alert if temp files detected on disk (indicates regression)

---

## Security Considerations

### COS URL Access

**Current:**
- COS URLs are publicly readable (required for vision API access)
- No sensitive data in URLs (UUIDs for filenames)
- Standard cloud-to-cloud communication pattern

**Future Enhancement (if needed):**
- If privacy required, use COS signed URLs with short expiration
- Generate signed URL just before vision API call
- Tencent COS supports temporary access signatures

**Not needed for current use case** (design mockups are not sensitive).

---

## Backward Compatibility

### API Compatibility
- ✅ External REST API unchanged
- ✅ Frontend integration unchanged
- ✅ Database schema unchanged

### Internal Compatibility
- ⚠️ `ImageAnalysisService` implementation changed (internal only)
- ✅ Error handling interfaces unchanged
- ✅ Logging format improved (more informative)

---

## Rollback Plan

### If Vision Model Still Fails

**Debug Steps:**
1. Verify COS URL accessibility: `curl -I <COS_URL>`
2. Check vision model config (API key, model name)
3. Test with known-good public image URL
4. Check quota/rate limits

### Revert Strategy

```bash
# Revert to previous commit
git revert <commit-hash>

# OR switch to base64 temporarily
# (while investigating COS access issues)
```

---

## Related Specs

- **Reverts**: `fix-vision-model-base64-size-limit` (file approach)
- **Builds on**: `switch-vision-model-url-support` (Qwen-VL-Max URL capability)
- **Complements**: `fix-timeout-and-guardrail-limits` (timeout handling)

---

## References

- Qwen-VL-Max documentation: Supports HTTP/HTTPS image URLs
- Tencent COS documentation: Public URL access configuration
- LangChain4j ImageContent: Accepts URL strings
- Error log: `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/image-to-code.log`
