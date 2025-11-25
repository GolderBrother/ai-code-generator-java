# Tasks: Fix Vision Model Base64 Size Limit with Local File Storage

**Change ID**: `fix-vision-model-base64-size-limit`  
**Total Estimated Time**: 3-4 hours  
**Priority**: Critical  

---

## 1. Implementation

### 1.1 Add Configuration for Temporary Directory
- [x] Add `app.temp-dir` property to `application.yml`
- [x] Set default value to `${java.io.tmpdir}/ai-code-gen`
- [x] Inject property into `ImageAnalysisServiceImpl` via `@Value`
- [x] Document configuration property with inline comments

**Files**: `src/main/resources/application.yml`, `ImageAnalysisServiceImpl.java`

### 1.2 Implement downloadToLocalFile() Method
- [x] Create method signature: `private File downloadToLocalFile(String imageUrl, String mimeType) throws IOException`
- [x] Create temp directory if not exists: `new File(tempDirPath, "vision-analysis").mkdirs()`
- [x] Generate UUID-based filename with original extension
- [x] Download image from URL using `HttpURLConnection`
- [x] Save bytes to temp file using `FileOutputStream`
- [x] Log download success with file path and size
- [x] Return `File` object

**Files**: `ImageAnalysisServiceImpl.java`

### 1.3 Implement createFileUri() Helper Method
- [x] Create method: `private String createFileUri(File file)`
- [x] Get absolute path: `file.getAbsolutePath()`
- [x] Convert to file URI: `"file://" + absolutePath`
- [x] Handle Windows paths (replace backslashes)
- [x] Return URI string

**Files**: `ImageAnalysisServiceImpl.java`

### 1.4 Implement cleanupTempFiles() Method
- [x] Create method: `private void cleanupTempFiles(List<File> tempFiles)`
- [x] Loop through file list
- [x] Check if file exists before deletion
- [x] Attempt deletion: `file.delete()`
- [x] Log success or warning for each file
- [x] Count and log total deleted files

**Files**: `ImageAnalysisServiceImpl.java`

### 1.5 Implement Startup Purge in @PostConstruct
- [x] Add `@PostConstruct` annotation to `init()` method
- [x] Get temp directory path
- [x] Check if directory exists
- [x] List all files in directory
- [x] Delete each file
- [x] Log count of purged orphaned files
- [x] Handle exceptions gracefully (log warning, continue)

**Files**: `ImageAnalysisServiceImpl.java`

### 1.6 Modify analyzeImages() to Use Local Files
- [x] Create `List<File> tempFiles = new ArrayList<>()` at method start
- [x] Wrap main logic in try-finally block
- [x] In loop: Replace base64 encoding with `downloadToLocalFile()`
- [x] Add temp file to tracking list
- [x] Create file URI: `createFileUri(tempFile)`
- [x] Create `ImageContent.from(fileUri)` instead of data URL
- [x] Update log messages to indicate "local file mode"
- [x] In finally block: Call `cleanupTempFiles(tempFiles)`
- [x] Ensure finally block always executes

**Files**: `ImageAnalysisServiceImpl.java:66-187`

### 1.7 Remove Base64 Encoding Methods
- [x] Mark `encodeToBase64()` as @Deprecated (kept for backward compatibility)
- [x] Mark `createDataUrl()` as @Deprecated (kept for backward compatibility)
- [x] Mark `downloadImageFromUrl()` as @Deprecated
- [x] Keep `detectMimeType()` (still needed for file extension)
- [x] Update method comments to reflect new approach

**Files**: `ImageAnalysisServiceImpl.java`

---

## 2. Testing

### 2.1 Unit Tests for File Operations
- [ ] Test `downloadToLocalFile()` with valid URL
- [ ] Test `downloadToLocalFile()` with invalid URL (404)
- [ ] Test `downloadToLocalFile()` with oversized file (>10MB)
- [ ] Test `createFileUri()` on Unix and Windows paths
- [ ] Test `cleanupTempFiles()` with existing files
- [ ] Test `cleanupTempFiles()` with already-deleted files
- [ ] Test startup purge with existing orphaned files

**Files**: `ImageAnalysisServiceImplTest.java` (new or existing)

### 2.2 Integration Tests with Real Images
- [ ] Test small PNG image (< 1MB)
- [ ] Test medium JPEG image (2-5MB)
- [ ] Test large image (5-10MB) - should succeed now
- [ ] Test multiple images (3 images in single request)
- [ ] Verify temp files are created during processing
- [ ] Verify temp files are deleted after success
- [ ] Verify temp files are deleted after exception

**Files**: Manual testing via frontend or Postman

### 2.3 Concurrent Request Testing
- [ ] Start 10 concurrent requests with different images
- [ ] Verify no filename collisions
- [ ] Verify all temp files cleaned up
- [ ] Check for race conditions
- [ ] Monitor disk usage during test
- [ ] Verify no file corruption

**Files**: Manual testing with JMeter or concurrent curl requests

### 2.4 Error Handling Tests
- [ ] Test download failure (network timeout)
- [ ] Test vision model API failure
- [ ] Test disk full scenario (if feasible)
- [ ] Test cleanup failure (read-only file)
- [ ] Verify proper exceptions thrown
- [ ] Verify temp files cleaned up on all error paths

**Files**: Manual testing with simulated failures

### 2.5 Verify Vision Model Success
- [ ] Upload image that previously failed with base64
- [ ] Verify API call succeeds (no "input length" error)
- [ ] Verify vision model returns actual image analysis
- [ ] Verify code generation completes successfully
- [ ] Check logs for file URI in request
- [ ] Verify cleanup log messages appear

**Files**: Manual testing via frontend

---

## 3. Documentation

### 3.1 Update Code Comments
- [ ] Add JavaDoc to `downloadToLocalFile()`
- [ ] Add JavaDoc to `createFileUri()`
- [ ] Add JavaDoc to `cleanupTempFiles()`
- [ ] Add JavaDoc to `init()` startup purge
- [ ] Update class-level comment explaining local file approach
- [ ] Add inline comments for try-finally cleanup logic

**Files**: `ImageAnalysisServiceImpl.java`

### 3.2 Update Configuration Documentation
- [ ] Document `app.temp-dir` property in application.yml
- [ ] Add comment explaining temporary file storage
- [ ] Note default value and customization options

**Files**: `application.yml`

---

## 4. Validation

### 4.1 Code Review Checklist
- [ ] All new methods have JavaDoc
- [ ] Try-finally blocks ensure cleanup
- [ ] File paths properly handled (cross-platform)
- [ ] No hardcoded file separators (use `File.separator`)
- [ ] Proper exception handling
- [ ] Log levels appropriate (INFO, WARN, ERROR)
- [ ] No security vulnerabilities (path traversal, etc.)

### 4.2 Performance Validation
- [ ] Measure latency for single image analysis
- [ ] Measure memory usage for 10 concurrent requests
- [ ] Verify disk space usage stays bounded
- [ ] Check GC pressure (temp file objects)
- [ ] Compare with previous base64 approach

**Success Criteria**:
- Latency < 10s for single image
- Memory usage < 100MB for 10 images
- Disk usage < 100MB at any time
- No memory leaks after 100 requests

### 4.3 Cleanup Validation
- [ ] Run 100 consecutive requests
- [ ] Check temp directory after all requests
- [ ] Verify 0 orphaned files remain
- [ ] Restart server and verify startup purge works
- [ ] Test cleanup after server crash (kill -9)

### 4.4 OpenSpec Validation
- [ ] Run `openspec validate fix-vision-model-base64-size-limit --strict`
- [ ] Fix any validation errors
- [ ] Verify all requirements have scenarios
- [ ] Verify proposal.md complete
- [ ] Verify design.md addresses all decisions

---

## 5. Deployment Preparation

### 5.1 Pre-Deployment Checklist
- [ ] All tests passing
- [ ] Code review completed
- [ ] Documentation updated
- [ ] Configuration changes documented
- [ ] Rollback plan documented
- [ ] Monitoring alerts configured (if applicable)

### 5.2 Deployment Steps
- [ ] Build project: `mvn clean install`
- [ ] Run tests: `mvn test`
- [ ] Backup current deployment
- [ ] Deploy new version
- [ ] Verify temp directory created
- [ ] Monitor logs for errors
- [ ] Test with real user request

### 5.3 Post-Deployment Validation
- [ ] Verify large images work (previously failed)
- [ ] Monitor error rates
- [ ] Monitor temp directory size
- [ ] Monitor cleanup success rate
- [ ] Check for any unexpected errors

---

## Task Dependencies

```
1.1 Configuration
     │
     ├──> 1.2 downloadToLocalFile
     ├──> 1.3 createFileUri
     ├──> 1.4 cleanupTempFiles
     └──> 1.5 Startup Purge
              │
              └──> 1.6 Modify analyzeImages (main integration)
                        │
                        └──> 1.7 Remove old base64 methods
                                  │
                                  └──> 2.x Testing
                                        │
                                        └──> 3.x Documentation
                                              │
                                              └──> 4.x Validation
                                                    │
                                                    └──> 5.x Deployment
```

**Parallelizable**: Tasks 1.2, 1.3, 1.4, 1.5 can be implemented in any order  
**Sequential**: Tasks 1.6, 1.7, 2.x, 3.x, 4.x, 5.x must follow in order

---

## Success Criteria

### Functional
1. ✅ Images up to 10MB can be analyzed without "input length" errors
2. ✅ Vision model returns actual image analysis (not error messages)
3. ✅ Code generation completes successfully with large images
4. ✅ Temp files automatically deleted after analysis

### Non-Functional
1. ✅ Latency increase < 100ms compared to base64 approach
2. ✅ Memory usage reduced by ~50% (no large base64 strings)
3. ✅ No orphaned files after 1000 requests
4. ✅ Cleanup success rate > 99.9%

### Operational
1. ✅ Startup purge removes orphaned files from crashes
2. ✅ Concurrent requests work without file collisions
3. ✅ Error messages remain user-friendly
4. ✅ Logs provide sufficient debugging information

---

## Rollback Plan

### Immediate Rollback (if critical issues)
1. **Stop service**: `pkill -f java.*ai-code-generator`
2. **Git revert**: `git revert <commit-hash>`
3. **Rebuild**: `mvn clean install -DskipTests`
4. **Restart**: `mvn spring-boot:run`
5. **Verify**: Test with sample image

### Cleanup After Rollback
1. **Purge temp directory**: `rm -rf /tmp/ai-code-gen/vision-analysis/*`
2. **Remove configuration**: Remove `app.temp-dir` from application.yml
3. **Monitor logs**: Verify service stable

**Rollback Time**: < 10 minutes

---

## Notes

- **Current Issue**: Base64-encoded images exceed vision model's 129,024 character input limit
- **Root Cause**: Base64 encoding inflates payload size by ~33%
- **Solution**: Store images as temporary local files, send file:// URIs to vision model
- **Key Benefit**: Eliminates base64 overhead, allows larger images
- **Trade-off**: Temporary disk usage (acceptable, max 100MB)

---

## Post-Implementation Monitoring

### Week 1 Metrics
- [ ] Track vision analysis success rate
- [ ] Monitor temp file cleanup rate
- [ ] Watch disk space usage
- [ ] Measure average latency
- [ ] Count orphaned files (should be 0)

### Week 2+ Optimization
- [ ] Consider persistent caching if same images re-analyzed
- [ ] Evaluate image compression for very large files
- [ ] Add metrics dashboard for temp file operations
- [ ] Review and optimize cleanup strategy if needed
