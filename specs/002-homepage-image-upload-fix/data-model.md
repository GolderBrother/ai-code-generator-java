# Data Model: Homepage Image Upload and File Size Fix

**Feature**: Homepage Image Upload and File Size Fix  
**Branch**: `002-homepage-image-upload-fix`  
**Date**: 2025-11-02

---

## Summary

**No new data entities required** for this feature. This is a configuration-only change that affects how existing file upload functionality handles file size limits.

---

## Existing Entities (No Changes)

### 1. MultipartFile (Spring Framework)

**Source**: `org.springframework.web.multipart.MultipartFile`  
**Usage**: Controller layer parameter binding for file uploads  
**Lifecycle**: Request-scoped, exists only during HTTP request processing

```java
// Usage in FileController.java
@PostMapping("/upload/image")
public BaseResponse<String> uploadImage(@RequestParam("file") MultipartFile file) {
    // Validation and processing
}
```

**Attributes** (read-only interface):
- `String getName()` - Form field name
- `String getOriginalFilename()` - Original filename from client
- `String getContentType()` - MIME type (e.g., "image/jpeg")
- `boolean isEmpty()` - Whether file is empty
- `long getSize()` - File size in bytes
- `byte[] getBytes()` - File content as byte array
- `InputStream getInputStream()` - Stream for reading file content
- `void transferTo(File dest)` - Write file to disk

**Validation Applied**:
1. Size check (before: 5MB limit, after: 10MB limit)
2. Type check (JPEG, PNG, GIF, WebP only)
3. Filename validation (not null, has extension)

---

### 2. COS File Metadata (Implicit)

**Source**: Tencent Cloud COS (Object Storage Service)  
**Storage**: External service, not in application database  
**Lifecycle**: Persistent until explicitly deleted

**Attributes** (managed by COS):
- Object Key: `images/{UUID}.{extension}`
- Content-Type: Copied from MultipartFile
- Content-Length: File size in bytes
- Last-Modified: Upload timestamp
- ETag: MD5 hash of file content
- ACL: Public-read (for serving images to users)

**Example COS Object**:
```
Key: images/550e8400-e29b-41d4-a716-446655440000.jpg
Size: 5242880 bytes (5MB)
Content-Type: image/jpeg
URL: https://ai-code-gen-java-1257320973.cos.ap-guangzhou.myqcloud.com/images/550e8400-e29b-41d4-a716-446655440000.jpg
```

**No Changes Required**: COS handles objects up to 5TB, so 10MB limit is well within capacity.

---

### 3. BaseResponse<T> (Application Standard)

**Source**: `com.yupi.yuaicodemother.common.BaseResponse`  
**Usage**: Standardized API response wrapper  
**Lifecycle**: Created per request, serialized to JSON

```java
// Success response
{
  "code": 0,
  "data": "https://...cos.../images/uuid.jpg",
  "message": "success"
}

// Error response (file too large)
{
  "code": "FILE_TOO_LARGE",
  "data": null,
  "message": "Image size exceeds 10MB limit. Please compress or resize your image."
}
```

**Attributes**:
- `code`: Integer (0 = success) or String (error code)
- `data`: Generic type T (file URL for uploads)
- `message`: User-facing message

**Change**: Error message updated to reference "10MB" instead of hardcoded values.

---

## Configuration Schema (New)

While not a traditional "entity," the Spring Boot configuration is a structured data format:

### MultipartConfigElement (Spring Auto-Configuration)

**Source**: `org.springframework.boot.web.servlet.MultipartConfigElement`  
**Lifecycle**: Loaded once at application startup, immutable at runtime

```yaml
# YAML representation (application.yml)
spring:
  servlet:
    multipart:
      enabled: true
      max-file-size: 10MB
      max-request-size: 50MB
      file-size-threshold: 0
```

**Internal Representation** (Java):
```java
// Auto-configured by Spring Boot
MultipartConfigElement multipartConfig = new MultipartConfigElement(
    location,           // Temp directory
    10485760L,          // maxFileSize (10MB in bytes)
    52428800L,          // maxRequestSize (50MB in bytes)
    0                   // fileSizeThreshold (0 = always disk)
);
```

**Conversion**:
- `10MB` (string) → `10485760L` (bytes)
- `50MB` (string) → `52428800L` (bytes)

---

## Data Flow Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│ Frontend (Vue 3)                                                │
│                                                                 │
│  ImageUploader.vue                                              │
│  ├─ User selects file                                           │
│  ├─ Client validation: size < 10MB, type in [jpg,png,gif,webp] │
│  └─ FormData created with file                                  │
└─────────────────────────────────────────────────────────────────┘
                         │ HTTP POST multipart/form-data
                         ↓
┌─────────────────────────────────────────────────────────────────┐
│ Spring Boot Application (Port 8123)                             │
│                                                                 │
│  1. Tomcat HTTP Connector                                       │
│     ├─ Receives multipart request                               │
│     └─ Checks content-length against maxRequestSize (50MB)      │
│                                                                 │
│  2. MultipartResolver (StandardServletMultipartResolver)        │
│     ├─ Parses multipart parts                                   │
│     ├─ Validates each part size < maxFileSize (10MB) ← CHANGE  │
│     ├─ Writes to temp file if > fileSizeThreshold (0)           │
│     └─ Creates MultipartFile objects                            │
│                                                                 │
│  3. DispatcherServlet                                            │
│     └─ Routes to FileController                                 │
│                                                                 │
│  4. FileController (@PostMapping)                               │
│     ├─ Receives MultipartFile parameter                         │
│     ├─ Validates: not null, not empty                           │
│     ├─ Validates: size < 10MB (redundant after fix) ← UPDATE   │
│     ├─ Validates: content type in allowed list                  │
│     ├─ Generates UUID filename                                  │
│     ├─ Writes to temp file                                      │
│     └─ Calls CosManager.uploadFile()                            │
│                                                                 │
│  5. CosManager                                                  │
│     ├─ Uploads file to Tencent COS                              │
│     ├─ Returns public URL                                       │
│     └─ Deletes temp file                                        │
│                                                                 │
│  6. Response                                                    │
│     └─ BaseResponse with file URL                              │
└─────────────────────────────────────────────────────────────────┘
                         │ JSON response
                         ↓
┌─────────────────────────────────────────────────────────────────┐
│ Frontend (Vue 3)                                                │
│                                                                 │
│  ImageUploader.vue                                              │
│  ├─ Receives file URL                                           │
│  ├─ Displays image preview                                      │
│  └─ Stores URL in Pinia store                                   │
└─────────────────────────────────────────────────────────────────┘
```

**Change Impact**:
- **Before**: Step 2 throws `MaxUploadSizeExceededException` for files > 1MB
- **After**: Step 2 accepts files up to 10MB, throws exception only for files > 10MB

---

## Validation Rules (Updated)

### Before Fix

| Layer | Validation | Limit | Result |
|-------|------------|-------|--------|
| Frontend | Client-side JS | 10MB | Warning message |
| Tomcat | Multipart parser | **1MB (default)** | ❌ Exception thrown |
| Controller | Java validation | 5MB | Never reached (blocked by Tomcat) |
| COS | Storage service | 5TB | Never reached |

**Issue**: Requests fail at Tomcat layer (1MB) before reaching Controller (5MB) or COS (5TB).

### After Fix

| Layer | Validation | Limit | Result |
|-------|------------|-------|--------|
| Frontend | Client-side JS | 10MB | Warning message |
| Tomcat | Multipart parser | **10MB (configured)** | ✅ Accepts up to 10MB |
| Controller | Java validation | **10MB (updated)** | Redundant but consistent |
| COS | Storage service | 5TB | Accepts all valid uploads |

**Result**: Consistent 10MB limit across all layers.

---

## State Transitions

### File Upload Lifecycle

```
┌──────────────┐
│  Not Uploaded │  Initial state
└──────────────┘
       │
       │ User selects file
       ↓
┌──────────────┐
│  Validating   │  Client-side checks (size, type)
└──────────────┘
       │
       ├─ Invalid → Error message displayed, return to Not Uploaded
       │
       ↓ Valid
┌──────────────┐
│  Uploading    │  HTTP POST in progress
└──────────────┘
       │
       ├─ Network error → Error message, return to Not Uploaded
       ├─ Server reject (413) → Error message, return to Not Uploaded
       │
       ↓ Success
┌──────────────┐
│  Uploaded     │  File stored in COS, URL received
└──────────────┘
       │
       ↓
┌──────────────┐
│  Previewing   │  Image displayed, URL in store
└──────────────┘
       │
       ├─ User removes → return to Not Uploaded
       │
       ↓ User submits form
┌──────────────┐
│  Submitted    │  URL sent to AI service for code generation
└──────────────┘
```

**No changes to state machine** - transitions remain the same, only the size validation threshold changes.

---

## Database Schema

**Not Applicable**: This feature does not involve database operations.

**Note**: While the application has a MySQL database (from `application.yml`), file metadata is not persisted in the database. Files are stored directly in COS, and URLs are ephemeral (used only within the current request/session context).

If future requirements include:
- Tracking upload history per user
- Generating analytics on upload sizes
- Implementing file quotas

Then a database table like this might be added:

```sql
-- FUTURE CONSIDERATION (not part of this feature)
CREATE TABLE file_uploads (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    file_url VARCHAR(512) NOT NULL,
    file_size BIGINT NOT NULL,
    file_type VARCHAR(50) NOT NULL,
    upload_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    source_page VARCHAR(50), -- 'homepage' or 'chat'
    INDEX idx_user_timestamp (user_id, upload_timestamp)
);
```

But this is **out of scope** for the current bug fix.

---

## API Contract (No Changes)

**Endpoint**: `POST /api/file/upload/image`

**Request**:
```http
POST /api/file/upload/image HTTP/1.1
Host: localhost:8123
Content-Type: multipart/form-data; boundary=----WebKitFormBoundary...

------WebKitFormBoundary...
Content-Disposition: form-data; name="file"; filename="screenshot.jpg"
Content-Type: image/jpeg

[binary data]
------WebKitFormBoundary...--
```

**Response (Success)**:
```json
{
  "code": 0,
  "data": "https://ai-code-gen-java-1257320973.cos.ap-guangzhou.myqcloud.com/images/uuid.jpg",
  "message": "success"
}
```

**Response (File Too Large - Before Fix)**:
```json
HTTP/1.1 413 Payload Too Large

{
  "code": "FILE_TOO_LARGE",
  "data": null,
  "message": "Image size exceeds 10MB limit. Please compress or resize your image."
}
```

**Note**: Error message already references "10MB" even though actual limit was 1MB - evidence that 10MB was the intended limit.

---

## Summary of Data Model Changes

| Entity/Component | Change Type | Description |
|------------------|-------------|-------------|
| MultipartFile | None | Spring interface, no changes |
| COS File Metadata | None | External service, no changes |
| BaseResponse | None | Response structure unchanged |
| MultipartConfigElement | Configuration | max-file-size: 1MB → 10MB |
| FileController.MAX_FILE_SIZE | Constant update | 5MB → 10MB (consistency) |
| GlobalExceptionHandler | None | Already handles exception correctly |

**Total Entity Changes**: 0  
**Total Configuration Changes**: 1 (multipart settings)  
**Total Constant Updates**: 1 (MAX_FILE_SIZE in controller)

---

**Conclusion**: This feature is a pure configuration and validation adjustment with no data model changes. All existing entities continue to function with their current structure; only the size limits enforced during file processing are updated.
