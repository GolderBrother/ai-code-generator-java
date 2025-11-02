# Tasks: Chat Image Display and Upload Fixes

**Input**: Design documents from `/specs/003-image-upload-chat-fix/`  
**Prerequisites**: spec.md (user stories with priorities)  
**Branch**: `003-image-upload-chat-fix`

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

This is a multi-module Maven project with:
- **Backend**: `src/main/java/com/yupi/yuaicodemother/` (root module)
- **Microservices**: `yu-ai-code-mother-microservice/yu-ai-code-[module]/src/main/java/`
- **Frontend**: `yu-ai-code-mother-frontend/src/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization and environment validation

- [x] T001 Verify current branch is `003-image-upload-chat-fix` and up to date with main
- [x] T002 [P] Verify Tencent Cloud COS credentials are configured in application.yml
- [x] T003 [P] Verify Qwen VL (DashScope) API credentials are configured
- [x] T004 [P] Run `mvn clean install -DskipTests` to verify build compiles successfully

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure fixes that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

- [x] T005 Update ChatHistory entity to support image attachments in `yu-ai-code-mother-microservice/yu-ai-code-model/src/main/java/com/yupi/yuaicodemother/model/entity/ChatHistory.java`
- [x] T006 Add imageIds field (JSON or comma-separated string) to ChatHistory entity
- [x] T007 Create database migration script to add imageIds column to chat_history table
- [x] T008 [P] Add timeout configuration for vision model API calls in application.yml (default: 30 seconds)
- [x] T009 [P] Create custom exception classes for image upload and analysis failures in `src/main/java/com/yupi/yuaicodemother/exception/ImageProcessingException.java`

**Checkpoint**: Foundation ready - user story implementation can now begin in parallel

---

## Phase 3: User Story 1 - Chat Image Display (Priority: P1) 🎯 MVP

**Goal**: Fix broken image display in chat messages so users can see uploaded images correctly

**Independent Test**: Upload an image in chat, verify it displays without broken image indicator, refresh page and verify image still displays

### Implementation for User Story 1

- [x] T010 [US1] Fix image URL generation in AppImageServiceImpl to use full COS URL instead of relative path in `src/main/java/com/yupi/yuaicodemother/service/impl/AppImageServiceImpl.java:88`
- [x] T011 [US1] Update uploadImage method to call CosManager.uploadFile() and store returned full URL in `src/main/java/com/yupi/yuaicodemother/service/impl/AppImageServiceImpl.java`
- [x] T012 [US1] Add URL validation before saving to database (ensure it's absolute HTTP/HTTPS URL) in AppImageServiceImpl
- [x] T013 [US1] Update ChatHistoryService to persist image URLs with messages in `yu-ai-code-mother-microservice/yu-ai-code-app/src/main/java/com/yupi/yuaicodemother/service/impl/ChatHistoryServiceImpl.java`
- [x] T014 [US1] Update chat message query to include image URLs in response VO in `yu-ai-code-mother-microservice/yu-ai-code-app/src/main/java/com/yupi/yuaicodemother/service/impl/ChatHistoryServiceImpl.java`
- [x] T015 [US1] Verify frontend AppChatPage.vue correctly displays images from full URLs (no code changes needed if URLs are fixed)
- [x] T016 [US1] Add logging for image URL generation and storage operations in AppImageServiceImpl

**Checkpoint**: At this point, chat images should display correctly without broken indicators

---

## Phase 4: User Story 2 - Image Analysis and Code Generation (Priority: P1)

**Goal**: Fix frontend hanging issue during image analysis so users receive generated code or clear error messages within 30 seconds

**Independent Test**: Upload image with prompt, verify frontend shows progress, receives response (success or error) within 30 seconds, and exits "generating" state

### Implementation for User Story 2

- [x] T017 [US2] Add URL validation in ImageAnalysisServiceImpl before calling vision model in `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java:104`
- [x] T018 [US2] Ensure only absolute HTTP/HTTPS URLs are passed to vision model API (validate and convert relative URLs to absolute)
- [x] T019 [US2] Add timeout configuration to VisionAnalysisService using @Timeout annotation or reactive timeout operators in `src/main/java/com/yupi/yuaicodemother/ai/VisionAnalysisServiceFactory.java`
- [x] T020 [US2] Implement timeout handler that throws TimeoutException after 30 seconds in VisionAnalysisService
- [x] T021 [US2] Update AppServiceImpl.chatToGenCodeWithImages to wrap image analysis in try-catch and propagate errors to reactive stream in `yu-ai-code-mother-microservice/yu-ai-code-app/src/main/java/com/yupi/yuaicodemother/service/impl/AppServiceImpl.java:154`
- [x] T022 [US2] Convert synchronous imageAnalysisService.analyzeImages() call to reactive Mono.fromCallable() with timeout in AppServiceImpl
- [x] T023 [US2] Add error handling to send SSE error event when vision analysis fails or times out in AppServiceImpl
- [x] T024 [US2] Update AppController to emit "business-error" SSE event with error message on exceptions in `yu-ai-code-mother-microservice/yu-ai-code-app/src/main/java/com/yupi/yuaicodemother/controller/AppController.java`
- [x] T025 [US2] Add frontend timeout handler (30s) to EventSource in `yu-ai-code-mother-frontend/src/pages/app/composables/useCodeGeneration.ts`
- [x] T026 [US2] Implement auto-close and error display if no response received within timeout in useCodeGeneration.ts
- [x] T027 [US2] Add error event listener for "business-error" SSE events in useCodeGeneration.ts
- [x] T028 [US2] Update frontend to display clear error message and exit generating state on timeout or error
- [x] T029 [US2] Add comprehensive logging for vision API calls, timeouts, and errors in ImageAnalysisServiceImpl

**Checkpoint**: At this point, image analysis should complete or fail gracefully within 30 seconds without hanging

---

## Phase 5: User Story 3 - Homepage Image Upload (Priority: P2)

**Goal**: Enable users to upload images from the homepage to generate code, matching chat interface functionality

**Independent Test**: From homepage, click upload area, select image, see preview, submit with optional prompt, verify code generation starts

### Implementation for User Story 3

- [x] T030 [P] [US3] Update HomePage.vue to add image state management using existing useChatInput composable in `yu-ai-code-mother-frontend/src/pages/HomePage.vue`
- [x] T031 [P] [US3] Add onImagesChange and onImagesUpload handlers to ImageUploader component at line 401 in HomePage.vue
- [x] T032 [US3] Update createApp method to accept images parameter in HomePage.vue:190-220
- [x] T033 [US3] Add image upload logic before app creation request in createApp method
- [x] T034 [US3] Call uploadImage API for each selected image and collect image IDs in HomePage.vue
- [x] T035 [US3] Pass collected imageIds to app creation request payload in createApp method
- [x] T036 [US3] Update AppAddRequest DTO to include imageIds field in `yu-ai-code-mother-microservice/yu-ai-code-model/src/main/java/com/yupi/yuaicodemother/model/dto/app/AppAddRequest.java`
- [x] T037 [US3] Update AppServiceImpl.addApp method to process imageIds if provided in `yu-ai-code-mother-microservice/yu-ai-code-app/src/main/java/com/yupi/yuaicodemother/service/impl/AppServiceImpl.java`
- [x] T038 [US3] Add image validation (file type, size) on homepage before upload in HomePage.vue
- [x] T039 [US3] Display upload progress and preview for selected images on homepage
- [x] T040 [US3] Add error handling and user feedback for upload failures on homepage

**Checkpoint**: All user stories should now be independently functional

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories and edge case handling

- [ ] T041 [P] Add retry logic for transient COS upload failures with exponential backoff in CosManager
- [ ] T042 [P] Implement rate limiting for vision API calls to prevent quota exhaustion
- [ ] T043 [P] Add image URL expiration handling (detect and refresh expired URLs)
- [ ] T044 [P] Add metrics collection for image upload success/failure rates using Micrometer
- [ ] T045 [P] Add metrics for vision API response times and timeout rates
- [ ] T046 Add concurrent request handling validation (test with 10+ simultaneous uploads)
- [ ] T047 [P] Add unit tests for AppImageServiceImpl URL generation logic
- [ ] T048 [P] Add unit tests for ImageAnalysisServiceImpl timeout and error handling
- [ ] T049 [P] Add integration test for end-to-end image upload and display flow
- [ ] T050 [P] Update API documentation (Knife4j) for image upload endpoints
- [ ] T051 Code cleanup: Remove unused imports and commented code in modified files
- [ ] T052 Performance optimization: Add image caching headers for COS URLs
- [ ] T053 Security review: Validate image file types on server-side before storage
- [ ] T054 Run full test suite: `mvn test` to verify no regressions
- [ ] T055 Run build: `mvn clean install` to verify production build succeeds

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies - can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion - BLOCKS all user stories
- **User Stories (Phase 3-5)**: All depend on Foundational phase completion
  - User Story 1 (P1) and User Story 2 (P1) can proceed in parallel
  - User Story 3 (P2) can start after Foundational or in parallel with US1/US2
- **Polish (Phase 6)**: Depends on all user stories being complete

### User Story Dependencies

- **User Story 1 (P1 - Chat Image Display)**: Can start after Foundational (Phase 2) - No dependencies on other stories
- **User Story 2 (P1 - Image Analysis Fix)**: Can start after Foundational (Phase 2) - Shares code with US1 but independently testable
- **User Story 3 (P2 - Homepage Upload)**: Can start after Foundational (Phase 2) - Reuses components from US1/US2 but independently testable

### Within Each User Story

- Backend fixes before frontend validation
- URL generation before display verification
- Error handling before timeout implementation
- Core implementation before edge cases

### Parallel Opportunities

- Phase 1: All setup tasks (T002-T004) can run in parallel
- Phase 2: Tasks T008 and T009 can run in parallel
- Phase 3: Tasks T010-T012 (backend URL fixes) can run in parallel
- Phase 4: Tasks T025-T028 (frontend timeout handling) can run in parallel after backend is ready
- Phase 5: Tasks T030-T031 (frontend state management) can run in parallel
- Phase 6: All polish tasks marked [P] can run in parallel

---

## Parallel Example: User Story 1

```bash
# Launch all backend URL fixes together:
Task: "Fix image URL generation in AppImageServiceImpl.java:88"
Task: "Add URL validation before saving to database"
Task: "Add logging for image URL operations"

# After backend is complete, verify frontend:
Task: "Verify frontend AppChatPage.vue displays images correctly"
```

---

## Parallel Example: User Story 2

```bash
# Launch backend timeout and error handling together:
Task: "Add timeout configuration to VisionAnalysisService"
Task: "Add comprehensive logging for vision API calls"

# Launch frontend timeout handling together:
Task: "Add frontend timeout handler in useCodeGeneration.ts"
Task: "Add error event listener for business-error SSE events"
```

---

## Implementation Strategy

### MVP First (User Stories 1 & 2 Only - Both P1)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL - blocks all stories)
3. Complete Phase 3: User Story 1 (Chat Image Display)
4. Complete Phase 4: User Story 2 (Image Analysis Fix)
5. **STOP and VALIDATE**: Test both P1 stories together
6. Deploy/demo if ready

### Incremental Delivery

1. Complete Setup + Foundational → Foundation ready
2. Add User Story 1 → Test independently → Images display correctly
3. Add User Story 2 → Test independently → Analysis completes without hanging
4. **CHECKPOINT**: Deploy/Demo MVP (P1 stories complete)
5. Add User Story 3 → Test independently → Homepage upload works
6. Add Polish tasks → Final validation → Deploy complete feature

### Parallel Team Strategy

With multiple developers:

1. Team completes Setup + Foundational together
2. Once Foundational is done:
   - **Developer A**: User Story 1 (Chat Image Display) - Backend URL fixes
   - **Developer B**: User Story 2 (Image Analysis Fix) - Timeout and error handling
   - **Developer C**: User Story 3 (Homepage Upload) - Frontend integration
3. Stories complete and integrate independently

---

## Notes

- **Critical Fix**: T010-T011 (URL generation) is the root cause of both broken display and analysis failures
- **Priority**: Focus on US1 and US2 first (both P1) as they fix critical user-blocking issues
- **Testing Strategy**: Manual testing required for each story checkpoint since no automated tests specified
- **Validation**: Test with real images >5MB and multiple concurrent users before deploying
- **Rollback Plan**: Keep old code paths commented until new URL generation is validated in production
- Each user story should be independently completable and testable
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- **Edge Cases**: Pay special attention to T041-T043 for production stability

---

## Success Criteria Mapping

- **SC-001** (100% images display correctly): Validated by User Story 1 completion
- **SC-002** (30s response time): Validated by User Story 2 timeout implementation
- **SC-003** (Homepage upload works): Validated by User Story 3 completion
- **SC-004** (No indefinite generating state): Validated by User Story 2 error handling
- **SC-005** (10 concurrent requests): Validated by T046 in Polish phase
- **SC-006** (<5% error rate): Monitored by T044-T045 metrics
- **SC-007** (Clear error messages): Validated by User Story 2 error event handling
