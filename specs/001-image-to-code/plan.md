# Implementation Plan: Image to Code Generation

**Branch**: `001-image-to-code` | **Date**: 2025-11-01 | **Spec**: [spec.md](./spec.md)
**Input**: Feature specification from `/specs/001-image-to-code/spec.md`

## Summary

Implement an image-to-code generation feature that allows authenticated users to upload UI screenshots (PNG, JPG, JPEG, WebP up to 10MB) and receive generated frontend code (HTML/CSS/JavaScript). The system will support single and batch uploads (up to 10 images), maintain 30-day generation history, handle 3-minute processing timeouts for complex images, and provide syntax-highlighted code with one-click copy and download capabilities.

## Technical Context

**Language/Version**: 
- Backend: Java 21 with Spring Boot 3.5.4
- Frontend: Vue 3 with TypeScript, Vite 7

**Primary Dependencies**: 
- Backend: Spring Boot Web, Spring Session Redis, Redisson, Spring AOP
- Frontend: Vue 3.5, Ant Design Vue 4.2, Axios, Pinia 3, highlight.js, markdown-it

**Storage**: 
- Database: NEEDS CLARIFICATION - MySQL/PostgreSQL for persistent storage
- Cache: Redis (already configured via Spring Session)
- File Storage: NEEDS CLARIFICATION - Local filesystem, OSS (Aliyun/AWS S3), or MinIO for uploaded images

**Testing**: 
- Backend: JUnit 5 with Spring Boot Test
- Frontend: Vitest (recommended for Vite projects)

**Target Platform**: 
- Backend: JVM-based server (Linux/Docker)
- Frontend: Modern browsers (Chrome, Firefox, Safari, Edge latest versions)

**Project Type**: Web application (separate frontend and backend microservices)

**Performance Goals**: 
- Image upload: Complete in <5 seconds for files up to 10MB
- Code generation: <30 seconds for typical screenshots (<2MB)
- API response time: <200ms for non-AI endpoints
- Support 100 concurrent users

**Constraints**: 
- Maximum image size: 10MB
- Batch upload limit: 10 images per request
- Processing timeout: 3 minutes for complex images
- History retention: 30 days minimum

**Scale/Scope**: 
- Expected users: 1000+ developers
- Daily generations: 5000-10000
- Storage growth: ~500MB-2GB per day (images + metadata)

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

**Status**: Constitution file contains template placeholders only. No project-specific principles defined yet.

**Default Gates Applied**:
- ✅ **Modularity**: New feature will be implemented as a separate microservice module (`yu-ai-code-image`) following existing pattern
- ✅ **Testing Required**: Contract tests for API, integration tests for AI service calls, unit tests for business logic
- ✅ **Clear Contracts**: OpenAPI specification will be generated for all new endpoints
- ⚠️ **Complexity Justification Required**: Will integrate with external AI service (NEEDS CLARIFICATION on which AI provider)

## Project Structure

### Documentation (this feature)

```text
specs/001-image-to-code/
├── plan.md              # This file (/speckit.plan command output)
├── research.md          # Phase 0 output (/speckit.plan command)
├── data-model.md        # Phase 1 output (/speckit.plan command)
├── quickstart.md        # Phase 1 output (/speckit.plan command)
├── contracts/           # Phase 1 output (/speckit.plan command)
│   └── image-to-code-api.yaml
└── tasks.md             # Phase 2 output (/speckit.tasks command - NOT created by /speckit.plan)
```

### Source Code (repository root)

```text
# Web application structure (frontend + backend microservices)

# Backend: Microservice architecture
yu-ai-code-mother-microservice/
├── yu-ai-code-ai/           # Existing: AI service integration
├── yu-ai-code-app/          # Existing: Main application module
├── yu-ai-code-client/       # Existing: Client SDK
├── yu-ai-code-common/       # Existing: Common utilities
├── yu-ai-code-model/        # Existing: Domain models
├── yu-ai-code-screenshot/   # Existing: Screenshot service (may be repurposed/extended)
├── yu-ai-code-user/         # Existing: User service
└── yu-ai-code-image/        # NEW: Image-to-code generation module
    ├── src/main/java/com/yupi/yuaicodemother/
    │   ├── controller/      # REST API endpoints
    │   ├── service/         # Business logic
    │   │   ├── ImageUploadService.java
    │   │   ├── CodeGenerationService.java
    │   │   └── GenerationHistoryService.java
    │   ├── model/           # Request/Response DTOs
    │   ├── mapper/          # Database mappers (MyBatis/JPA)
    │   └── client/          # AI service client
    └── src/test/java/
        ├── contract/        # API contract tests
        ├── integration/     # Integration tests with AI service
        └── unit/            # Unit tests

# Frontend: Vue 3 application
yu-ai-code-mother-frontend/
├── src/
│   ├── api/                 # Existing: API clients
│   │   └── imageToCode.ts   # NEW: Image-to-code API client
│   ├── pages/               # Existing: Page components
│   │   └── ImageToCodePage.vue  # NEW: Main feature page
│   ├── components/          # Existing: Reusable components
│   │   └── imageToCode/     # NEW: Feature-specific components
│   │       ├── ImageUpload.vue
│   │       ├── CodeDisplay.vue
│   │       ├── GenerationHistory.vue
│   │       └── BatchUploadPanel.vue
│   ├── stores/              # Existing: Pinia stores
│   │   └── imageToCode.ts   # NEW: State management
│   └── utils/               # Existing: Utilities
└── tests/
    └── imageToCode/         # NEW: Component and integration tests
```

**Structure Decision**: Following the existing microservice architecture pattern. The new `yu-ai-code-image` module will be a Spring Boot microservice that integrates with existing modules (yu-ai-code-ai for AI calls, yu-ai-code-user for authentication). Frontend will add new pages and components to the existing Vue 3 application structure.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| External AI Service Dependency | Core feature requires AI vision model to analyze images and generate code | In-house ML model development would take months and require specialized expertise; existing AI services (GPT-4 Vision, Claude 3, Gemini Pro Vision) provide production-ready capabilities |
| File Storage Service | Need to persist uploaded images for history feature and re-processing | Storing binary data in database would cause performance issues at scale; file storage service (OSS/S3/MinIO) is industry standard for image handling |
