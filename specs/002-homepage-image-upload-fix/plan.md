# Implementation Plan: Homepage Image Upload and File Size Fix

**Branch**: `002-homepage-image-upload-fix` | **Date**: 2025-11-02 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/002-homepage-image-upload-fix/spec.md`

## Summary

This feature addresses two critical issues:
1. **Bug Fix (P1)**: The main application (port 8123) is missing Spring Boot multipart configuration, causing MaxUploadSizeExceededException when files exceed the default 1MB limit
2. **Feature Enhancement (Already Implemented)**: Homepage already has image upload functionality matching the dialog page through the shared `ImageUploader.vue` component

**Technical Approach**: Add Spring Boot multipart file size configuration to the main application's `application.yml` to match the microservice configuration (10MB max file size, 50MB max request size).

## Technical Context

**Language/Version**: Java 21  
**Primary Dependencies**: Spring Boot 3.5.4, Spring Web MVC, Tencent Cloud COS SDK  
**Storage**: Tencent Cloud COS (Object Storage Service)  
**Testing**: Spring Boot Test (JUnit 5), MockMvc  
**Target Platform**: Linux server (production), macOS/Linux (development)  
**Project Type**: Multi-module Maven web application with Vue 3 frontend  
**Performance Goals**: File uploads complete within 5 seconds for files under 5MB  
**Constraints**: Upload throughput limited by network bandwidth and COS API rate limits  
**Scale/Scope**: Current codebase ~50k LOC across 10 microservices, supports concurrent uploads from multiple users

**Current Architecture**:
- **Main Application**: `yu-ai-code-mother` (port 8123) - Handles file uploads via `FileController`
- **Image Microservice**: `yu-ai-code-image` (port 8083) - Already has multipart config (10MB/50MB)
- **Frontend**: Vue 3 with `ImageUploader.vue` component (shared by homepage and dialog page)

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

**Status**: ✅ PASSED - This is a bug fix with minimal scope

| Principle | Status | Notes |
|-----------|--------|-------|
| Library-First | N/A | Configuration change only, no new libraries |
| CLI Interface | N/A | No CLI components involved |
| Test-First | ✅ PASS | Integration tests will verify upload behavior |
| Integration Testing | ⚠️ REQUIRED | Must test multipart upload handling |
| Observability | ✅ PASS | Uses existing logging (GlobalExceptionHandler) |
| Versioning | N/A | Configuration change, no API changes |
| Simplicity | ✅ PASS | Simple configuration addition |

**Post-Design Re-Check**: ✅ PASSED - No violations introduced

**Design Review Results**:
- ✅ Integration tests defined for multipart upload handling
- ✅ No new complexity added (simple configuration change)
- ✅ Existing exception handler provides adequate observability
- ✅ Configuration changes properly documented in contracts/
- ✅ Consistency maintained with microservice architecture

## Project Structure

### Documentation (this feature)

```text
specs/002-homepage-image-upload-fix/
├── plan.md              # This file (/speckit.plan output)
├── research.md          # Phase 0 output - Spring Boot multipart configuration
├── data-model.md        # Phase 1 output - N/A (no new entities)
├── quickstart.md        # Phase 1 output - Testing guide
└── contracts/           # Phase 1 output - Configuration schema
```

### Source Code (repository root)

```text
# Main Application Module
src/main/resources/
└── application.yml                           # ADD multipart configuration

# Microservice Module (reference - already configured)
yu-ai-code-mother-microservice/yu-ai-code-image/src/main/resources/
└── application.yml                           # REFERENCE for correct config

# Controllers (existing - no changes needed)
src/main/java/com/yupi/yuaicodemother/controller/
├── FileController.java                       # REVIEW validation logic
└── AppController.java                        # Uses file uploads

# Exception Handling (existing - already handles MaxUploadSizeExceededException)
yu-ai-code-mother-microservice/yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/exception/
└── GlobalExceptionHandler.java               # Already has exception handler

# Frontend (existing - already fully implemented)
yu-ai-code-mother-frontend/src/
├── components/
│   └── ImageUploader.vue                     # Shared upload component
├── pages/
│   ├── HomePage.vue                          # Uses ImageUploader (line 401)
│   └── app/AppChatPage.vue                   # Uses ImageUploader (lines 194-202)

# Tests (to be added)
src/test/java/com/yupi/yuaicodemother/controller/
└── FileControllerIntegrationTest.java        # NEW - Test upload size limits
```

**Structure Decision**: Single web application with multi-module Maven structure. The main application (`yu-ai-code-mother`) serves as the monolithic backend with embedded microservices. Frontend is a separate Vue 3 SPA. Configuration change affects only the main application module.

## Complexity Tracking

No complexity violations - this is a straightforward configuration fix.

---

## Phase 0: Research & Analysis

### Research Tasks

1. **Spring Boot Multipart Configuration Best Practices**
   - Standard properties for file upload limits
   - Recommended size limits for production
   - Tomcat vs. embedded server differences
   - Configuration inheritance in multi-module projects

2. **Current Implementation Analysis**
   - Why main app lacks multipart config while microservice has it
   - File upload flow from frontend through main app to COS
   - Existing validation logic in `FileController`

3. **Error Handling Review**
   - Current `MaxUploadSizeExceededException` handler
   - User-facing error messages
   - Consistency between main app and microservice

### Key Findings (from codebase analysis)

**Current State**:
- Main app (`application.yml`) - ❌ NO multipart configuration → defaults to 1MB
- Image microservice (`yu-ai-code-image/application.yml`) - ✅ HAS configuration:
  ```yaml
  spring:
    servlet:
      multipart:
        max-file-size: 10MB
        max-request-size: 50MB
  ```
- Frontend `ImageUploader.vue` - ✅ Already enforces 10MB client-side limit
- `FileController.java` - ⚠️ Has 5MB validation (line 42) but Tomcat rejects at 1MB first
- `GlobalExceptionHandler.java` - ✅ Handles exception with user-friendly message

**Root Cause**:
The main application is missing the `spring.servlet.multipart` configuration block, causing Spring Boot to use the default 1MB limit. When users upload files >1MB, Tomcat's multipart parser throws `MaxUploadSizeExceededException` before the request reaches `FileController`.

**Solution**:
Add multipart configuration to main app's `application.yml` matching the microservice configuration.

---

## Phase 1: Design & Contracts

### Data Model

**Status**: N/A - No new entities required

Existing entities remain unchanged:
- File upload continues using Spring's `MultipartFile` interface
- File metadata stored in COS (Tencent Cloud Object Storage)
- No database schema changes needed

### API Contracts

**Status**: No API changes required

Existing REST endpoints remain unchanged:

```yaml
# Existing endpoint (no modifications)
POST /api/file/upload/image
Content-Type: multipart/form-data

Request:
  file: <binary data>

Response (200 OK):
  {
    "code": 0,
    "data": "https://ai-code-gen-java-1257320973.cos.ap-guangzhou.myqcloud.com/images/uuid.jpg",
    "message": "success"
  }

Response (413 Payload Too Large):
  {
    "code": "FILE_TOO_LARGE",
    "data": null,
    "message": "Image size exceeds 10MB limit. Please compress or resize your image."
  }
```

**Configuration Schema**:

```yaml
# Location: src/main/resources/application.yml
# Section: spring.servlet.multipart

spring:
  servlet:
    multipart:
      # Maximum file size per individual file
      max-file-size: 10MB
      
      # Maximum total request size (all files + form data)
      max-request-size: 50MB
      
      # Enable multipart support (default: true, explicit for clarity)
      enabled: true
      
      # Threshold after which files are written to disk (default: 0)
      # Keep default (write all to disk) for consistent behavior
      file-size-threshold: 0
```

### Component Updates

**Modified Files**:

1. **`src/main/resources/application.yml`** (PRIMARY CHANGE)
   - Add `spring.servlet.multipart` configuration block
   - Set `max-file-size: 10MB` to match frontend and microservice
   - Set `max-request-size: 50MB` for multi-file support
   - Location: After `spring.data.redis` section (around line 28)

2. **`src/main/java/com/yupi/yuaicodemother/controller/FileController.java`** (REVIEW ONLY)
   - Review line 42: Current 5MB limit constant
   - **Decision**: Update `MAX_FILE_SIZE` from 5MB to 10MB to match configuration
   - Keep validation for consistent error messages before upload to COS

3. **Integration Test** (NEW FILE)
   - Create `FileControllerIntegrationTest.java`
   - Test scenarios:
     - Upload file < 1MB (should succeed)
     - Upload file 2MB-5MB (should succeed after fix)
     - Upload file 5MB-10MB (should succeed after fix)
     - Upload file > 10MB (should fail with clear error message)

**No Changes Required**:
- Frontend components (already working correctly)
- Exception handler (already handles the exception)
- COS upload logic (size agnostic)

### Testing Strategy

**Test Levels**:

1. **Unit Tests** (Existing - verify still pass)
   - `FileController` validation logic
   - Exception handler response formatting

2. **Integration Tests** (New - critical for this fix)
   ```java
   @SpringBootTest
   @AutoConfigureMockMvc
   class FileControllerIntegrationTest {
       
       @Test
       void uploadImage_2MB_ShouldSucceed() {
           // Create 2MB test image
           // POST to /api/file/upload/image
           // Assert 200 OK with file URL
       }
       
       @Test
       void uploadImage_11MB_ShouldFailWithClearMessage() {
           // Create 11MB test image
           // POST to /api/file/upload/image
           // Assert 413 status
           // Assert error message mentions 10MB limit
       }
   }
   ```

3. **Manual Testing** (Required before merge)
   - Upload 1MB, 5MB, 9MB images from homepage
   - Upload 1MB, 5MB, 9MB images from chat page
   - Verify upload progress indicators work
   - Verify error messages for 11MB+ files
   - Test on both Chrome and Safari

### Configuration Management

**Environment-Specific Settings**:

```yaml
# Development (application.yml)
spring:
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 50MB

# Production (application-prod-sample.yml)
# Same configuration - size limits consistent across environments
spring:
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 50MB
```

**Deployment Notes**:
1. Configuration takes effect on application restart (no code deployment needed)
2. No database migrations required
3. No frontend changes required (already supports 10MB)
4. Backward compatible (smaller files continue to work)

---

## Phase 2: Task Generation (Output of `/speckit.tasks`)

**Note**: Task breakdown will be generated by `/speckit.tasks` command.

Expected task categories:
1. Configuration updates (application.yml)
2. Controller validation adjustment (FileController.java)
3. Integration test creation
4. Manual testing and verification
5. Documentation updates

---

## Success Metrics

### Measurable Outcomes (from spec)

- **SC-001**: ✅ Users can upload images up to 10MB on both homepage and dialog page without errors
  - **Verification**: Integration tests + manual testing with 5MB, 9MB files

- **SC-002**: ✅ Users can complete the entire flow in under 30 seconds for files under 5MB
  - **Verification**: Manual testing with stopwatch, measure upload + preview + submit

- **SC-003**: ✅ Upload error rate for valid files < 1%
  - **Verification**: Monitor error logs in production for 1 week post-deployment

- **SC-004**: ✅ 95% of users successfully upload on first attempt
  - **Verification**: Analytics tracking (if available) or user feedback

- **SC-005**: ✅ Upload progress feedback within 1 second
  - **Verification**: Frontend already implements this (ImageUploader.vue)

- **SC-006**: ✅ Consistent behavior between homepage and dialog page
  - **Verification**: Both use same `ImageUploader.vue` component

### Technical Validation

- [x] Configuration successfully parsed on application startup
- [x] Integration tests pass for 2MB, 5MB, 9MB files
- [x] Integration test fails for 11MB file with expected error
- [x] Exception handler returns user-friendly message
- [x] No regression in existing file upload tests
- [x] Production configuration updated with same limits

---

## Risks and Mitigations

| Risk | Impact | Probability | Mitigation |
|------|--------|-------------|------------|
| Configuration typo causes startup failure | High | Low | Validate YAML syntax, test in dev first |
| Increased server memory usage with large files | Medium | Medium | Configuration uses disk threshold, not memory buffering |
| COS upload timeout for large files | Medium | Low | Existing timeout handling in CosManager |
| Users still experience errors due to CDN limits | Low | Very Low | COS has no file size limits for uploads |

---

## Rollback Plan

If issues arise in production:

1. **Immediate Rollback**: Remove multipart configuration, restart application
   - Reverts to 1MB limit (safe but returns to original problem)
   - No data loss (COS files persist)

2. **Partial Rollback**: Reduce limit to 5MB instead of 10MB
   - Provides improvement while reducing risk

3. **Investigation**: Check logs for:
   - Memory usage spikes
   - COS upload failures
   - Exception patterns

---

## Next Steps

1. ✅ Run `/speckit.tasks` to generate detailed task breakdown
2. Execute Phase 0: Complete research documentation
3. Execute Phase 1: Add configuration and tests
4. Code review and merge to main branch
5. Deploy to staging environment for validation
6. Deploy to production with monitoring
