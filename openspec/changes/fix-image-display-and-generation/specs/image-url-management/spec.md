# Spec: Image URL Management

## MODIFIED Requirements

### Requirement: Image Store Tracks COS URLs
**ID**: IMG-URL-001  
**Priority**: P0  
**Component**: Frontend - ImageStore

**Description**:
The image store must track both temporary blob URLs (for immediate preview) and permanent COS URLs (for persistence and sharing).

#### Scenario: User Uploads Image Successfully
**Given**: User selects an image file to upload  
**When**: Upload completes and server returns COS URL  
**Then**: ImageStore updates the image record with:
- `cosUrl`: The permanent COS URL from server
- `serverId`: The database ID from server response
- `url`: Set to COS URL (replacing blob URL)
- `status`: Set to `'success'`

**Acceptance Criteria**:
- ImageItem interface includes `cosUrl?: string` and `serverId?: number` fields
- `updateImageUrl(imageId, cosUrl, serverId)` method exists and updates state
- Original blob URL preserved in `previewUrl` for backward compatibility
- State update is atomic (no partial updates on error)

---

### Requirement: Upload Handler Persists Server URLs
**ID**: IMG-URL-002  
**Priority**: P0  
**Component**: Frontend - AppChatPage

**Description**:
After successful image upload, the upload handler must extract and persist the COS URL returned from the server.

#### Scenario: Server Returns Upload Response
**Given**: Image upload POST request succeeds  
**When**: Response contains `{ code: 0, data: { id, url, name, size, type } }`  
**Then**: The upload handler:
- Extracts `id` and `url` from `res.data.data`
- Calls `imageStore.updateImageUrl(localImageId, url, id)`
- Updates image status to `'success'` with 100% progress
- Logs the COS URL for debugging

**Acceptance Criteria**:
- Upload response parsed correctly
- COS URL and server ID stored in ImageStore
- Error handling prevents state corruption on malformed responses
- User sees success indicator after COS URL update

#### Scenario: Server Returns Error Response
**Given**: Image upload POST request fails  
**When**: Response contains `{ code: 40000, message: "..." }`  
**Then**: The upload handler:
- Does NOT update image URL
- Sets image status to `'error'`
- Displays error message to user
- Allows user to retry upload

**Acceptance Criteria**:
- Image remains in `'error'` state
- Blob URL preserved for potential retry
- Clear error message shown to user

---

### Requirement: Chat Messages Use COS URLs
**ID**: IMG-URL-003  
**Priority**: P0  
**Component**: Frontend - AppChatPage

**Description**:
When sending chat messages with images, the system must use permanent COS URLs instead of temporary blob URLs.

#### Scenario: User Sends Message with Uploaded Images
**Given**: User has uploaded 2 images (both with COS URLs)  
**When**: User sends a chat message  
**Then**: The message payload:
- Contains image array with COS URLs in `url` field
- Contains server IDs in `id` or `serverId` field
- Does NOT contain any blob URLs
- Backend receives permanent, accessible image URLs

**Acceptance Criteria**:
- `uploadedImages` mapped to prefer `cosUrl` over blob `url`
- Server IDs used for backend image reference
- Message saves successfully with image references
- DOM displays `<img src="https://...cos.ap-guangzhou.myqcloud.com/...">` ✅

#### Scenario: User Sends Message Before Upload Completes
**Given**: User has uploading images (no COS URLs yet)  
**When**: User tries to send message  
**Then**: System:
- Displays warning: "请等待图片上传完成后再发送"
- Prevents message from being sent
- Keeps send button disabled

**Acceptance Criteria**:
- `imageStore.hasUploadingImages()` check prevents premature send
- Clear feedback to user about upload status
- Send button enabled only when all images uploaded

---

### Requirement: Chat History Displays Persistent Images
**ID**: IMG-URL-004  
**Priority**: P1  
**Component**: Frontend - useChatMessages

**Description**:
When loading chat history, the system must fetch and display images using their COS URLs stored in the database.

#### Scenario: Loading Chat History with Images
**Given**: Chat history contains message with `imageIds: [45, 46]`  
**When**: User loads chat history  
**Then**: The system:
- Fetches image records from backend via `GET /api/app/images/batch?ids=45,46`
- Maps image records to `ImageItem` format with COS URLs
- Adds `images` array to message object
- Displays images in chat UI using COS URLs

**Acceptance Criteria**:
- API call made to fetch images by IDs
- Image URLs from database used (not regenerated)
- Missing/deleted images handled gracefully (show placeholder or skip)
- No blob URLs in loaded history

#### Scenario: Images Deleted from Storage
**Given**: Chat history references image ID 47, but image deleted from DB  
**When**: User loads chat history  
**Then**: The system:
- Skips missing image in results
- Displays message without image (or with placeholder)
- Logs warning about missing image
- Does NOT crash or show error

**Acceptance Criteria**:
- Graceful handling of missing images
- Chat message still displays (without image)
- User sees indication that image unavailable (optional)

---

## ADDED Requirements

### Requirement: Batch Image Fetch API
**ID**: IMG-URL-005  
**Priority**: P1  
**Component**: Backend - AppController

**Description**:
Backend must provide API endpoint to fetch multiple images by their database IDs for chat history display.

#### Scenario: Frontend Requests Multiple Images
**Given**: Frontend needs images for IDs [45, 46, 47]  
**When**: GET `/api/app/images/batch?ids=45,46,47` called  
**Then**: Backend:
- Parses comma-separated IDs from query parameter
- Validates all IDs are numeric
- Queries `app_image` table for matching records
- Returns array of `ImageVO` objects with `id`, `url`, `name`, `size`, `type`
- Returns 200 OK with matching images

**Acceptance Criteria**:
- Endpoint accepts comma-separated image IDs
- Returns only images that exist in database
- Missing IDs silently skipped (no error)
- Response format matches `ImageVO` schema
- Permissions check: only images belonging to accessible apps returned

**API Contract**:
```json
// Request: GET /api/app/images/batch?ids=45,46,47

// Response:
{
  "code": 0,
  "data": [
    {
      "id": 45,
      "url": "https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/350013976714928128/image1.png",
      "name": "blog.png",
      "size": 23500,
      "type": "image/png"
    },
    {
      "id": 46,
      "url": "https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/350013976714928128/image2.png",
      "name": "screenshot.jpg",
      "size": 45200,
      "type": "image/jpeg"
    }
  ],
  "message": "ok"
}
```

#### Scenario: Invalid Image IDs Provided
**Given**: Request contains non-numeric IDs: `ids=45,abc,47`  
**When**: Backend parses request  
**Then**: Backend:
- Returns 400 Bad Request
- Error message: "Invalid image IDs format"
- Does NOT attempt database query

**Acceptance Criteria**:
- Input validation before database query
- Clear error message for malformed input
- No SQL injection risk

---

### Requirement: Chat History Stores Image References
**ID**: IMG-URL-006  
**Priority**: P1  
**Component**: Backend - ChatHistory

**Description**:
Chat history records must store references to uploaded images for persistence across sessions.

#### Scenario: Saving User Message with Images
**Given**: User sends message with `imageIds: [45, 46]`  
**When**: Backend saves chat history  
**Then**: Chat history record:
- Stores `imageIds` as JSON array or comma-separated string
- Column `image_ids` populated with `"[45,46]"` or `"45,46"`
- User message text stored separately in `message` column
- Both accessible when loading history

**Acceptance Criteria**:
- `chat_history` table has `image_ids` TEXT column
- Image IDs persisted in consistent format
- Query can retrieve image IDs for history loading
- Migration applied if column missing

**Database Schema**:
```sql
ALTER TABLE chat_history 
ADD COLUMN image_ids TEXT COMMENT '关联的图片ID列表（JSON数组或逗号分隔）';
```

---

## Related Requirements

**Cross-references**:
- `vision-model-reliability/spec.md`: Vision model must receive valid COS URLs (depends on IMG-URL-003)
- Existing requirement (if any): Image upload functionality (prerequisite for IMG-URL-001)

## Testing Criteria

### Integration Tests
1. **Frontend Image Upload Flow**:
   - Upload image → verify blob preview → verify COS URL update → send message → verify COS URL in DOM

2. **Chat History Persistence**:
   - Send message with images → refresh page → verify images display from COS URLs

3. **Backend API**:
   - Call batch fetch API → verify correct images returned → verify missing IDs handled

### Performance Criteria
- Image URL update completes within 100ms of upload response
- Batch image fetch API responds within 500ms for 10 images
- Chat history loads with images within 2 seconds

### Security Criteria
- COS URLs only accessible for valid app IDs
- Image IDs validated to prevent SQL injection
- Batch API enforces permissions (users can only fetch images from their apps)
