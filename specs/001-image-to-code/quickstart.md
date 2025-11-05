# Quickstart Guide: Image to Code Generation

**Feature**: 001-image-to-code  
**Last Updated**: 2025-11-01

## Overview

This guide helps developers set up and run the image-to-code generation feature locally for development and testing.

## Prerequisites

### Required Software

- **Java**: JDK 21+ (verify: `java -version`)
- **Node.js**: v18+ (verify: `node -v`)
- **Maven**: 3.8+ (verify: `mvn -v`)
- **Redis**: 6.0+ (for session storage and caching)
- **MySQL**: 8.0+ (for persistent data storage)
- **Git**: For version control

### Optional but Recommended

- **Docker**: For running Redis and MySQL in containers
- **Postman** or **Insomnia**: For API testing
- **VS Code** or **IntelliJ IDEA**: For development

---

## Quick Start (Docker Compose)

### 1. Clone and Navigate

```bash
cd /Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java
git checkout 001-image-to-code
```

### 2. Start Infrastructure Services

Create `docker-compose.yml` in project root:

```yaml
version: '3.8'

services:
  mysql:
    image: mysql:8.0
    container_name: yuai-mysql
    environment:
      MYSQL_ROOT_PASSWORD: root123
      MYSQL_DATABASE: yuai_code
      MYSQL_USER: yuai
      MYSQL_PASSWORD: yuai123
    ports:
      - "3306:3306"
    volumes:
      - mysql_data:/var/lib/mysql
      - ./specs/001-image-to-code/init.sql:/docker-entrypoint-initdb.d/init.sql
    command: --default-authentication-plugin=mysql_native_password

  redis:
    image: redis:7-alpine
    container_name: yuai-redis
    ports:
      - "6379:6379"
    volumes:
      - redis_data:/data
    command: redis-server --appendonly yes

volumes:
  mysql_data:
  redis_data:
```

Start services:

```bash
docker-compose up -d
```

Verify:

```bash
docker-compose ps
# Both services should be "Up"
```

### 3. Initialize Database Schema

Create schema file `specs/001-image-to-code/init.sql`:

```sql
USE yuai_code;

-- Create tables (from data-model.md)
SOURCE /path/to/data-model-schema.sql;

-- Insert test user (if not exists)
INSERT IGNORE INTO user (id, username, email) 
VALUES (1, 'testuser', 'test@example.com');
```

Or manually execute:

```bash
mysql -h localhost -u yuai -pyuai123 yuai_code < specs/001-image-to-code/init.sql
```

---

## Backend Setup

### 1. Build New Module

```bash
cd yu-ai-code-mother-microservice
```

Create new module directory:

```bash
mkdir -p yu-ai-code-image/src/main/java/com/yupi/yuaicodemother
mkdir -p yu-ai-code-image/src/main/resources
mkdir -p yu-ai-code-image/src/test/java
```

### 2. Configure Module POM

Create `yu-ai-code-image/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    
    <parent>
        <groupId>com.yupi</groupId>
        <artifactId>yu-ai-code-mother-microservice</artifactId>
        <version>0.0.1-SNAPSHOT</version>
    </parent>
    
    <artifactId>yu-ai-code-image</artifactId>
    <name>yu-ai-code-image</name>
    <description>Image to Code Generation Module</description>
    
    <dependencies>
        <!-- Spring Boot Starters -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-websocket</artifactId>
        </dependency>
        
        <!-- Internal Dependencies -->
        <dependency>
            <groupId>com.yupi</groupId>
            <artifactId>yu-ai-code-common</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.yupi</groupId>
            <artifactId>yu-ai-code-user</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.yupi</groupId>
            <artifactId>yu-ai-code-ai</artifactId>
            <version>${project.version}</version>
        </dependency>
        
        <!-- Database -->
        <dependency>
            <groupId>mysql</groupId>
            <artifactId>mysql-connector-java</artifactId>
            <version>8.0.33</version>
        </dependency>
        
        <!-- Aliyun OSS SDK -->
        <dependency>
            <groupId>com.aliyun.oss</groupId>
            <artifactId>aliyun-sdk-oss</artifactId>
            <version>3.17.4</version>
        </dependency>
        
        <!-- Alibaba Cloud AI -->
        <dependency>
            <groupId>com.alibaba.cloud</groupId>
            <artifactId>spring-cloud-starter-alibaba-ai</artifactId>
            <version>2023.0.1.0</version>
        </dependency>
        
        <!-- Apache Tika for file validation -->
        <dependency>
            <groupId>org.apache.tika</groupId>
            <artifactId>tika-core</artifactId>
            <version>2.9.1</version>
        </dependency>
        
        <!-- Testing -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

### 3. Application Configuration

Create `yu-ai-code-image/src/main/resources/application.yml`:

```yaml
spring:
  application:
    name: yu-ai-code-image
  
  datasource:
    url: jdbc:mysql://localhost:3306/yuai_code?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: yuai
    password: yuai123
    driver-class-name: com.mysql.cj.jdbc.Driver
  
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: true
    properties:
      hibernate:
        format_sql: true
  
  data:
    redis:
      host: localhost
      port: 6379
      database: 0
  
  session:
    store-type: redis
    timeout: 3600
  
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 50MB

server:
  port: 8083

# Aliyun OSS Configuration (Local dev uses filesystem)
aliyun:
  oss:
    enabled: false  # Set to true in production
    endpoint: https://oss-cn-hangzhou.aliyuncs.com
    accessKeyId: ${ALIYUN_ACCESS_KEY_ID:}
    accessKeySecret: ${ALIYUN_ACCESS_KEY_SECRET:}
    bucketName: yuai-code-images

# Local file storage (dev only)
file:
  storage:
    local:
      basePath: ./upload/images
      enabled: true

# AI Service Configuration
ai:
  provider:
    primary: qwen-vl
    fallback: wenxin
  qwen:
    apiKey: ${QWEN_API_KEY:your-api-key-here}
    endpoint: https://dashscope.aliyuncs.com/api/v1/services/aigc/multimodal-generation/generation
  processing:
    timeoutMs: 180000  # 3 minutes
    maxRetries: 2

# Rate Limiting
rate:
  limit:
    daily:
      generations: 100
    concurrent:
      perUser: 3

logging:
  level:
    com.yupi.yuaicodemother: DEBUG
    org.springframework.web: INFO
```

### 4. Build and Run

```bash
# From microservice root
cd yu-ai-code-mother-microservice

# Add module to parent pom.xml
# Edit pom.xml and add: <module>yu-ai-code-image</module>

# Build all modules
mvn clean install -DskipTests

# Run the new service
cd yu-ai-code-image
mvn spring-boot:run
```

Verify backend is running:

```bash
curl http://localhost:8083/actuator/health
# Expected: {"status":"UP"}
```

---

## Frontend Setup

### 1. Install Dependencies

```bash
cd yu-ai-code-mother-frontend
npm install
```

### 2. Configure API Endpoint

Edit `.env.development`:

```env
VITE_API_BASE_URL=http://localhost:8083/api/v1
VITE_WS_BASE_URL=ws://localhost:8083/ws
```

### 3. Generate TypeScript API Client

```bash
# Generate from OpenAPI spec
npm run openapi2ts -- \
  --input ../specs/001-image-to-code/contracts/image-to-code-api.yaml \
  --output src/api/imageToCode.ts
```

### 4. Run Development Server

```bash
npm run dev
```

Frontend will be available at: http://localhost:8000

---

## Testing the Feature

### 1. Create Test User Session

```bash
# Using curl to create session (adjust based on existing auth)
curl -X POST http://localhost:8083/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"test123"}' \
  -c cookies.txt
```

### 2. Upload Test Image

```bash
curl -X POST http://localhost:8083/api/v1/image-to-code/upload \
  -b cookies.txt \
  -F "file=@/path/to/screenshot.png"
```

Expected response:

```json
{
  "success": true,
  "data": {
    "imageId": 1,
    "filename": "screenshot.png",
    "fileSize": 2048576,
    "fileType": "image/png",
    "uploadStatus": "COMPLETED",
    "previewUrl": "file:///upload/images/user1/1730476800-uuid.png"
  }
}
```

### 3. Generate Code

```bash
curl -X POST http://localhost:8083/api/v1/image-to-code/generate/1 \
  -b cookies.txt \
  -H "Content-Type: application/json" \
  -d '{"codeLanguage":"html","options":{"includeComments":true}}'
```

### 4. Check Generation Status

```bash
curl http://localhost:8083/api/v1/image-to-code/generation/1 \
  -b cookies.txt
```

### 5. View History

```bash
curl http://localhost:8083/api/v1/image-to-code/history?page=1&pageSize=10 \
  -b cookies.txt
```

---

## Frontend Manual Testing

1. **Navigate to Feature Page**:
   - Open browser: http://localhost:8000
   - Login as test user
   - Navigate to "Image to Code" section

2. **Upload Single Image**:
   - Click "Upload Image" button
   - Select a PNG/JPG screenshot
   - Verify preview appears
   - Click "Generate Code"
   - Wait for processing (should show progress indicator)
   - Verify code appears with syntax highlighting
   - Test "Copy Code" button
   - Test "Download" button

3. **Batch Upload**:
   - Select multiple images (2-5)
   - Verify all thumbnails appear
   - Click "Generate All"
   - Watch progress updates
   - Verify each result can be viewed individually

4. **History**:
   - Navigate to History tab
   - Verify recent generations appear
   - Click on a past generation
   - Verify image and code load correctly
   - Test delete functionality

---

## Common Development Tasks

### Add New Endpoint

1. Define in OpenAPI spec: `contracts/image-to-code-api.yaml`
2. Implement controller method with `@RestController`
3. Add service layer logic
4. Write unit tests
5. Regenerate TypeScript client: `npm run openapi2ts`

### Update Database Schema

1. Modify entity classes
2. Create migration SQL file
3. Update `data-model.md` documentation
4. Run migration: `mysql ... < migration.sql`
5. Restart backend

### Switch AI Provider

Edit `application.yml`:

```yaml
ai:
  provider:
    primary: wenxin  # Changed from qwen-vl
```

Restart service.

---

## Troubleshooting

### Issue: "File too large" error

**Cause**: Default Spring Boot multipart size limit

**Solution**: Already configured in `application.yml`:
```yaml
spring.servlet.multipart.max-file-size: 10MB
```

### Issue: Redis connection failed

**Check**:
```bash
docker-compose ps redis
redis-cli ping  # Should return "PONG"
```

### Issue: MySQL connection refused

**Check**:
```bash
docker-compose ps mysql
mysql -h localhost -u yuai -pyuai123 -e "SELECT 1"
```

### Issue: AI service timeout

**Adjust timeout**:
```yaml
ai:
  processing:
    timeoutMs: 300000  # Increase to 5 minutes
```

### Issue: Frontend API calls fail (CORS)

**Add CORS configuration** in backend:
```java
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:8000")
                .allowedMethods("*")
                .allowCredentials(true);
    }
}
```

---

## Next Steps

1. **Implement Core Features**: See `tasks.md` (generated via `/speckit.tasks`)
2. **Write Tests**: Follow TDD approach with contract → integration → unit tests
3. **Deploy to Staging**: Set up Aliyun OSS credentials and production database
4. **Performance Testing**: Load test with 100 concurrent users

---

## Useful Commands Reference

```bash
# Backend
mvn clean install              # Build all modules
mvn spring-boot:run            # Run service
mvn test                       # Run tests
mvn spring-boot:run -Dspring-boot.run.profiles=prod  # Production profile

# Frontend
npm run dev                    # Dev server
npm run build                  # Production build
npm run preview                # Preview prod build
npm run type-check             # TypeScript validation

# Database
mysql -u yuai -pyuai123 yuai_code          # Connect to DB
docker-compose logs -f mysql                # View logs
docker-compose exec mysql mysql -uroot -proot123  # Root access

# Redis
redis-cli                       # Connect to Redis
redis-cli FLUSHALL             # Clear all data (dev only!)
docker-compose logs -f redis   # View logs
```

---

## Environment Variables (Production)

Create `.env` file (not committed to git):

```env
# Database
DB_HOST=your-mysql-host.mysql.rds.aliyuncs.com
DB_PORT=3306
DB_NAME=yuai_code_prod
DB_USER=yuai_prod
DB_PASSWORD=strong-password-here

# Redis
REDIS_HOST=your-redis-host.redis.rds.aliyuncs.com
REDIS_PORT=6379
REDIS_PASSWORD=redis-password-here

# Aliyun OSS
ALIYUN_ACCESS_KEY_ID=your-access-key-id
ALIYUN_ACCESS_KEY_SECRET=your-access-key-secret
ALIYUN_OSS_BUCKET=yuai-code-images-prod

# AI Service
QWEN_API_KEY=your-qwen-api-key
WENXIN_API_KEY=your-wenxin-api-key
```

Load in application:

```yaml
spring:
  datasource:
    url: jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME:yuai_code}
    username: ${DB_USER:yuai}
    password: ${DB_PASSWORD:yuai123}
```

---

**Ready to Start Development?**

Run `/speckit.tasks` to generate the detailed implementation task breakdown and begin coding!
