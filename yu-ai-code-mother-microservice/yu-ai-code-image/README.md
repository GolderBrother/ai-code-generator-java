# Image to Code Generation Module

AI-powered service for converting UI screenshots to frontend code (HTML/CSS/JavaScript).

## Features

- ✅ Single image upload (PNG, JPG, JPEG, WebP up to 10MB)
- ✅ AI-powered code generation
- ✅ Quota management (100 generations/day)
- ✅ File validation (MIME type + magic number + image parsing)
- ✅ Local file storage (development)
- ⏳ Batch upload (planned)
- ⏳ Generation history (planned)
- ⏳ Aliyun OSS integration (planned)

## API Endpoints

### 1. Upload Image
```http
POST /api/v1/image-to-code/upload
Content-Type: multipart/form-data

file: <image file>
```

### 2. Generate Code
```http
POST /api/v1/image-to-code/generate/{imageId}
Content-Type: application/json

{
  "codeLanguage": "html",
  "includeComments": true,
  "responsiveDesign": true,
  "accessibility": true
}
```

### 3. Get Generation Result
```http
GET /api/v1/image-to-code/generation/{generationId}
```

### 4. Check Quota
```http
GET /api/v1/image-to-code/quota
```

### 5. Delete Generation
```http
DELETE /api/v1/image-to-code/generation/{generationId}
```

## Quick Start

### Prerequisites
- JDK 21+
- MySQL 8.0+
- Redis 6.0+
- Maven 3.8+

### 1. Setup Database
```bash
# Create database
mysql -u root -p
CREATE DATABASE yuai_code;

# Run schema
mysql -u root -p yuai_code < ../../../specs/001-image-to-code/schema.sql
```

### 2. Configure Application
Edit `src/main/resources/application.yml`:
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/yuai_code
    username: your_username
    password: your_password
  data:
    redis:
      host: localhost
      port: 6379
```

### 3. Build and Run
```bash
# Build
mvn clean install

# Run
mvn spring-boot:run
```

Server will start on http://localhost:8083

### 4. Test API
```bash
# Check health
curl http://localhost:8083/actuator/health

# Upload image (requires authentication)
curl -X POST http://localhost:8083/api/v1/image-to-code/upload \
  -F "file=@/path/to/screenshot.png" \
  -H "Cookie: SESSION=your-session-cookie"

# Generate code
curl -X POST http://localhost:8083/api/v1/image-to-code/generate/1 \
  -H "Content-Type: application/json" \
  -H "Cookie: SESSION=your-session-cookie" \
  -d '{"codeLanguage":"html"}'

# Get result
curl http://localhost:8083/api/v1/image-to-code/generation/1 \
  -H "Cookie: SESSION=your-session-cookie"
```

## Development Notes

### Current Implementation Status

**✅ Completed:**
- Database schema (5 tables)
- JPA entities and repositories
- Security configuration (Redis session)
- File validation (multi-layer)
- Local file storage
- Mock AI provider (for testing)
- Quota service (Redis-based rate limiting)
- Core business services
- REST API controllers
- Exception handling
- CORS configuration

**⏳ In Progress:**
- Aliyun OSS integration
- Real AI provider integration (Qwen-VL/Wenxin)
- Batch upload processing
- WebSocket for progress tracking
- Generation history endpoints

**📝 Planned:**
- Frontend Vue 3 components
- Download as file feature
- Scheduled cleanup jobs
- Performance optimization
- Integration tests

### Mock AI Provider

Currently using `MockAIProvider` for development/testing. Returns sample HTML code without calling real AI service.

To integrate real AI provider:
1. Implement `CodeGenerationProvider` interface
2. Add provider configuration in `application.yml`
3. Update `@Primary` bean in configuration

### File Storage

Development uses local filesystem storage at `./upload/images/`.

For production:
1. Enable Aliyun OSS in `application.yml`
2. Configure OSS credentials
3. `AliyunOSSStorageService` will be auto-selected

## Project Structure

```
yu-ai-code-image/
├── src/main/java/com/yupi/yuaicodemother/
│   ├── YuAiCodeImageApplication.java
│   ├── client/
│   │   ├── CodeGenerationProvider.java
│   │   └── impl/
│   │       └── MockAIProvider.java
│   ├── config/
│   │   ├── CorsConfig.java
│   │   ├── RedisConfig.java
│   │   └── SecurityConfig.java
│   ├── controller/
│   │   └── ImageToCodeController.java
│   ├── exception/
│   │   ├── AIServiceException.java
│   │   ├── GlobalExceptionHandler.java
│   │   ├── ImageValidationException.java
│   │   ├── QuotaExceededException.java
│   │   └── StorageException.java
│   ├── model/
│   │   ├── dto/
│   │   │   ├── common/BaseResponse.java
│   │   │   ├── request/GenerateCodeRequest.java
│   │   │   └── response/
│   │   │       ├── CodeGenerationResponse.java
│   │   │       ├── GenerationDetailResponse.java
│   │   │       ├── ImageUploadResponse.java
│   │   │       └── QuotaResponse.java
│   │   ├── entity/
│   │   │   ├── BatchGeneration.java
│   │   │   ├── BatchGenerationItem.java
│   │   │   ├── CodeGeneration.java
│   │   │   ├── GenerationHistory.java
│   │   │   └── ImageUpload.java
│   │   └── enums/
│   │       ├── ActionType.java
│   │       ├── BatchStatus.java
│   │       ├── GenerationStatus.java
│   │       └── UploadStatus.java
│   ├── repository/
│   │   ├── BatchGenerationRepository.java
│   │   ├── CodeGenerationRepository.java
│   │   ├── GenerationHistoryRepository.java
│   │   └── ImageUploadRepository.java
│   ├── service/
│   │   ├── CodeGenerationService.java
│   │   ├── FileStorageService.java
│   │   ├── ImageUploadService.java
│   │   ├── QuotaService.java
│   │   └── impl/
│   │       ├── CodeGenerationServiceImpl.java
│   │       ├── ImageUploadServiceImpl.java
│   │       └── LocalFileStorageService.java
│   └── util/
│       └── FileValidationUtil.java
└── src/main/resources/
    └── application.yml
```

## Contributing

See main project README for contribution guidelines.

## License

See main project LICENSE file.
