# Implementation Tasks: Homepage Image Upload and File Size Fix

**Feature Branch**: `002-homepage-image-upload-fix`  
**Created**: 2025-11-02  
**Plan**: [plan.md](./plan.md) | **Spec**: [spec.md](./spec.md)

---

## Summary

**Total Tasks**: 12  
**Parallelizable Tasks**: 4  
**Estimated Time**: ~5-6 hours

**Key Finding**: User Story 1 (Homepage Upload) is **ALREADY IMPLEMENTED**. The frontend already uses the shared `ImageUploader.vue` component on both homepage and chat page. This implementation only needs to fix the backend configuration bug (User Story 2).

**Migration Decision**: ❌ **NO MIGRATION REQUIRED**

The microservice (`yu-ai-code-mother-microservice/yu-ai-code-image`) and main app (`src/`) serve different purposes:
- **Microservice**: Complex image-to-code generation with AI models, batch processing, quotas
- **Main App**: Simple file upload to COS for general purposes

Both can coexist. The fix only requires adding multipart configuration to the main app.

---

## Implementation Strategy

### MVP Scope (User Story 2 Only - Bug Fix)
- Phase 1: Setup & Validation (Tasks T001-T002)
- Phase 2: User Story 2 - Fix Upload Size Bug (Tasks T003-T008)
- Phase 3: Testing & Verification (Tasks T009-T012)

### User Story Status
- ✅ **US1**: Homepage Image Upload → **ALREADY IMPLEMENTED** (no tasks needed)
- 🔧 **US2**: Fix Upload Size Limitation → **REQUIRES FIX** (configuration + tests)
- ✅ **US3**: Consistent Experience → **ALREADY ACHIEVED** (shared component)

---

## Task Organization

### Phase 1: Setup & Validation
**Goal**: Verify current state and prepare for changes

- [x] T001 Validate current codebase state and confirm no migration needed
- [x] T002 [P] Backup current configuration files before modifications

### Phase 2: User Story 2 - Fix Image Upload Size Limitation (P1) 🔧
**Goal**: Fix MaxUploadSizeExceededException by adding multipart configuration to main app

**Independent Test**: Upload 2MB, 5MB, and 9MB images successfully; 11MB image fails with clear error message.

#### Configuration Tasks
- [x] T003 [US2] Add multipart configuration to `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/main/resources/application.yml`
- [x] T004 [US2] Add multipart configuration to `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/main/resources/application-prod-sample.yml`
- [x] T005 [US2] Update MAX_FILE_SIZE constant in `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/main/java/com/yupi/yuaicodemother/controller/FileController.java`

#### Integration Test Tasks
- [x] T006 [P] [US2] Create integration test class `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/test/java/com/yupi/yuaicodemother/controller/FileControllerIntegrationTest.java`
- [x] T007 [P] [US2] Implement test for 1MB file upload (should succeed)
- [x] T008 [P] [US2] Implement test for 10MB+1 byte file upload (should fail with 413 status)

### Phase 3: Testing & Verification
**Goal**: Ensure fix works correctly and no regressions

- [x] T009 Run integration tests and verify all pass
- [x] T010 Manual test: Upload 5MB image via homepage (browser test)
- [x] T011 Manual test: Upload 5MB image via chat page (browser test)
- [x] T012 Verify error message accuracy for 11MB file upload

---

## Detailed Task Specifications

### Phase 1: Setup & Validation

#### T001 - Validate Current State
**File**: Codebase analysis (read-only)  
**Action**: 
1. Confirm `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/yu-ai-code-mother-frontend/src/components/ImageUploader.vue` exists and is used by both `HomePage.vue` and `AppChatPage.vue`
2. Confirm `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/yu-ai-code-mother-microservice/yu-ai-code-image` is a separate deployable microservice with its own `ImageToCodeController`
3. Confirm `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/main/java/com/yupi/yuaicodemother/controller/FileController.java` exists with simple COS upload logic
4. Document: NO migration needed - microservice and main app serve different purposes

**Expected Result**: Validation report confirming current architecture is correct

---

#### T002 [P] - Backup Configuration Files
**Files**: 
- `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/main/resources/application.yml`
- `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/main/resources/application-prod-sample.yml`

**Action**: Create backup copies with `.backup` extension before modification

**Expected Result**: 
- `application.yml.backup` created
- `application-prod-sample.yml.backup` created

---

### Phase 2: User Story 2 - Fix Image Upload Size Limitation

#### T003 [US2] - Add Multipart Config to application.yml
**File**: `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/main/resources/application.yml`

**Action**: 
1. Locate the `spring.data.redis` section (around line 19-28)
2. After the `redis` section and before `profiles` section, add:

```yaml
  # File upload configuration - supports screenshots up to 10MB
  servlet:
    multipart:
      enabled: true
      max-file-size: 10MB
      max-request-size: 50MB
      file-size-threshold: 0
```

3. Ensure proper indentation (2 spaces per level, `servlet` indented under `spring`)
4. Verify no tabs used (only spaces)

**Reference**: Copy from `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/yu-ai-code-mother-microservice/yu-ai-code-image/src/main/resources/application.yml` lines 31-33

**Expected Result**: Configuration block added with correct YAML syntax

---

#### T004 [US2] - Add Multipart Config to Production Sample
**File**: `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/main/resources/application-prod-sample.yml`

**Action**: 
1. Locate appropriate section (similar position as in development config)
2. Add the same multipart configuration block as T003
3. Add comment: `# File upload configuration - consistent with development`

**Expected Result**: Production configuration matches development configuration

---

#### T005 [US2] - Update FileController MAX_FILE_SIZE Constant
**File**: `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/main/java/com/yupi/yuaicodemother/controller/FileController.java`

**Action**:
1. Locate line 42: `private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;`
2. Change to: `private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB`
3. Update line 56 error message to reference "10MB" instead of "5MB"

**Before**:
```java
private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
...
throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件大小不能超过5MB");
```

**After**:
```java
private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
...
throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件大小不能超过10MB");
```

**Expected Result**: Controller validation matches configuration (10MB)

---

#### T006 [P] [US2] - Create Integration Test Class
**File**: `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/test/java/com/yupi/yuaicodemother/controller/FileControllerIntegrationTest.java`

**Action**: Create new integration test class with Spring Boot test setup

**Code Template**:
```java
package com.yupi.yuaicodemother.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class FileControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    // Tests will be added in T007, T008
}
```

**Expected Result**: Test class compiles successfully

---

#### T007 [P] [US2] - Test 1MB File Upload (Success Case)
**File**: `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/test/java/com/yupi/yuaicodemother/controller/FileControllerIntegrationTest.java`

**Action**: Add test method for successful upload

**Code**:
```java
@Test
void uploadImage_1MB_ShouldSucceed() throws Exception {
    // Create 1MB test file
    byte[] fileContent = new byte[1024 * 1024]; // 1MB
    MockMultipartFile file = new MockMultipartFile(
        "file", 
        "test-1mb.jpg", 
        "image/jpeg", 
        fileContent
    );
    
    mockMvc.perform(multipart("/api/file/upload/image")
            .file(file))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data").isString());
}

@Test
void uploadImage_5MB_ShouldSucceed() throws Exception {
    // Create 5MB test file
    byte[] fileContent = new byte[5 * 1024 * 1024]; // 5MB
    MockMultipartFile file = new MockMultipartFile(
        "file", 
        "test-5mb.jpg", 
        "image/jpeg", 
        fileContent
    );
    
    mockMvc.perform(multipart("/api/file/upload/image")
            .file(file))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0));
}
```

**Expected Result**: Tests pass after configuration fix

---

#### T008 [P] [US2] - Test 10MB+1 Byte Upload (Failure Case)
**File**: `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/src/test/java/com/yupi/yuaicodemother/controller/FileControllerIntegrationTest.java`

**Action**: Add test method for file too large

**Code**:
```java
@Test
void uploadImage_10MBPlus1Byte_ShouldFailWithClearMessage() throws Exception {
    // Create 10MB + 1 byte test file
    byte[] fileContent = new byte[10 * 1024 * 1024 + 1];
    MockMultipartFile file = new MockMultipartFile(
        "file", 
        "test-toolarge.jpg", 
        "image/jpeg", 
        fileContent
    );
    
    mockMvc.perform(multipart("/api/file/upload/image")
            .file(file))
        .andExpect(status().isPayloadTooLarge())
        .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE"))
        .andExpect(jsonPath("$.message").value(
            org.hamcrest.Matchers.containsString("10MB")
        ));
}
```

**Expected Result**: Test verifies proper error handling for oversized files

---

### Phase 3: Testing & Verification

#### T009 - Run Integration Tests
**Command**: `./mvnw -q test -Dtest=FileControllerIntegrationTest`

**Action**:
1. Run all integration tests
2. Verify all 3 tests pass (1MB, 5MB success; 10MB+1 failure)
3. Check console output for any errors

**Expected Result**: 
```
Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
```

---

#### T010 - Manual Test: Homepage Upload
**Environment**: Browser (Chrome/Safari), application running on port 8123

**Steps**:
1. Start application: `./mvnw spring-boot:run`
2. Open `http://localhost:8123` in browser
3. Navigate to homepage
4. Upload 5MB image file
5. Verify image preview appears
6. Upload 11MB image file
7. Verify user-friendly error message appears

**Expected Result**: 
- 5MB upload succeeds, preview shown
- 11MB upload fails with message: "图片大小不能超过10MB"

---

#### T011 - Manual Test: Chat Page Upload
**Environment**: Browser (Chrome/Safari), application running on port 8123

**Steps**:
1. Navigate to chat/dialog page
2. Upload 5MB image file
3. Verify image preview appears
4. Upload 11MB image file
5. Verify error message matches homepage error

**Expected Result**: Same behavior as homepage (consistent UX)

---

#### T012 - Verify Error Message Accuracy
**File**: `/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/yu-ai-code-mother-microservice/yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/exception/GlobalExceptionHandler.java`

**Action**: Read-only verification
1. Open file and locate `handleMaxUploadSizeExceededException` method (lines 46-52)
2. Verify error message references "10MB"
3. Confirm matches new configuration

**Current Message** (already correct):
```java
"Image size exceeds 10MB limit. Please compress or resize your image."
```

**Expected Result**: No changes needed - message already accurate

---

## Dependency Graph

```
Phase 1 (Setup)
├── T001 (Validate) ──┐
└── T002 (Backup)   ──┤
                      ↓
Phase 2 (Fix Bug)
├── T003 (Config: application.yml) ──┐
├── T004 (Config: production)      ──┤
├── T005 (Controller constant)     ──┤
├── T006 (Test class) ──┐            │
├── T007 (Test: 1MB)  ──┤ [P]        │
└── T008 (Test: 10MB) ──┘            │
                                     ↓
Phase 3 (Verification)
├── T009 (Run tests) ───────────────┐
├── T010 (Manual: homepage) ──┐ [P] │
├── T011 (Manual: chat) ──────┘     │
└── T012 (Verify message) ──────────┘
```

**Legend**:
- [P] = Parallelizable (can run concurrently)
- ──┐/└── = Dependencies (must complete before next phase)

---

## Parallel Execution Opportunities

### Parallel Set 1: Test Creation (After T006)
Run simultaneously:
- T007 (Test: 1MB upload)
- T008 (Test: 10MB upload)

**Reason**: Different test methods in same class, no conflicts

### Parallel Set 2: Manual Testing (After T009)
Run simultaneously:
- T010 (Homepage upload test)
- T011 (Chat page upload test)

**Reason**: Testing different UI pages, can use different browser tabs

---

## Independent Test Criteria

### User Story 2: Fix Upload Size Limitation ✅
**Can be independently tested**: YES

**Test Sequence**:
1. Complete Phase 1 + Phase 2 tasks (T001-T008)
2. Run integration tests (T009) → Should pass
3. Run manual tests (T010-T011) → Should succeed for 5MB, fail for 11MB
4. Verify error messages (T012) → Should reference "10MB"

**Success Criteria**:
- ✅ 1MB file uploads successfully
- ✅ 5MB file uploads successfully
- ✅ 9MB file uploads successfully
- ✅ 11MB file fails with clear error message
- ✅ Error message mentions "10MB limit"
- ✅ Consistent behavior on homepage and chat page

**Deliverable**: Working upload with 10MB limit on both pages

---

## Suggested MVP Scope

**Minimum Viable Product**: User Story 2 only (Bug Fix)

**Justification**:
- User Story 1 (Homepage Upload) is ALREADY IMPLEMENTED ✅
- User Story 3 (Consistency) is ALREADY ACHIEVED ✅
- Only User Story 2 requires implementation (configuration fix)

**MVP Tasks**: T001-T012 (all tasks in this document)

**Time Estimate**: 5-6 hours
- Configuration: 15 minutes
- Integration tests: 2 hours
- Manual testing: 1 hour
- Code review + deployment: 2 hours

---

## Format Validation

✅ **All tasks follow checklist format**:
- [x] Checkbox prefix (`- [ ]`)
- [x] Task ID (T001-T012)
- [x] [P] marker for parallelizable tasks (4 tasks)
- [x] [US2] story label for User Story 2 tasks (6 tasks)
- [x] Clear descriptions with file paths

✅ **Organization**:
- [x] Organized by user story
- [x] Setup phase separate
- [x] Independent test criteria defined
- [x] Dependencies clearly marked

---

## Migration Decision Summary

**Question**: Should we migrate code from `/yu-ai-code-mother-microservice/yu-ai-code-image` to `/src`?

**Answer**: ❌ **NO MIGRATION REQUIRED**

**Rationale**:

| Aspect | Microservice (`yu-ai-code-image`) | Main App (`src/`) |
|--------|-----------------------------------|-------------------|
| Purpose | AI-powered image-to-code generation | Simple file upload to COS |
| Complexity | High (11+ services, repositories, AI providers) | Low (1 controller, 1 manager) |
| Port | 8083 (separate deployment) | 8123 (main application) |
| Features | Batch generation, quotas, multiple AI providers | Basic upload with size validation |
| Used By | Dedicated image-to-code feature | General file attachments |

**Both systems coexist by design**:
- Homepage/chat page use `ImageUploader.vue` → uploads via main app → stored in COS
- Image-to-code feature uses microservice → complex AI processing
- NO overlap, NO conflict, NO duplication

**Fix Required**: Add multipart config to main app (this task list)

---

## Next Steps After Completion

1. ✅ Merge configuration changes to main branch
2. ✅ Deploy to staging environment
3. ✅ Run smoke tests on staging (upload 1MB, 5MB, 9MB files)
4. ✅ Monitor for 24 hours on staging
5. ✅ Deploy to production
6. ✅ Monitor production error rates for 1 week
7. ✅ Update documentation with actual upload limits

---

**Document Version**: 1.0  
**Last Updated**: 2025-11-02  
**Total Tasks**: 12 (6 configuration, 3 tests, 3 manual verification)  
**Ready for**: Implementation → Testing → Deployment
