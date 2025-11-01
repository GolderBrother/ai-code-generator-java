# Tasks: Image to Code Generation

**Input**: Design documents from `/specs/001-image-to-code/`
**Prerequisites**: plan.md (tech stack), spec.md (user stories), research.md (decisions), data-model.md (schema), contracts/ (API spec)

**Tests**: Not explicitly requested in specification - focusing on implementation tasks only.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

- **Backend**: `yu-ai-code-mother-microservice/yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/`
- **Frontend**: `yu-ai-code-mother-frontend/src/`
- **Database**: SQL scripts in `specs/001-image-to-code/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization and module structure creation

- [X] T001 Create backend module directory structure at yu-ai-code-mother-microservice/yu-ai-code-image/
- [X] T002 Create pom.xml for yu-ai-code-image module with dependencies (Spring Boot Web, JPA, Security, WebSocket, Aliyun OSS, Alibaba AI, Tika)
- [X] T003 Add yu-ai-code-image module to parent pom.xml in yu-ai-code-mother-microservice/pom.xml
- [X] T004 [P] Create application.yml configuration file in yu-ai-code-image/src/main/resources/application.yml
- [X] T005 [P] Create main application class YuAiCodeImageApplication.java in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/
- [X] T006 [P] Create frontend component directory structure at yu-ai-code-mother-frontend/src/components/imageToCode/
- [X] T007 [P] Create database initialization SQL script specs/001-image-to-code/schema.sql with all 5 tables

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

- [X] T008 Create database schema by executing schema.sql (5 tables: image_upload, code_generation, generation_history, batch_generation, batch_generation_item)
- [X] T009 [P] Create ImageUpload entity in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/entity/ImageUpload.java
- [X] T010 [P] Create CodeGeneration entity in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/entity/CodeGeneration.java
- [X] T011 [P] Create GenerationHistory entity in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/entity/GenerationHistory.java
- [X] T012 [P] Create BatchGeneration entity in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/entity/BatchGeneration.java
- [X] T013 [P] Create BatchGenerationItem entity in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/entity/BatchGenerationItem.java
- [X] T014 [P] Create enum classes (UploadStatus, GenerationStatus, ActionType, BatchStatus) in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/enums/
- [X] T015 Create ImageUploadRepository interface in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/repository/ImageUploadRepository.java
- [X] T016 [P] Create CodeGenerationRepository interface in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/repository/CodeGenerationRepository.java
- [X] T017 [P] Create GenerationHistoryRepository interface in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/repository/GenerationHistoryRepository.java
- [X] T018 [P] Create BatchGenerationRepository interface in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/repository/BatchGenerationRepository.java
- [X] T019 Configure Spring Security to integrate with existing yu-ai-code-user module in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/config/SecurityConfig.java
- [X] T020 [P] Configure CORS for frontend integration in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/config/CorsConfig.java
- [X] T021 [P] Create global exception handler in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/exception/GlobalExceptionHandler.java
- [X] T022 [P] Create custom exception classes (ImageValidationException, StorageException, AIServiceException, QuotaExceededException) in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/exception/
- [X] T023 [P] Create common response DTOs (BaseResponse, ErrorResponse, SuccessResponse) in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/common/
- [X] T024 Create FileStorageService interface in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/FileStorageService.java
- [X] T025 Implement LocalFileStorageService for development in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/LocalFileStorageService.java
- [ ] T026 [P] Implement AliyunOSSStorageService for production in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/AliyunOSSStorageService.java
- [X] T027 Create CodeGenerationProvider interface in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/client/CodeGenerationProvider.java
- [ ] T028 Implement QwenVLProvider for Alibaba Qwen-VL integration in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/client/impl/QwenVLProvider.java
- [X] T029 [P] Create FileValidationUtil with multi-layer validation (MIME, magic number, ImageIO) in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/util/FileValidationUtil.java
- [X] T030 [P] Create QuotaService for daily rate limiting using Redis in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/QuotaService.java

**Checkpoint**: Foundation ready - user story implementation can now begin in parallel

---

## Phase 3: User Story 1 - Upload Single Screenshot and Generate Code (Priority: P1) 🎯 MVP

**Goal**: Allow authenticated users to upload a single image, generate frontend code, and copy it to clipboard

**Independent Test**: Upload a screenshot (e.g., simple webpage), click "Generate Code", verify HTML/CSS is displayed with syntax highlighting, click "Copy Code" and verify clipboard

### Implementation for User Story 1 - Backend

- [X] T031 [P] [US1] Create ImageUploadRequest DTO in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/request/ImageUploadRequest.java
- [X] T032 [P] [US1] Create ImageUploadResponse DTO in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/response/ImageUploadResponse.java
- [X] T033 [P] [US1] Create GenerateCodeRequest DTO in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/request/GenerateCodeRequest.java
- [X] T034 [P] [US1] Create CodeGenerationResponse DTO in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/response/CodeGenerationResponse.java
- [X] T035 [P] [US1] Create GenerationDetailResponse DTO in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/response/GenerationDetailResponse.java
- [X] T036 [US1] Implement ImageUploadService.uploadImage() method in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/ImageUploadServiceImpl.java
- [X] T037 [US1] Implement CodeGenerationService.generateCode() method in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/CodeGenerationServiceImpl.java
- [X] T038 [US1] Implement CodeGenerationService.getGeneration() method in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/CodeGenerationServiceImpl.java
- [X] T039 [US1] Create ImageToCodeController with POST /api/v1/image-to-code/upload endpoint in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/controller/ImageToCodeController.java
- [X] T040 [US1] Add POST /api/v1/image-to-code/generate/{imageId} endpoint to ImageToCodeController
- [X] T041 [US1] Add GET /api/v1/image-to-code/generation/{generationId} endpoint to ImageToCodeController
- [X] T042 [US1] Add GET /api/v1/image-to-code/quota endpoint to ImageToCodeController
- [X] T043 [US1] Implement quota checking logic before image upload in ImageUploadService

### Implementation for User Story 1 - Frontend

- [X] T044 [P] [US1] Generate TypeScript API client from OpenAPI spec using openapi2ts at yu-ai-code-mother-frontend/src/api/imageToCode.ts
- [X] T045 [P] [US1] Create Pinia store for image-to-code state in yu-ai-code-mother-frontend/src/stores/imageToCode.ts
- [X] T046 [P] [US1] Create ImageUpload.vue component in yu-ai-code-mother-frontend/src/components/imageToCode/ImageUpload.vue
- [X] T047 [P] [US1] Create CodeDisplay.vue component with highlight.js integration in yu-ai-code-mother-frontend/src/components/imageToCode/CodeDisplay.vue
- [X] T048 [P] [US1] Create QuotaDisplay.vue component in yu-ai-code-mother-frontend/src/components/imageToCode/QuotaDisplay.vue
- [X] T049 [US1] Create main ImageToCodePage.vue in yu-ai-code-mother-frontend/src/pages/ImageToCodePage.vue
- [X] T050 [US1] Implement file upload logic with drag-and-drop support in ImageUpload.vue
- [X] T051 [US1] Implement image preview display after upload in ImageUpload.vue
- [X] T052 [US1] Implement "Generate Code" button with loading state in ImageToCodePage.vue
- [X] T053 [US1] Implement code display with syntax highlighting in CodeDisplay.vue
- [X] T054 [US1] Implement one-click copy to clipboard functionality in CodeDisplay.vue
- [X] T055 [US1] Implement visual feedback for successful copy in CodeDisplay.vue
- [X] T056 [US1] Implement file validation on frontend (size, type) before upload in ImageUpload.vue
- [X] T057 [US1] Implement error message display with Ant Design Message component in ImageToCodePage.vue
- [X] T058 [US1] Add route for /image-to-code in yu-ai-code-mother-frontend/src/router/index.ts

**Checkpoint**: At this point, User Story 1 should be fully functional - users can upload single image, generate code, and copy to clipboard

---

## Phase 4: User Story 2 - Upload Multiple Screenshots for Batch Processing (Priority: P2)

**Goal**: Allow users to upload 2-10 images simultaneously and generate code for each with real-time progress tracking

**Independent Test**: Select 3-5 images for upload, verify thumbnails appear, click "Generate Code for All", observe progress updates via WebSocket, verify each result can be viewed and copied individually

### Implementation for User Story 2 - Backend

- [ ] T059 [P] [US2] Create BatchUploadRequest DTO in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/request/BatchUploadRequest.java
- [ ] T060 [P] [US2] Create BatchUploadResponse DTO in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/response/BatchUploadResponse.java
- [ ] T061 [P] [US2] Create BatchGenerationResponse DTO in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/response/BatchGenerationResponse.java
- [ ] T062 [P] [US2] Create BatchStatusResponse DTO in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/response/BatchStatusResponse.java
- [ ] T063 [US2] Implement BatchGenerationService.uploadBatch() method in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/BatchGenerationServiceImpl.java
- [ ] T064 [US2] Implement BatchGenerationService.generateBatchCode() with async processing in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/BatchGenerationServiceImpl.java
- [ ] T065 [US2] Configure Spring @Async with custom thread pool (5 workers) in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/config/AsyncConfig.java
- [ ] T066 [US2] Implement BatchGenerationService.getBatchStatus() method in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/BatchGenerationServiceImpl.java
- [ ] T067 [US2] Configure WebSocket for batch progress updates in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/config/WebSocketConfig.java
- [ ] T068 [US2] Create WebSocket handler for batch notifications in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/websocket/BatchProgressHandler.java
- [ ] T069 [US2] Add POST /api/v1/image-to-code/upload/batch endpoint to ImageToCodeController
- [ ] T070 [US2] Add POST /api/v1/image-to-code/generate/batch/{batchId} endpoint to ImageToCodeController
- [ ] T071 [US2] Add GET /api/v1/image-to-code/batch/{batchId}/status endpoint to ImageToCodeController

### Implementation for User Story 2 - Frontend

- [ ] T072 [P] [US2] Create BatchUploadPanel.vue component in yu-ai-code-mother-frontend/src/components/imageToCode/BatchUploadPanel.vue
- [ ] T073 [P] [US2] Create BatchProgressTracker.vue component in yu-ai-code-mother-frontend/src/components/imageToCode/BatchProgressTracker.vue
- [ ] T074 [P] [US2] Create BatchResultsViewer.vue component in yu-ai-code-mother-frontend/src/components/imageToCode/BatchResultsViewer.vue
- [ ] T075 [US2] Implement multiple file selection (max 10) in BatchUploadPanel.vue
- [ ] T076 [US2] Implement thumbnail grid display for uploaded images in BatchUploadPanel.vue
- [ ] T077 [US2] Implement WebSocket connection setup in Pinia store (imageToCode.ts)
- [ ] T078 [US2] Implement batch upload API call with progress tracking in Pinia store
- [ ] T079 [US2] Implement "Generate Code for All" button in BatchUploadPanel.vue
- [ ] T080 [US2] Implement real-time progress updates via WebSocket in BatchProgressTracker.vue
- [ ] T081 [US2] Implement individual result viewing (click thumbnail to view code) in BatchResultsViewer.vue
- [ ] T082 [US2] Implement separate copy button for each batch result in BatchResultsViewer.vue
- [ ] T083 [US2] Add batch upload tab to ImageToCodePage.vue

**Checkpoint**: At this point, User Stories 1 AND 2 should both work independently - single uploads work, batch uploads (2-10 images) work with progress tracking

---

## Phase 5: User Story 3 - View Generation History (Priority: P3)

**Goal**: Allow users to access their past 30 days of code generations with thumbnails, timestamps, and ability to view/delete

**Independent Test**: Generate code for 2-3 images, navigate to History tab, verify list shows recent conversions with thumbnails and timestamps, click entry to view original image and code, delete an entry and verify removal

### Implementation for User Story 3 - Backend

- [ ] T084 [P] [US3] Create HistoryQueryRequest DTO with pagination in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/request/HistoryQueryRequest.java
- [ ] T085 [P] [US3] Create HistoryResponse DTO with pagination in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/response/HistoryResponse.java
- [ ] T086 [P] [US3] Create HistoryItemDTO in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/model/dto/response/HistoryItemDTO.java
- [ ] T087 [US3] Implement GenerationHistoryService.getHistory() with pagination in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/GenerationHistoryServiceImpl.java
- [ ] T088 [US3] Implement GenerationHistoryService.recordAction() for tracking VIEW, COPY, DOWNLOAD, DELETE actions in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/GenerationHistoryServiceImpl.java
- [ ] T089 [US3] Implement CodeGenerationService.deleteGeneration() for soft delete in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/CodeGenerationServiceImpl.java
- [ ] T090 [US3] Add GET /api/v1/image-to-code/history endpoint with pagination to ImageToCodeController
- [ ] T091 [US3] Add DELETE /api/v1/image-to-code/generation/{generationId} endpoint to ImageToCodeController
- [ ] T092 [US3] Create scheduled job for 30-day retention cleanup in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/scheduled/DataRetentionScheduler.java
- [ ] T093 [US3] Implement automatic history action logging on VIEW/COPY operations in CodeGenerationService

### Implementation for User Story 3 - Frontend

- [ ] T094 [P] [US3] Create GenerationHistory.vue component in yu-ai-code-mother-frontend/src/components/imageToCode/GenerationHistory.vue
- [ ] T095 [P] [US3] Create HistoryListItem.vue component in yu-ai-code-mother-frontend/src/components/imageToCode/HistoryListItem.vue
- [ ] T096 [P] [US3] Create HistoryDetailModal.vue component in yu-ai-code-mother-frontend/src/components/imageToCode/HistoryDetailModal.vue
- [ ] T097 [US3] Implement history list display with pagination in GenerationHistory.vue
- [ ] T098 [US3] Implement thumbnail display for each history item in HistoryListItem.vue
- [ ] T099 [US3] Implement timestamp formatting in HistoryListItem.vue
- [ ] T100 [US3] Implement "View Details" modal showing original image and code in HistoryDetailModal.vue
- [ ] T101 [US3] Implement delete button with confirmation dialog in HistoryListItem.vue
- [ ] T102 [US3] Implement history refresh after delete in GenerationHistory.vue
- [ ] T103 [US3] Add history tab to ImageToCodePage.vue
- [ ] T104 [US3] Implement empty state when no history exists in GenerationHistory.vue

**Checkpoint**: All user stories should now be independently functional - single upload, batch upload, and history viewing all work

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories and final production readiness

- [ ] T105 [P] Implement CodeGenerationService.downloadCode() for HTML file download in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/CodeGenerationServiceImpl.java
- [ ] T106 [P] Implement CodeGenerationService.downloadCodeAsZip() for ZIP export in yu-ai-code-image/src/main/java/com/yupi/yuaicodemother/service/impl/CodeGenerationServiceImpl.java
- [ ] T107 [P] Add GET /api/v1/image-to-code/generation/{generationId}/download endpoint to ImageToCodeController
- [ ] T108 [P] Implement download button in CodeDisplay.vue component
- [ ] T109 Add loading spinners for all async operations in frontend components
- [ ] T110 [P] Implement detailed error messages for all edge cases (file too large, invalid type, AI timeout, service unavailable) in GlobalExceptionHandler
- [ ] T111 [P] Add request/response logging with SLF4J in all service classes
- [ ] T112 [P] Configure Aliyun OSS lifecycle policy for 30-day auto-deletion in application.yml
- [ ] T113 Implement responsive design for mobile/tablet in all Vue components
- [ ] T114 [P] Add dark mode support for syntax highlighting in CodeDisplay.vue
- [ ] T115 [P] Create Docker Compose file for local development (MySQL, Redis) at project root docker-compose.yml
- [ ] T116 [P] Update quickstart.md with final setup instructions and test scenarios
- [ ] T117 Add OpenAPI documentation annotations to all controller endpoints
- [ ] T118 [P] Configure Spring Boot Actuator health checks in application.yml
- [ ] T119 Test complete workflow per quickstart.md validation steps
- [ ] T120 Code review and refactoring for production readiness

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies - can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion - BLOCKS all user stories
- **User Stories (Phase 3, 4, 5)**: All depend on Foundational phase completion
  - User stories can then proceed in parallel (if staffed)
  - Or sequentially in priority order (P1 → P2 → P3)
- **Polish (Phase 6)**: Depends on all desired user stories being complete

### User Story Dependencies

- **User Story 1 (P1)**: Can start after Foundational (Phase 2) - No dependencies on other stories
- **User Story 2 (P2)**: Can start after Foundational (Phase 2) - Reuses ImageUpload/CodeGeneration entities from US1 but independently testable
- **User Story 3 (P3)**: Can start after Foundational (Phase 2) - Uses CodeGeneration data but independently testable

### Within Each User Story

- Backend DTOs can be created in parallel
- Backend services depend on DTOs being created
- Frontend components can be developed in parallel with backend
- Controllers depend on services being implemented
- Frontend pages depend on components and API client

### Parallel Opportunities

**Setup Phase (Phase 1):**
- T003, T004, T005, T006, T007 can all run in parallel after T001-T002 complete

**Foundational Phase (Phase 2):**
- T009-T013 (all entities) can run in parallel after T008
- T014 (enums) can run parallel with entities
- T015-T018 (repositories) can run in parallel after entities complete
- T019-T023 (configs and exceptions) can run in parallel
- T024-T026 (storage services) can run in parallel
- T027-T028 (AI providers) can run in parallel
- T029-T030 (utils and quota) can run in parallel

**User Story 1:**
- T031-T035 (DTOs) can run in parallel
- T044-T048 (frontend components) can run in parallel with backend development
- T050-T058 (frontend UI logic) can be divided among components

**User Story 2:**
- T059-T062 (DTOs) can run in parallel
- T072-T074 (frontend components) can run in parallel with backend
- Backend and frontend teams can work in parallel once DTOs/contracts are agreed

**User Story 3:**
- T084-T086 (DTOs) can run in parallel
- T094-T096 (frontend components) can run in parallel with backend
- Backend and frontend can proceed in parallel

**Polish Phase:**
- T105-T108, T109-T112, T113-T115, T116-T118 can all run in parallel

---

## Parallel Example: User Story 1 - Backend

```bash
# Launch all DTO creation tasks together:
Task T031: "Create ImageUploadRequest DTO"
Task T032: "Create ImageUploadResponse DTO"
Task T033: "Create GenerateCodeRequest DTO"
Task T034: "Create CodeGenerationResponse DTO"
Task T035: "Create GenerationDetailResponse DTO"
```

## Parallel Example: User Story 1 - Frontend

```bash
# Launch all component creation tasks together:
Task T046: "Create ImageUpload.vue component"
Task T047: "Create CodeDisplay.vue component"
Task T048: "Create QuotaDisplay.vue component"
```

## Parallel Example: User Story 2

```bash
# Backend DTOs:
Task T059: "Create BatchUploadRequest DTO"
Task T060: "Create BatchUploadResponse DTO"
Task T061: "Create BatchGenerationResponse DTO"
Task T062: "Create BatchStatusResponse DTO"

# Frontend components (can run parallel with backend):
Task T072: "Create BatchUploadPanel.vue"
Task T073: "Create BatchProgressTracker.vue"
Task T074: "Create BatchResultsViewer.vue"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup (T001-T007)
2. Complete Phase 2: Foundational (T008-T030) - **CRITICAL - blocks all stories**
3. Complete Phase 3: User Story 1 (T031-T058)
4. **STOP and VALIDATE**: Test User Story 1 independently using quickstart.md test scenarios
5. Deploy/demo if ready - users can upload single images and generate code

### Incremental Delivery

1. Setup + Foundational → Foundation ready (T001-T030)
2. Add User Story 1 → Test independently → **Deploy/Demo MVP** (T031-T058)
3. Add User Story 2 → Test independently → Deploy/Demo (T059-T083)
4. Add User Story 3 → Test independently → Deploy/Demo (T084-T104)
5. Polish phase → Production ready (T105-T120)
6. Each story adds value without breaking previous stories

### Parallel Team Strategy

With 3+ developers after Foundational phase completes:

**Scenario A: Feature-based parallelism**
- Developer A: User Story 1 (full-stack: backend T031-T043 + frontend T044-T058)
- Developer B: User Story 2 (full-stack: backend T059-T071 + frontend T072-T083)
- Developer C: User Story 3 (full-stack: backend T084-T093 + frontend T094-T104)

**Scenario B: Layer-based parallelism**
- Backend Team: T031-T043 (US1), then T059-T071 (US2), then T084-T093 (US3)
- Frontend Team: T044-T058 (US1), then T072-T083 (US2), then T094-T104 (US3)
- Teams sync at story boundaries

**Scenario C: Component-based parallelism within stories**
- Dev 1: DTOs and repositories
- Dev 2: Services and business logic
- Dev 3: Controllers and API endpoints
- Dev 4: Frontend components
- Dev 5: Frontend pages and routing

---

## Notes

- **[P] tasks**: Different files, no dependencies - safe for parallel execution
- **[Story] label**: Maps task to specific user story for traceability and independent testing
- **Each user story delivers independently**: Can be deployed and tested without others
- **Foundational phase is critical**: Must be 100% complete before any story work begins
- **Commit strategy**: Commit after each task or logical group of related tasks
- **Checkpoints**: Stop at phase boundaries to validate story independently
- **File paths**: All paths are absolute from project root to avoid ambiguity
- **Database**: Ensure MySQL and Redis are running before starting backend development
- **AI API Keys**: Configure Qwen-VL or alternative AI provider API keys in application.yml
- **Storage**: Development uses local filesystem (upload/images/), production uses Aliyun OSS

---

## Task Count Summary

- **Phase 1 (Setup)**: 7 tasks
- **Phase 2 (Foundational)**: 23 tasks
- **Phase 3 (User Story 1)**: 28 tasks
- **Phase 4 (User Story 2)**: 25 tasks
- **Phase 5 (User Story 3)**: 21 tasks
- **Phase 6 (Polish)**: 16 tasks

**Total**: 120 tasks

**MVP Scope (US1 only)**: 58 tasks (Setup + Foundational + US1)
**Parallel opportunities**: 60+ tasks marked [P] can run concurrently
