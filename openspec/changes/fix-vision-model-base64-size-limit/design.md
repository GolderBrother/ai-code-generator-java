# Design: Fix Vision Model Base64 Size Limit with Local File Storage

**Change ID**: `fix-vision-model-base64-size-limit`  
**Created**: 2025-11-24  

---

## Context

### Current Problem
The vision model API (qwen-vl-max via DashScope) has a strict input length limit of 129,024 characters. When images are base64-encoded:
- Original image: 400KB
- Base64 encoded: ~533KB (33% increase)
- With data URL prefix and JSON wrapping: exceeds limit

### Error Details
```
400 Bad Request: {
  error: {
    message: "Range of input length should be [1, 129024]",
    type: "invalid_request_error",
    code: "invalid_parameter_error"
  }
}
```

### Root Cause
The current implementation downloads images to memory and converts them to base64 strings, which significantly inflates the payload size when sent to the vision model API.

---

## Goals / Non-Goals

### Goals
1. Support analyzing images up to 10MB without exceeding API limits
2. Maintain secure handling of temporary files
3. Ensure automatic cleanup prevents disk space accumulation
4. Preserve existing error handling and retry logic
5. Keep the change transparent to external API consumers

### Non-Goals
- Implementing persistent image caching (future optimization)
- Supporting image compression or resizing (maintains quality)
- Changing external REST API contracts
- Optimizing for extremely large images (>10MB, already rejected)

---

## Decisions

### Decision 1: Local File Storage Instead of Base64

**Choice**: Store downloaded images as temporary local files and pass file paths to vision model

**Rationale**:
- **Eliminates base64 overhead**: Reduces payload size by 33%
- **Native file support**: LangChain4j `ImageContent.from(URI)` supports `file://` URIs
- **Simpler implementation**: No encoding/decoding logic needed
- **Better performance**: Avoids CPU cycles for base64 encoding

**Alternatives Considered**:
1. **Image compression before base64**
   - Pro: Reduces size
   - Con: Degrades quality, adds processing time, uncertain compression ratio
   - Rejected: Quality degradation may affect vision model accuracy

2. **Chunked/streaming upload**
   - Pro: Could handle larger files
   - Con: API doesn't support chunking, complex implementation
   - Rejected: API limitation, not feasible

3. **External file hosting**
   - Pro: No local storage needed
   - Con: Already tried (COS URLs don't work), adds latency
   - Rejected: Already proven not to work with this vision model

### Decision 2: Temporary Directory Structure

**Choice**: Use dedicated temp directory with UUID-based filenames

**Structure**:
```
${app.temp-dir}/vision-analysis/
├── <uuid1>.png
├── <uuid2>.jpg
└── <uuid3>.jpeg
```

**Rationale**:
- **Isolation**: Separate from system temp to avoid conflicts
- **Uniqueness**: UUID prevents concurrent request collisions
- **Extension preservation**: Maintains MIME type for vision model
- **Easy cleanup**: Can purge entire directory on startup

**Configuration**:
```yaml
app:
  temp-dir: ${java.io.tmpdir}/ai-code-gen
```

### Decision 3: Cleanup Strategy

**Choice**: Immediate cleanup in try-finally block + startup purge

**Implementation**:
```java
File tempFile = null;
try {
    tempFile = downloadToLocalFile(imageUrl);
    String result = analyzeImageFromFile(tempFile);
    return result;
} finally {
    if (tempFile != null && tempFile.exists()) {
        tempFile.delete();
        log.info("Cleaned up temp file: {}", tempFile.getPath());
    }
}
```

**Rationale**:
- **Guaranteed cleanup**: Finally block executes even on exception
- **Fail-safe**: Startup purge handles orphaned files from crashes
- **No leaks**: Prevents disk space accumulation
- **Simple**: No background cleanup threads needed

**Startup Purge**:
```java
@PostConstruct
public void init() {
    File tempDir = new File(tempDirPath, "vision-analysis");
    if (tempDir.exists()) {
        FileUtil.clean(tempDir);
        log.info("Purged {} orphaned temp files from previous runs", count);
    }
}
```

### Decision 4: File Naming Convention

**Choice**: `{uuid}.{originalExtension}`

**Example**: `7a3f9e2c-4b1d-4a5e-8c3f-2d1e4f5a6b7c.png`

**Rationale**:
- **UUID**: Globally unique, prevents collisions
- **Extension preservation**: Vision model may use for format detection
- **No timestamp**: UUIDs already provide uniqueness, timestamps add complexity
- **No user data**: Avoids including image IDs or URLs in filename (privacy)

---

## Technical Design

### Component Architecture

```
┌─────────────────────────────────────────────────┐
│         ImageAnalysisService                    │
│  ┌───────────────────────────────────────────┐  │
│  │ analyzeImages(List<Long> imageIds)        │  │
│  │   ├─> Loop each image                     │  │
│  │   │    ├─> downloadToLocalFile()          │  │
│  │   │    └─> Add file:// URI to contents    │  │
│  │   ├─> Build UserMessage with file URIs    │  │
│  │   ├─> Call VisionAnalysisService          │  │
│  │   └─> Cleanup temp files (finally)        │  │
│  └───────────────────────────────────────────┘  │
└─────────────────────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────┐
│       VisionAnalysisService (LangChain4j)       │
│  ┌───────────────────────────────────────────┐  │
│  │ analyzeImage(UserMessage)                 │  │
│  │   └─> Send to DashScope API with         │  │
│  │       ImageContent.from(file:// URI)      │  │
│  └───────────────────────────────────────────┘  │
└─────────────────────────────────────────────────┘
```

### Modified Method Flow

**Before** (Base64):
```
1. Download image → byte[]
2. Encode to base64 → String
3. Create data URL → "data:image/png;base64,..."
4. ImageContent.from(dataUrl)
5. Send to vision model
```

**After** (Local File):
```
1. Download image → save to temp file
2. Get file URI → "file:///tmp/ai-code-gen/vision-analysis/uuid.png"
3. ImageContent.from(fileUri)
4. Send to vision model
5. Delete temp file (finally block)
```

### File Lifecycle

```
Request Start
     │
     ├─> Download from COS
     │      └─> Save to /tmp/ai-code-gen/vision-analysis/{uuid}.{ext}
     │
     ├─> Build UserMessage with file:// URI
     │
     ├─> Call Vision Model
     │      └─> Model reads from local file
     │
     ├─> Get Analysis Result
     │
     └─> [FINALLY] Delete temp file
            └─> Success or Exception → file always deleted
```

### Error Handling

**Error Scenarios**:
1. **Download fails** → No temp file created, throw exception (existing behavior)
2. **Vision model fails** → Temp file deleted in finally, exception propagated
3. **Cleanup fails** → Log warning, continue (non-critical)
4. **Disk full** → IOException during save, throw ImageProcessingException

**Cleanup Guarantee**:
```java
List<File> tempFiles = new ArrayList<>();
try {
    for (AppImage image : images) {
        File tempFile = downloadToLocalFile(image.getImageUrl());
        tempFiles.add(tempFile);
        // ... build message
    }
    String result = visionAnalysisService.analyzeImage(userMessage);
    return result;
} finally {
    // Guaranteed cleanup even on exception
    for (File file : tempFiles) {
        if (file != null && file.exists()) {
            boolean deleted = file.delete();
            if (!deleted) {
                log.warn("Failed to delete temp file: {}", file.getPath());
            }
        }
    }
}
```

---

## Data Flow

### Request Processing

```
HTTP POST /app/chat/genCodeWithImages
     │
     ├─> AppServiceImpl.chatToGenCodeWithImages()
     │      └─> ImageAnalysisService.analyzeImages(imageIds)
     │             │
     │             ├─> For each imageId:
     │             │      ├─> Get AppImage from DB
     │             │      ├─> Download COS URL → temp file
     │             │      └─> Create ImageContent with file URI
     │             │
     │             ├─> Build UserMessage
     │             ├─> VisionAnalysisService.analyzeImage()
     │             │      └─> LangChain4j sends file:// URI to DashScope
     │             │
     │             └─> [FINALLY] Delete all temp files
     │
     └─> Return vision analysis result
```

### File Operations

```
downloadToLocalFile(imageUrl):
  1. Create temp dir if not exists
  2. Generate UUID filename
  3. Download from URL via HttpURLConnection
  4. Save to temp file with proper extension
  5. Return File object

createFileUri(file):
  1. Get absolute path
  2. Convert to URI: file:///absolute/path/uuid.png
  3. Return URI string

cleanupTempFiles(files):
  1. For each file in list
  2. Check file exists
  3. Delete file
  4. Log success/failure
```

---

## Risks / Trade-offs

### Risk 1: Disk Space Exhaustion

**Risk**: Many concurrent requests create temp files faster than cleanup

**Impact**: Medium  
**Likelihood**: Low  

**Mitigation**:
- 10MB max file size limit (already enforced)
- Immediate cleanup in finally blocks
- Startup purge removes orphaned files
- Monitor disk usage via actuator metrics

**Calculation**:
- Max file size: 10MB
- Typical file: 1-3MB
- Concurrent requests: ~10
- Max disk usage: 100MB (acceptable)

### Risk 2: Cleanup Failure Leaves Orphaned Files

**Risk**: Exception during cleanup or server crash leaves temp files

**Impact**: Low (disk space)  
**Likelihood**: Low  

**Mitigation**:
- Startup purge (@PostConstruct initialization)
- Separate temp directory for easy identification
- Monitor temp directory size
- Optional: Scheduled cleanup task (future enhancement)

### Risk 3: Concurrent Requests Create Same Filename

**Risk**: UUID collision (extremely unlikely)

**Impact**: High (file overwrite, data corruption)  
**Likelihood**: Negligible (1 in 2^122)  

**Mitigation**:
- UUID v4 provides sufficient uniqueness
- Append timestamp if paranoid: `{uuid}_{timestamp}.{ext}`
- Monitor for file write conflicts

### Risk 4: Security - Temp Files Readable by Other Processes

**Risk**: Sensitive image data exposed in temp directory

**Impact**: Low (images already public on COS)  
**Likelihood**: Low  

**Mitigation**:
- Set file permissions: `Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"))`
- Use system temp directory (inherits OS security)
- Immediate cleanup minimizes exposure window
- Images are already public on COS (no additional risk)

---

## Migration Plan

### Implementation Steps

1. **Add Configuration** (5 min)
   - Add `app.temp-dir` property to `application.yml`
   - Default to `${java.io.tmpdir}/ai-code-gen`

2. **Implement File Storage** (30 min)
   - Add `downloadToLocalFile()` method
   - Add `createFileUri()` helper
   - Add `cleanupTempFiles()` method
   - Add `@PostConstruct` startup purge

3. **Update Image Analysis** (30 min)
   - Modify `analyzeImages()` to use temp files
   - Replace base64 logic with file URIs
   - Add try-finally for guaranteed cleanup

4. **Update Vision Service** (15 min)
   - Verify `ImageContent.from(URI)` supports `file://`
   - Test with local file paths

5. **Testing** (1 hour)
   - Test with small images (< 1MB)
   - Test with large images (5-10MB)
   - Test concurrent requests
   - Verify cleanup works
   - Test error scenarios

6. **Monitoring** (15 min)
   - Add metrics for temp file count
   - Add disk usage alerts
   - Log cleanup statistics

### Rollback Plan

**If file-based approach fails**:

1. **Immediate Rollback** (5 min):
   ```bash
   git revert <commit-hash>
   mvn spring-boot:run
   ```

2. **Cleanup**:
   - Manually purge temp directory
   - Remove `app.temp-dir` configuration

3. **Alternative**:
   - Implement image resizing/compression
   - Switch to different vision model with higher limits
   - Require users to upload smaller images

**Rollback Testing**:
- Verify temp directory cleanup
- Verify service starts correctly
- Verify existing error behavior restored

---

## Open Questions

### Q1: Should we implement image caching to avoid re-downloading?

**Context**: Same image might be analyzed multiple times

**Options**:
1. **No caching** (current proposal) - Simple, no cache invalidation issues
2. **Temporary caching** - Cache for session duration, more complex
3. **Persistent caching** - Cache indefinitely, requires cache management

**Decision**: Start with no caching (simplicity first). Add caching later if performance data shows benefit.

### Q2: Should we support external file:// URIs directly from clients?

**Context**: Clients could provide local file paths instead of uploading

**Options**:
1. **No** (current) - Server downloads from COS URLs only
2. **Yes** - Accept file:// URIs from clients

**Decision**: No. Security risk (arbitrary file access), not aligned with current flow.

### Q3: Should we compress images before saving?

**Context**: Could reduce disk usage and potentially model input size

**Options**:
1. **No compression** (current) - Preserves quality
2. **Lossy compression** (JPEG quality 85%) - Smaller files
3. **Lossless compression** (PNG optimization) - Moderate savings

**Decision**: No compression for now. Preserve image quality for best vision model accuracy. Revisit if disk space becomes an issue.

---

## Performance Estimates

### Time Breakdown (Single Image, 2MB)

| Operation | Before (Base64) | After (Local File) | Delta |
|-----------|----------------|-------------------|-------|
| Download | 500ms | 500ms | 0ms |
| Encode/Save | 50ms | 100ms | +50ms |
| API Call | 3000ms | 2800ms | -200ms (smaller payload) |
| Cleanup | 0ms | 10ms | +10ms |
| **Total** | **3550ms** | **3410ms** | **-140ms** |

### Memory Usage (3 Images, 2MB each)

| Metric | Before (Base64) | After (Local File) | Delta |
|--------|----------------|-------------------|-------|
| Heap Memory | ~20MB | ~10MB | -50% |
| Disk Space | 0MB | 6MB (temp) | +6MB |
| Peak Memory | 25MB | 12MB | -52% |

**Benefits**:
- Lower memory usage (no large base64 strings)
- Slightly faster API calls (smaller JSON payload)
- Better garbage collection (fewer large string allocations)

**Trade-offs**:
- Temporary disk space usage (acceptable)
- Additional file I/O operations (negligible)

---

## Success Metrics

### Functional Requirements
1. ✅ Images up to 10MB can be analyzed without "input length" errors
2. ✅ Temp files are deleted within 1 second of analysis completion
3. ✅ No orphaned files after 100 consecutive requests
4. ✅ Concurrent requests (10 simultaneous) work without file conflicts

### Performance Requirements
1. ✅ Latency increase < 100ms per image
2. ✅ Memory usage < 50MB for analyzing 10 images
3. ✅ Disk usage < 100MB at any time

### Reliability Requirements
1. ✅ Cleanup success rate > 99.9%
2. ✅ No disk space exhaustion after 1000 requests
3. ✅ Startup purge clears all orphaned files
4. ✅ Error handling maintains existing behavior

---

## Future Enhancements

### Phase 2 (Optional):
1. **Persistent caching**: Cache analyzed images to avoid re-downloading
2. **Background cleanup**: Scheduled task to purge old files (defense in depth)
3. **Metrics dashboard**: Monitor temp file usage, cleanup rate, disk space
4. **Image optimization**: Automatic resizing for very large images
5. **Alternative storage**: S3/COS temporary buckets instead of local disk

### Phase 3 (Nice to Have):
1. **Direct DashScope SDK**: Bypass LangChain4j for better control
2. **Streaming analysis**: Process images as they download (lower latency)
3. **Multi-model support**: Fallback to different vision models if one fails
4. **Cost optimization**: Batch multiple images in single API call
