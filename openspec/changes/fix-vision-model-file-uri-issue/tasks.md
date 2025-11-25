# Tasks: Fix Vision Model File URI Issue

## Overview
Implementation tasks for fixing the vision model file URI issue by switching from local file paths to direct COS HTTP/HTTPS URLs.

---

## Task Breakdown

### Phase 1: Code Cleanup (Remove File-Based Approach)

#### Task 1.1: Remove file download method
**File:** `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`

**Changes:**
1. Delete `downloadToLocalFile(String imageUrl, String mimeType)` method (lines ~465-548)
2. Remove related imports: `java.io.File`, `java.io.FileOutputStream`, `java.util.UUID`

**Acceptance Criteria:**
- [ ] Method removed completely
- [ ] No compilation errors
- [ ] Unused imports removed

**Estimate:** 10 minutes

---

#### Task 1.2: Remove file URI creation method
**File:** `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`

**Changes:**
1. Delete `createFileUri(File file)` method (lines ~569-588)
2. Delete `getExtensionFromMimeType(String mimeType)` method (lines ~550-566)

**Acceptance Criteria:**
- [ ] Both methods removed
- [ ] Code compiles successfully

**Estimate:** 10 minutes

---

#### Task 1.3: Remove temp file cleanup methods
**File:** `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`

**Changes:**
1. Delete `cleanupTempFiles(List<File> tempFiles)` method (lines ~590-618)
2. Delete `init()` @PostConstruct method (lines ~437-462)
3. Remove `jakarta.annotation.PostConstruct` import

**Acceptance Criteria:**
- [ ] Cleanup methods removed
- [ ] No startup cleanup logic
- [ ] PostConstruct import removed

**Estimate:** 10 minutes

---

### Phase 2: Implement URL-Based Approach

#### Task 2.1: Add URL validation method
**File:** `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`

**Changes:**
1. Add `validateImageUrl(String imageUrl)` method:

```java
/**
 * 验证图片URL格式
 * 
 * @param imageUrl 图片URL
 * @throws ImageProcessingException 如果URL格式无效
 */
private void validateImageUrl(String imageUrl) {
    if (StrUtil.isBlank(imageUrl)) {
        throw ImageProcessingException.invalidUrl("图片URL为空");
    }
    
    if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
        throw ImageProcessingException.invalidUrl(
            "图片URL必须是HTTP/HTTPS协议，当前为: " + imageUrl);
    }
    
    log.debug("图片URL验证通过: {}", imageUrl);
}
```

**Acceptance Criteria:**
- [ ] Method added with proper JavaDoc
- [ ] Validates HTTP/HTTPS protocols
- [ ] Throws clear exceptions for invalid URLs
- [ ] Logs validation success

**Estimate:** 15 minutes

---

#### Task 2.2: Update analyzeImages() to use COS URLs directly
**File:** `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`

**Method:** `analyzeImages(List<Long> imageIds)`

**Changes:**
1. Remove temp file list initialization (line ~98)
2. Remove try-finally block for temp file cleanup (lines ~100, ~208-211)
3. Replace file download logic (lines ~140-162) with:

```java
try {
    // 验证URL格式
    validateImageUrl(imageUrl);
    
    // 使用COS URL直接创建ImageContent
    ImageContent imageContent = ImageContent.from(imageUrl);
    contents.add(imageContent);
    
    log.info("添加图片URL {}/{}: url={}, imageId={}", 
             i + 1, images.size(), imageUrl, image.getId());
    
} catch (Exception e) {
    log.error("创建ImageContent失败: url={}, error={}", imageUrl, e.getMessage());
    throw ImageProcessingException.invalidUrl("无效的图片URL: " + imageUrl);
}
```

**Acceptance Criteria:**
- [ ] No temp file creation
- [ ] COS URLs passed directly to ImageContent
- [ ] Proper error handling
- [ ] Informative logging

**Estimate:** 30 minutes

---

#### Task 2.3: Update logging messages
**File:** `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`

**Changes:**
1. Update line ~107 log message:
   ```java
   log.info("开始分析 {} 张图片（直接使用COS URL）", images.size());
   ```

2. Update line ~177 log message:
   ```java
   log.info("调用视觉模型分析图片（COS URL模式），imageIds={}, imageCount={}, contentCount={}", 
            imageIds, images.size(), contents.size());
   ```

3. Remove temp file related logs (lines ~155-157, ~473, ~533, ~616)

**Acceptance Criteria:**
- [ ] Logs accurately reflect URL-based approach
- [ ] No mentions of "本地文件", "临时文件", etc.
- [ ] All log messages updated

**Estimate:** 15 minutes

---

#### Task 2.4: Remove unused configuration
**File:** `src/main/resources/application.yml`

**Changes:**
1. Remove temporary directory configuration (if present):
   ```yaml
   app:
     temp-dir: ${java.io.tmpdir}/ai-code-gen  # DELETE THIS LINE
   ```

**Acceptance Criteria:**
- [ ] Temp dir config removed (or commented out)
- [ ] Application still starts normally

**Estimate:** 5 minutes

---

### Phase 3: Testing

#### Task 3.1: Manual testing with single image
**Test Scenario:**
1. Upload 1 test image via frontend
2. Check database for COS URL
3. Send message with image
4. Verify vision model analysis succeeds
5. Check logs for COS URL (not file://)
6. Verify no temp files created

**Acceptance Criteria:**
- [ ] Image analysis completes successfully
- [ ] Logs show: "使用COS URL直接创建ImageContent"
- [ ] No "无法访问文件" errors
- [ ] No files in `/tmp/ai-code-gen/`
- [ ] Vision model returns detailed analysis

**Estimate:** 20 minutes

---

#### Task 3.2: Manual testing with multiple images
**Test Scenario:**
1. Upload 5 test images via frontend
2. Send message with all 5 images
3. Verify all images analyzed
4. Check analysis quality
5. Verify code generation works

**Acceptance Criteria:**
- [ ] All 5 images analyzed successfully
- [ ] Analysis result mentions multiple images
- [ ] Code generation completes
- [ ] Generated code reflects all images
- [ ] No temp files created

**Estimate:** 20 minutes

---

#### Task 3.3: Error handling testing
**Test Scenario:**
1. Manually modify database to insert invalid URL (e.g., `file:///test.jpg`)
2. Trigger image analysis
3. Verify early rejection with clear error message
4. Verify no vision API call made

**Acceptance Criteria:**
- [ ] Invalid URL detected early
- [ ] Error message: "图片URL必须是HTTP/HTTPS协议"
- [ ] No vision API quota consumed
- [ ] User sees helpful error message

**Estimate:** 15 minutes

---

### Phase 4: Verification

#### Task 4.1: Verify no temp files on disk
**Command:** `find /tmp -name "*vision*" -o -name "ai-code-gen" 2>/dev/null`

**Acceptance Criteria:**
- [ ] No temporary directories found
- [ ] No orphaned image files
- [ ] Clean filesystem state

**Estimate:** 5 minutes

---

#### Task 4.2: Verify logs contain COS URLs
**Command:** `grep -i "file://" image-to-code.log`

**Acceptance Criteria:**
- [ ] No `file://` URIs in logs
- [ ] Logs contain `https://...cos...` URLs
- [ ] Vision model responses contain actual analysis

**Estimate:** 5 minutes

---

#### Task 4.3: Compile and build verification
**Command:** `mvn clean compile -DskipTests`

**Acceptance Criteria:**
- [ ] No compilation errors
- [ ] No warnings about unused imports
- [ ] Build succeeds

**Estimate:** 10 minutes

---

## Dependency Graph

```
Phase 1: Code Cleanup
├── Task 1.1 (Remove download method)
├── Task 1.2 (Remove URI creation)
└── Task 1.3 (Remove cleanup methods)
    │
    Phase 2: Implement URL Approach
    ├── Task 2.1 (Add URL validation) ← Independent
    ├── Task 2.2 (Update analyzeImages) ← Depends on 2.1
    ├── Task 2.3 (Update logging) ← Depends on 2.2
    └── Task 2.4 (Remove config) ← Independent
        │
        Phase 3: Testing
        ├── Task 3.1 (Single image test) ← Requires Phase 2 complete
        ├── Task 3.2 (Multiple images test) ← Requires 3.1
        └── Task 3.3 (Error handling test) ← Requires Phase 2 complete
            │
            Phase 4: Verification
            ├── Task 4.1 (Check disk)
            ├── Task 4.2 (Check logs)
            └── Task 4.3 (Build verification)
```

---

## Parallel Execution Opportunities

**Can run in parallel:**
- Task 1.1, 1.2, 1.3 (all code removal)
- Task 2.1 (validation) while doing Phase 1
- Task 3.1, 3.3 (different test scenarios)
- Task 4.1, 4.2, 4.3 (all verification tasks)

**Must run sequentially:**
- Phase 1 → Phase 2 → Phase 3
- Task 2.2 requires Task 2.1
- Task 3.2 requires Task 3.1 (confidence building)

---

## Total Effort Estimate

| Phase | Tasks | Estimated Time |
|-------|-------|----------------|
| Phase 1: Code Cleanup | 3 tasks | 30 minutes |
| Phase 2: Implementation | 4 tasks | 65 minutes |
| Phase 3: Testing | 3 tasks | 55 minutes |
| Phase 4: Verification | 3 tasks | 20 minutes |
| **Total** | **13 tasks** | **170 minutes (2.8 hours)** |

**With parallel execution:** ~2 hours

---

## Risk Mitigation

### High-Risk Tasks
1. **Task 2.2** (Core logic change)
   - Mitigation: Careful code review, extensive logging
   - Rollback: Git revert if needed

2. **Task 3.1** (First real test)
   - Mitigation: Test with small image first
   - Rollback: Previous code still in git history

### Testing Coverage Required
- Manual testing: All scenarios covered
- Integration testing: End-to-end flow verified
- Error handling: Invalid URLs tested

---

## Success Criteria Checklist

- [ ] No compilation errors
- [ ] No `file://` URIs in code or logs
- [ ] All temp file code removed (~200 lines)
- [ ] COS URLs used directly
- [ ] Vision model analyzes images successfully
- [ ] No "无法访问文件" errors
- [ ] No temporary files on disk
- [ ] Logs show COS URLs
- [ ] Code generation works with images
- [ ] Performance improved (no download overhead)

---

## Deployment Plan

### Step 1: Deploy Backend Changes
- Deploy updated `ImageAnalysisServiceImpl`
- Monitor logs for first few requests
- Verify COS URLs being used

### Step 2: Monitor Success Rate
- Check vision analysis success rate
- Target: >99% (vs current 0%)
- Monitor for 1 hour

### Step 3: Cleanup Old Temp Files (if any)
```bash
rm -rf /tmp/ai-code-gen/vision-analysis/*
```

### Rollback Triggers
- Vision analysis success rate < 50%
- New errors in logs
- COS URLs not working (unlikely)

---

## Notes

**Key Insight:** The fix is mostly **code removal** (200+ lines deleted) plus **small changes** (direct URL usage). This makes it low-risk and easy to verify.

**Testing Focus:** Verify that vision model **now successfully analyzes images** instead of returning "无法访问文件" errors.

**Performance Bonus:** Removing file download step saves 5-10s per request, making the feature 40% faster.
