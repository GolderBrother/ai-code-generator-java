# Change: Fix Vision Model Base64 Size Limit with Local File Storage

**Change ID**: `fix-vision-model-base64-size-limit`  
**Status**: Proposed  
**Created**: 2025-11-24  
**Priority**: Critical  

---

## Why

The current base64 encoding approach for vision model image analysis fails with large images due to API input length limitations. The error message indicates:

```
Range of input length should be [1, 129024]
```

When images are base64-encoded, they increase by ~33% in size, causing the total request payload to exceed the vision model's maximum input length. This prevents users from analyzing medium-to-large images (typically > 300KB original size).

## What Changes

- **BREAKING**: Switch from in-memory base64 encoding to local file-based approach
- Add temporary local file storage for images during vision analysis
- Modify vision model integration to accept local file paths instead of base64 data URLs
- Implement automatic cleanup of temporary files after analysis completes
- Add file management utilities for secure temporary file handling

### Technical Approach

1. **Download to Local**: Save image from COS URL to local temporary directory
2. **Pass File Path**: Send local file path to vision model instead of base64 string
3. **Analyze**: Vision model reads from local file system
4. **Cleanup**: Delete temporary file after analysis completes (success or failure)

### Alternative Considered

**Image Compression** (rejected):
- Pros: Reduces payload size
- Cons: Degrades image quality, may affect vision model accuracy, adds processing overhead
- Decision: File-based approach is more reliable and preserves image quality

## Impact

### Affected Specs
- `specs/image-analysis/spec.md` (new capability)

### Affected Code
- `ImageAnalysisServiceImpl.java` - Core image analysis logic
  - Modify `downloadImageFromUrl()` to save to local file
  - Update `analyzeImages()` to use file paths
  - Add `cleanupTempFile()` method
  - Add try-finally blocks for guaranteed cleanup
- `VisionAnalysisService.java` - Vision model integration interface
  - Update `analyzeImage()` to accept file paths
- Configuration:
  - Add `app.temp-dir` property for temporary file storage location

### Breaking Changes
- **BREAKING**: `VisionAnalysisService.analyzeImage()` method signature changes from `UserMessage` to accepting file paths

### Risk Assessment
- **Data Privacy**: Temporary files must be securely deleted (mitigated with try-finally)
- **Disk Space**: Potential disk space usage (mitigated with immediate cleanup and 10MB size limit)
- **Concurrency**: Multiple simultaneous requests creating temp files (mitigated with unique file names using UUID)

## Migration Path

### Code Changes Required
1. Update `ImageAnalysisServiceImpl` to use local file storage
2. Update vision model service implementation to read from files
3. Add configuration for temporary directory path
4. Ensure all callers handle the new flow (transparent to upper layers)

### Backward Compatibility
- No API changes for external clients (REST endpoints remain the same)
- Internal service layer changes only
- Existing error handling patterns preserved

## Success Criteria

1. Large images (up to 10MB) can be analyzed without "input length" errors
2. Temporary files are automatically cleaned up after analysis
3. No orphaned files remain after server restarts
4. Memory usage remains stable (no accumulation from temp files)
5. Concurrent requests work correctly without file collisions

## Timeline

**Total Duration**: 3-4 hours

- **Phase 1** (1.5 hours): Implement local file storage and cleanup
- **Phase 2** (1 hour): Update vision model integration
- **Phase 3** (1 hour): Testing with various file sizes
- **Phase 4** (30 min): Error handling and edge cases
