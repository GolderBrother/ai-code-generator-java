# Research: Image to Code Generation

**Feature**: 001-image-to-code  
**Date**: 2025-11-01  
**Status**: Complete

## Research Questions

This document resolves all NEEDS CLARIFICATION items identified in the Technical Context of plan.md.

---

## 1. Database Selection for Persistent Storage

**Question**: Which relational database should be used for storing generation metadata and history?

**Decision**: MySQL 8.0+

**Rationale**: 
- Spring Boot ecosystem has excellent MySQL support with Spring Data JPA
- Mature transaction support for tracking image uploads and generation status
- JSON column type available for storing flexible metadata
- Wide adoption in Java microservice architectures
- Cost-effective for the expected scale (1000+ users, 5000-10000 daily generations)
- Existing team likely has MySQL experience based on Spring Boot stack choice

**Alternatives Considered**:
- **PostgreSQL**: More advanced features (better JSON support, full-text search), but adds complexity if team is more familiar with MySQL. Would be preferred if complex querying on generation metadata is needed.
- **MongoDB**: Good for flexible schemas, but adds NoSQL learning curve and may complicate transactions across image upload → generation → history updates.

**Implementation Details**:
- Use Spring Data JPA with Hibernate
- Schema includes: `user_images` (upload metadata), `code_generations` (generated code), `generation_history` (user activity tracking)
- Enable MySQL JSON columns for storing flexible generation parameters and AI responses

---

## 2. File Storage Service for Images

**Question**: Where should uploaded images be stored?

**Decision**: Aliyun OSS (Object Storage Service) with fallback capability to local filesystem for development

**Rationale**:
- Based on Chinese package name "yupi" and common China-based development patterns, Aliyun OSS is most appropriate
- Industry-standard object storage with 99.995% availability SLA
- Built-in CDN integration for fast image retrieval
- Automatic image processing capabilities (resize, compress, watermark)
- Cost-effective: ~¥0.12/GB/month for standard storage
- SDK has excellent Spring Boot integration
- Supports presigned URLs for secure, temporary access to images
- Scales automatically without infrastructure management

**Alternatives Considered**:
- **Local Filesystem**: Simple for development but doesn't scale, lacks redundancy, requires manual backup strategies. Will be used for local development environment only.
- **AWS S3**: Global leader but higher cost in China region and potential network latency for China-based users.
- **MinIO**: Self-hosted S3-compatible storage, good for on-premise requirements but adds operational overhead (server maintenance, backups, scaling).
- **Tencent Cloud COS**: Comparable to Aliyun OSS, but Aliyun has broader ecosystem integration.

**Implementation Details**:
- Use `aliyun-sdk-oss` dependency
- Store images with naming pattern: `{userId}/{timestamp}-{uuid}.{extension}`
- Configure bucket with 30-day lifecycle policy to auto-delete old images (matching history retention)
- Enable HTTPS-only access
- Use presigned URLs with 1-hour expiration for frontend display
- Development environment uses local filesystem under `upload/images/` directory

---

## 3. AI Service Provider for Image-to-Code Generation

**Question**: Which AI vision model service should power the code generation?

**Decision**: Multi-provider strategy with primary provider: Alibaba Cloud Qwen-VL (通义千问视觉) or Baidu Wenxin (文心一言)

**Rationale**:
- **For China-based deployment**: Alibaba Qwen-VL and Baidu Wenxin have:
  - Native China region deployment (faster, no international API latency)
  - Compliance with Chinese data residency regulations
  - Competitive pricing optimized for China market
  - Chinese language prompt optimization (useful if UI screenshots contain Chinese text)
  - Proven track record with vision-language tasks
  
- **Abstraction strategy**: Implement provider interface to support multiple backends:
  ```java
  interface CodeGenerationProvider {
      CodeGenerationResult generateCode(byte[] image, GenerationOptions options);
  }
  ```
  
- This allows easy switching between:
  - Qwen-VL (primary for China)
  - Baidu Wenxin (backup/alternative for China)
  - OpenAI GPT-4 Vision (if international deployment needed)
  - Anthropic Claude 3 Vision (alternative with strong coding capabilities)

**Alternatives Considered**:
- **OpenAI GPT-4 Vision**: Best-in-class accuracy, excellent code generation, but:
  - Requires international API access (potential blocking/slowness in China)
  - Higher cost (~$0.01-0.03 per image)
  - API key management complexity for China deployment
  
- **Anthropic Claude 3 Sonnet/Opus**: Excellent vision and coding, but same China access challenges as OpenAI
  
- **Google Gemini Pro Vision**: Strong multimodal capabilities but limited China availability
  
- **Self-hosted open source (LLaVA, CogVLM)**: No API costs but requires significant GPU infrastructure, model expertise, and ongoing maintenance

**Implementation Details**:
- Primary: Integrate Alibaba Cloud DashScope API for Qwen-VL
- Dependency: `com.alibaba.cloud:spring-cloud-starter-alibaba-ai`
- Configuration: Support provider switching via application.yml
- Prompt engineering: Develop optimized system prompt for UI-to-code task
  - Include instructions for semantic HTML, accessible markup, responsive CSS
  - Specify output format (separate HTML/CSS/JS or combined)
  - Request component identification and naming conventions
- Timeout: 3-minute max per image (as per spec)
- Retry logic: 2 retries with exponential backoff for transient failures
- Fallback: If primary provider fails, automatically try backup provider (Baidu Wenxin)

**Cost Estimation**:
- Qwen-VL: ~¥0.008-0.02 per image analysis
- At 10,000 daily generations: ~¥80-200/day (~¥2,400-6,000/month)
- Comparable to OpenAI's pricing but with better China network performance

---

## 4. Authentication Integration Approach

**Question**: How should the new module integrate with existing user authentication?

**Decision**: Leverage existing `yu-ai-code-user` module via Spring Security and Redis session sharing

**Rationale**:
- Existing infrastructure already has:
  - Spring Session with Redis (from pom.xml)
  - User service module (`yu-ai-code-user`)
  - Session-based authentication pattern
  
- Minimal changes needed:
  - New module includes `spring-boot-starter-security`
  - Shares Redis session store with other services
  - Imports user service as dependency for user info lookup
  
- Provides:
  - Single sign-on across microservices
  - Centralized user management
  - Consistent auth patterns across codebase

**Implementation Details**:
- Add `yu-ai-code-user` as Maven dependency in `yu-ai-code-image/pom.xml`
- Configure Spring Security filter chain to validate session
- Extract user ID from SecurityContext for tracking generations
- Implement rate limiting per user (e.g., 100 generations/day) using Redis counters
- Add @PreAuthorize annotations on controller methods

---

## 5. File Format Validation Strategy

**Question**: How should image file validation be implemented?

**Decision**: Multi-layer validation: MIME type check + magic number verification + image parsing

**Rationale**:
- **Layer 1 - MIME type**: Fast initial filter, catches obvious wrong extensions
- **Layer 2 - Magic numbers**: Prevents extension spoofing (e.g., .exe renamed to .jpg)
- **Layer 3 - Image parsing**: Attempt to decode image to verify it's actually valid
- Defense in depth prevents malicious uploads

**Implementation Details**:
- Use Apache Tika for MIME detection and magic number verification
- Accepted MIME types: `image/png`, `image/jpeg`, `image/webp`
- Magic number verification for:
  - PNG: `89 50 4E 47` (‰PNG)
  - JPEG: `FF D8 FF`
  - WebP: `52 49 46 46 ... 57 45 42 50` (RIFF...WEBP)
- ImageIO parsing to validate image can be decoded
- Reject if any validation layer fails with specific error message
- Size validation: Reject if >10MB before attempting full processing

---

## 6. Code Syntax Highlighting Implementation

**Question**: Frontend syntax highlighting approach for generated code?

**Decision**: Use highlight.js (already in package.json dependencies)

**Rationale**:
- Already installed in frontend project
- Supports all target languages (HTML, CSS, JavaScript)
- Lightweight (~50KB minified)
- Automatic language detection
- Theme support for light/dark modes
- Easy Vue 3 integration

**Implementation Details**:
- Import highlight.js in CodeDisplay component
- Use auto-detection: `hljs.highlightAuto(code)`
- Apply theme: `github` for light mode, `github-dark` for dark mode
- Wrap in `<pre><code>` with proper classes
- Line numbers: Use `highlightjs-line-numbers.js` plugin
- Render in read-only mode with copy button overlay

**Alternative Considered**:
- **Prism.js**: Also in dependencies, slightly smaller, but highlight.js has better auto-detection

---

## 7. Batch Processing Strategy

**Question**: How should batch uploads (up to 10 images) be processed?

**Decision**: Asynchronous parallel processing with progress updates via WebSocket or SSE

**Rationale**:
- Processing 10 images sequentially could take 5+ minutes (10 × 30 seconds)
- Parallel processing reduces total time to ~30-60 seconds (limited by AI service rate limits)
- Real-time progress updates improve UX per spec requirement FR-007
- WebSocket/SSE allows backend to push status updates as each image completes

**Implementation Details**:
- Backend:
  - Accept batch upload as multipart form data
  - Create batch job record with unique ID
  - Use Spring @Async with custom thread pool (size: 5 workers)
  - Process images in parallel, max 5 concurrent AI calls
  - Publish progress events to Redis pub/sub or use Spring WebSocket
  
- Frontend:
  - Establish WebSocket connection before submitting batch
  - Subscribe to batch job updates by job ID
  - Update UI progressively as each image completes
  - Display: "Processing 3/10 images..."
  - Show partial results immediately when available

**Technology**: 
- Spring WebSocket with STOMP protocol
- Frontend: native WebSocket or SockJS for broader compatibility

---

## 8. Error Handling and User Feedback

**Question**: How should errors be categorized and presented to users?

**Decision**: Structured error response with user-friendly messages and developer details

**Error Categories**:
1. **Validation Errors** (400): Invalid file type, size exceeded, unsupported format
2. **Authentication Errors** (401): Session expired, not logged in
3. **Rate Limit Errors** (429): Daily quota exceeded, too many concurrent requests
4. **Processing Errors** (500): AI service timeout, AI service unavailable, storage failure
5. **Business Logic Errors** (422): Image too complex, content not recognizable as UI

**Implementation**:
- Backend: Centralized exception handler with custom exception types
- Response format:
  ```json
  {
    "success": false,
    "errorCode": "IMAGE_TOO_LARGE",
    "message": "Image size exceeds 10MB limit. Please compress or resize your image.",
    "details": "Uploaded: 15.2MB, Maximum: 10MB",
    "timestamp": "2025-11-01T12:34:56Z"
  }
  ```
- Frontend: Error message component with icon, title, description, suggested action
- Logging: All errors logged with request ID for debugging

---

## Summary of Decisions

| Question | Decision | Key Benefit |
|----------|----------|-------------|
| Database | MySQL 8.0+ | Spring ecosystem fit, team familiarity |
| File Storage | Aliyun OSS (local dev: filesystem) | Scalability, China region optimization |
| AI Provider | Qwen-VL (primary) + Baidu Wenxin (backup) | China compliance, performance, cost |
| Authentication | Spring Security + Redis session sharing | Leverages existing infrastructure |
| File Validation | Multi-layer (MIME + magic number + parsing) | Security through defense in depth |
| Syntax Highlighting | highlight.js | Already installed, feature-complete |
| Batch Processing | Async parallel + WebSocket progress | User experience, performance |
| Error Handling | Structured responses with categories | Clear user feedback, debuggability |

## Next Steps

Proceed to **Phase 1** to generate:
1. `data-model.md` - Database schema and entity definitions
2. `contracts/` - OpenAPI specification for REST endpoints
3. `quickstart.md` - Development setup guide
