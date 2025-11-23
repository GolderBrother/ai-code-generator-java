# Design: Fix Image Display and Code Generation Issues

## Architecture Overview

This change addresses two interconnected issues in the image-to-code pipeline:

```
┌─────────────────────────────────────────────────────────────────┐
│                         Frontend Flow                            │
├─────────────────────────────────────────────────────────────────┤
│                                                                   │
│  User Upload Image                                               │
│       │                                                           │
│       ├─► Create ImageItem (blob URL for preview)                │
│       │                                                           │
│       ├─► Upload to Server (FormData)                            │
│       │         │                                                 │
│       │         └─► Server Response: { id, url (COS), name }     │
│       │                                                           │
│       └─► UPDATE ImageItem.url = COS URL ◄── FIX #1             │
│                                                                   │
│  User Send Message                                               │
│       │                                                           │
│       ├─► Collect uploaded images (with COS URLs)                │
│       │                                                           │
│       └─► addUserMessage(text, images[]) ◄── Uses COS URLs      │
│                                                                   │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│                         Backend Flow                             │
├─────────────────────────────────────────────────────────────────┤
│                                                                   │
│  Receive Chat Request (imageIds)                                 │
│       │                                                           │
│       ├─► Validate image IDs exist                               │
│       │                                                           │
│       ├─► Fetch image URLs from database                         │
│       │                                                           │
│       ├─► Call Vision Model Analysis                             │
│       │         │                                                 │
│       │         ├─► Check quota/errors ◄── FIX #2                │
│       │         │                                                 │
│       │         ├─► Retry with exponential backoff               │
│       │         │                                                 │
│       │         └─► Return analysis OR graceful error            │
│       │                                                           │
│       └─► Continue code generation                               │
│                                                                   │
└─────────────────────────────────────────────────────────────────┘
```

## Component Design

### Frontend Changes

#### 1. Image Store Enhancement

**File**: `src/stores/imageStore.ts`

**Current State**:
```typescript
interface ImageItem {
  id: string
  file: File
  url: string        // blob URL
  previewUrl: string // blob URL
  name: string
  size: number
  type: string
  status: 'pending' | 'uploading' | 'success' | 'error'
  progress: number
}
```

**Proposed Enhancement**:
```typescript
interface ImageItem {
  id: string
  file: File
  url: string           // COS URL after upload, blob URL during preview
  previewUrl: string    // blob URL for immediate preview
  cosUrl?: string       // Permanent COS URL from server
  serverId?: number     // Database ID from server response
  name: string
  size: number
  type: string
  status: 'pending' | 'uploading' | 'success' | 'error'
  progress: number
}

// New method
updateImageUrl(imageId: string, cosUrl: string, serverId: number): void
```

**Reasoning**:
- Keep `previewUrl` for immediate local display
- Update `url` to COS URL after successful upload
- Store `serverId` for backend reference
- Maintain backward compatibility with blob preview

#### 2. Upload Handler Update

**File**: `src/pages/app/AppChatPage.vue`

**Current Flow**:
```typescript
const uploadImageToServer = async (image: ImageItem) => {
  const formData = new FormData()
  formData.append('file', image.file)
  formData.append('appId', String(appId.value))

  try {
    const res = await uploadImage(formData, {
      onUploadProgress: (progressEvent) => {
        const percentCompleted = Math.round((progressEvent.loaded * 100) / progressEvent.total!)
        imageStore.updateImageStatus(image.id, 'uploading', percentCompleted)
      },
    })

    if (res.data.code === 0) {
      imageStore.updateImageStatus(image.id, 'success', 100)
      // ❌ MISSING: Update image URL with COS URL
    }
  } catch (error) {
    imageStore.updateImageStatus(image.id, 'error')
  }
}
```

**Proposed Enhancement**:
```typescript
const uploadImageToServer = async (image: ImageItem) => {
  const formData = new FormData()
  formData.append('file', image.file)
  formData.append('appId', String(appId.value))

  try {
    const res = await uploadImage(formData, {
      onUploadProgress: (progressEvent) => {
        const percentCompleted = Math.round((progressEvent.loaded * 100) / progressEvent.total!)
        imageStore.updateImageStatus(image.id, 'uploading', percentCompleted)
      },
    })

    if (res.data.code === 0 && res.data.data) {
      const { id: serverId, url: cosUrl } = res.data.data
      
      // ✅ FIX: Update image with COS URL
      imageStore.updateImageUrl(image.id, cosUrl, serverId)
      imageStore.updateImageStatus(image.id, 'success', 100)
    } else {
      throw new Error(res.data.message || 'Upload failed')
    }
  } catch (error) {
    console.error('Image upload failed:', error)
    imageStore.updateImageStatus(image.id, 'error')
    throw error
  }
}
```

#### 3. Message Image References

**File**: `src/pages/app/AppChatPage.vue`

**Current**:
```typescript
const sendMessage = async () => {
  // ...
  const uploadedImages = imageStore.getUploadedImages()
  addUserMessage(displayMessage, uploadedImages) // ❌ Uses blob URLs
}
```

**Proposed**:
```typescript
const sendMessage = async () => {
  // ...
  const uploadedImages = imageStore.getUploadedImages()
  
  // ✅ Ensure all images have COS URLs
  const imagesWithCosUrls = uploadedImages.map(img => ({
    ...img,
    url: img.cosUrl || img.url, // Prefer COS URL
    id: img.serverId || img.id   // Use server ID for backend reference
  }))
  
  addUserMessage(displayMessage, imagesWithCosUrls)
}
```

#### 4. Chat History Image Restoration

**File**: `src/pages/app/composables/useChatMessages.ts`

**Current**:
```typescript
const loadChatHistory = async (appId, codeGenType, isLoadMore) => {
  // ...
  return {
    id: chat.id,
    type: (chat.messageType === 'user' ? 'user' : 'ai') as 'user' | 'ai',
    content: content,
    createTime: chat.createTime,
    timestamp: chat.createTime ? new Date(chat.createTime).getTime() : Date.now(),
    // ❌ MISSING: images field from chat.imageIds
  }
}
```

**Proposed**:
```typescript
const loadChatHistory = async (appId, codeGenType, isLoadMore) => {
  // ...
  
  // ✅ Parse imageIds and fetch URLs from database
  let images: ImageItem[] = []
  if (chat.imageIds && chat.imageIds.length > 0) {
    try {
      const imageRecords = await fetchImagesByIds(chat.imageIds)
      images = imageRecords.map(img => ({
        id: String(img.id),
        serverId: img.id,
        url: img.imageUrl,
        cosUrl: img.imageUrl,
        name: img.imageName || 'image.png',
        size: img.imageSize || 0,
        type: img.imageType || 'image/png',
        status: 'success' as const,
        progress: 100,
        file: null as any, // Not needed for display
        previewUrl: img.imageUrl
      }))
    } catch (error) {
      console.error('Failed to load images for chat history:', error)
    }
  }
  
  return {
    id: chat.id,
    type: (chat.messageType === 'user' ? 'user' : 'ai') as 'user' | 'ai',
    content: content,
    images: images.length > 0 ? images : undefined,
    createTime: chat.createTime,
    timestamp: chat.createTime ? new Date(chat.createTime).getTime() : Date.now(),
  }
}
```

### Backend Changes

#### 1. Vision Model Error Handling

**File**: `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`

**Current**:
```java
try {
    String analysisResult = visionAnalysisService.analyzeImage(userMessage);
    return analysisResult;
} catch (Exception e) {
    log.error("图片分析失败: imageIds={}, errorType={}, errorMessage={}", 
             imageIds, e.getClass().getSimpleName(), e.getMessage(), e);
    
    // Parse error messages
    String errorMsg = e.getMessage();
    if (errorMsg != null) {
        if (errorMsg.contains("Arrearage") || errorMsg.contains("Access denied")) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, 
                "AI 视觉服务账户欠费或权限不足，请联系管理员充值");
        }
        // ...
    }
    throw ImageProcessingException.analysisFailed(e.getMessage(), e);
}
```

**Proposed Enhancement**:
```java
private static final int MAX_RETRIES = 3;
private static final long RETRY_DELAY_MS = 1000;

@Override
public String analyzeImages(List<Long> imageIds) {
    // ... existing validation ...
    
    int retryCount = 0;
    Exception lastException = null;
    
    while (retryCount < MAX_RETRIES) {
        try {
            String analysisResult = visionAnalysisService.analyzeImage(userMessage);
            
            // ✅ Validate response is not an error message
            if (analysisResult.contains("无法直接查看或分析图片") || 
                analysisResult.contains("cannot view the image")) {
                throw new VisionModelException("Vision model cannot access image URL");
            }
            
            return analysisResult;
            
        } catch (Exception e) {
            lastException = e;
            retryCount++;
            
            String errorMsg = e.getMessage();
            
            // ✅ Handle specific error types
            if (errorMsg != null) {
                // Quota errors - don't retry
                if (errorMsg.contains("insufficient_quota") || 
                    errorMsg.contains("Arrearage")) {
                    log.error("Vision model quota exhausted: {}", errorMsg);
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, 
                        "AI 视觉服务配额已用尽，请联系管理员充值或稍后重试");
                }
                
                // Transient errors - retry
                if (errorMsg.contains("timeout") || 
                    errorMsg.contains("connection") ||
                    errorMsg.contains("temporary")) {
                    log.warn("Transient error, retrying ({}/{}): {}", 
                            retryCount, MAX_RETRIES, errorMsg);
                    
                    if (retryCount < MAX_RETRIES) {
                        Thread.sleep(RETRY_DELAY_MS * retryCount); // Exponential backoff
                        continue;
                    }
                }
                
                // Image access errors
                if (errorMsg.contains("cannot view") || 
                    errorMsg.contains("cannot access")) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR,
                        "AI 视觉服务无法访问图片，请检查图片格式和网络连接");
                }
            }
            
            // Generic retry
            if (retryCount < MAX_RETRIES) {
                log.warn("Vision analysis failed, retrying ({}/{}): {}", 
                        retryCount, MAX_RETRIES, e.getMessage());
                Thread.sleep(RETRY_DELAY_MS * retryCount);
            }
        }
    }
    
    // All retries exhausted
    log.error("Vision analysis failed after {} retries: {}", 
             MAX_RETRIES, lastException.getMessage());
    throw ImageProcessingException.analysisFailed(
        "图片分析失败，请检查图片格式或稍后重试", lastException);
}
```

#### 2. Image URL Validation

**File**: `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`

**Enhancement**:
```java
@Override
public String analyzeImages(List<Long> imageIds) {
    // ... existing code ...
    
    // 2.2 添加图片内容
    for (int i = 0; i < images.size(); i++) {
        AppImage image = images.get(i);
        String imageUrl = image.getImageUrl();
        
        // ✅ Enhanced URL validation
        if (StrUtil.isBlank(imageUrl)) {
            throw ImageProcessingException.invalidUrl("图片URL为空");
        }
        
        if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
            // Convert relative URL to absolute
            String relativePath = imageUrl.startsWith("/") ? imageUrl.substring(1) : imageUrl;
            imageUrl = baseUrl + "/" + relativePath;
            log.info("相对路径已转换为完整URL: {} -> {}", image.getImageUrl(), imageUrl);
        }
        
        // ✅ Test URL accessibility (optional, may add latency)
        if (enableUrlValidation) {
            try {
                HttpURLConnection connection = (HttpURLConnection) new URL(imageUrl).openConnection();
                connection.setRequestMethod("HEAD");
                connection.setConnectTimeout(5000);
                int responseCode = connection.getResponseCode();
                if (responseCode != 200) {
                    log.warn("Image URL not accessible (HTTP {}): {}", responseCode, imageUrl);
                    throw ImageProcessingException.invalidUrl(
                        "图片URL无法访问 (HTTP " + responseCode + "): " + imageUrl);
                }
            } catch (IOException e) {
                log.error("Failed to validate image URL: {}", imageUrl, e);
                throw ImageProcessingException.invalidUrl(
                    "无法连接到图片URL，请检查网络或COS配置: " + imageUrl);
            }
        }
        
        // Add image content
        ImageContent imageContent = ImageContent.from(imageUrl);
        contents.add(imageContent);
        
        log.info("添加图片 {} 到多模态消息: {}", i + 1, imageUrl);
    }
    
    // ... continue with vision model call ...
}
```

## Configuration Changes

### Application Properties

**File**: `src/main/resources/application.yml`

```yaml
# Vision model configuration
vision:
  model:
    # Enable URL accessibility check before sending to vision model
    url-validation-enabled: false
    # Max retries for transient failures
    max-retries: 3
    # Retry delay in milliseconds (with exponential backoff)
    retry-delay-ms: 1000
    # Timeout for vision model requests (ms)
    timeout: 90000
```

## Data Flow

### Image Upload to Display Flow

```
┌───────────────┐
│ User Uploads  │
│    Image      │
└───────┬───────┘
        │
        ▼
┌───────────────────────────┐
│ Frontend: Create          │
│ ImageItem (blob URL)      │
└───────────┬───────────────┘
            │
            ▼
┌───────────────────────────┐
│ Upload to Server          │
│ POST /api/app/upload/image│
└───────────┬───────────────┘
            │
            ▼
┌───────────────────────────┐
│ Backend: Upload to COS    │
│ Save to Database          │
└───────────┬───────────────┘
            │
            ▼
┌───────────────────────────┐
│ Response: { id, url, ... }│
└───────────┬───────────────┘
            │
            ▼
┌───────────────────────────┐
│ Frontend: Update          │
│ ImageItem.cosUrl = url    │
│ ImageItem.serverId = id   │
└───────────┬───────────────┘
            │
            ▼
┌───────────────────────────┐
│ User Sends Message        │
└───────────┬───────────────┘
            │
            ▼
┌───────────────────────────┐
│ addUserMessage(           │
│   text,                   │
│   images: [cosUrl]        │ ◄── COS URLs
│ )                         │
└───────────┬───────────────┘
            │
            ▼
┌───────────────────────────┐
│ Display in Chat           │
│ <img src="cosUrl" />      │
└───────────────────────────┘
```

### Vision Model Analysis Flow

```
┌─────────────────────┐
│ User sends message  │
│ with imageIds       │
└──────────┬──────────┘
           │
           ▼
┌─────────────────────────────┐
│ Backend: Fetch image        │
│ records from DB by IDs      │
└──────────┬──────────────────┘
            │
            ▼
┌─────────────────────────────┐
│ Extract COS URLs            │
└──────────┬──────────────────┘
            │
            ▼
┌─────────────────────────────┐
│ Validate URLs are           │
│ accessible (optional)       │
└──────────┬──────────────────┘
            │
            ▼
┌─────────────────────────────┐
│ Build UserMessage with      │
│ ImageContent (COS URLs)     │
└──────────┬──────────────────┘
            │
            ▼
┌─────────────────────────────┐
│ Call Vision Model           │
│ (with retry logic)          │
└──────────┬──────────────────┘
            │
            ├──► Success ──────────┐
            │                      │
            └──► Quota Error       │
                  (no retry)       │
                                   │
            ┌──► Transient Error   │
            │     (retry 3x)       │
            │                      │
            └─────────────────────►│
                                   │
                                   ▼
                        ┌──────────────────┐
                        │ Return analysis  │
                        │ OR error message │
                        └──────────────────┘
```

## Error Handling Strategy

### Frontend Errors

| Error Type | User Message | Recovery |
|------------|-------------|----------|
| Upload fails | "图片上传失败: {reason}" | Allow retry, remove failed image |
| No COS URL returned | "图片上传异常，请重新上传" | Mark image as error, allow reupload |
| All images fail | "所有图片上传失败，请检查网络" | Disable send button until images uploaded |

### Backend Errors

| Error Type | User Message | Action |
|------------|-------------|--------|
| Quota exhausted | "AI 视觉服务配额已用尽，请联系管理员" | Log for admin, allow fallback |
| Transient failure | "AI 服务暂时不可用，请稍后重试" | Retry 3 times, then fail gracefully |
| Image inaccessible | "无法访问图片，请检查图片格式" | Validate image format, check CORS |
| Invalid response | "图片分析结果异常，请重试" | Log error, return generic message |

## Testing Strategy

### Frontend Tests
1. **Image Upload Flow**
   - Upload image → verify blob URL preview
   - Server responds → verify COS URL update
   - Send message → verify COS URL in message

2. **Chat History**
   - Load history with images → verify COS URLs displayed
   - Refresh page → verify images persist

3. **Error Cases**
   - Upload fails → verify error state
   - No COS URL → verify fallback behavior

### Backend Tests
1. **Vision Model Integration**
   - Valid COS URL → successful analysis
   - Invalid URL → proper error message
   - Quota exceeded → graceful degradation

2. **Retry Logic**
   - Transient error → retries triggered
   - Max retries → final error thrown
   - Quota error → no retries

3. **URL Validation**
   - Relative URL → converted to absolute
   - Invalid format → rejected
   - Network unreachable → proper error

## Rollout Plan

### Phase 1: Frontend Fix (Low Risk)
1. Update `ImageStore` with `updateImageUrl()` method
2. Modify upload handler to update COS URLs
3. Update `sendMessage()` to use COS URLs
4. Test in development environment

### Phase 2: Backend Hardening (Medium Risk)
1. Add retry logic to vision model calls
2. Implement URL validation (optional, feature-flagged)
3. Add detailed error categorization
4. Deploy with monitoring

### Phase 3: Chat History Enhancement (Low Risk)
1. Add image loading from chat history
2. Implement API to fetch images by IDs
3. Update frontend to display historical images

## Monitoring & Metrics

### Key Metrics
- **Image Upload Success Rate**: Target >98%
- **COS URL Update Rate**: Target 100%
- **Vision Model Success Rate**: Target >90% (excluding quota errors)
- **Chat Message Image Display Rate**: Target 100%

### Alerts
- Vision model failure rate >10%
- Image upload failure rate >5%
- COS URL missing in >1% of messages

## Rollback Strategy

### Frontend Rollback
- Revert to using blob URLs (existing behavior)
- No data loss risk

### Backend Rollback
- Disable retry logic via feature flag
- Return to simple error handling
- Vision model failures will continue to surface to users

## Security Considerations

1. **COS URL Exposure**: COS URLs are public, ensure bucket permissions are correct
2. **Image Validation**: Validate file types before upload to prevent malicious files
3. **URL Validation**: Prevent SSRF attacks by validating COS domain
4. **Error Messages**: Don't expose internal implementation details in errors
