# Spec: Homepage Image Upload Flow

## MODIFIED Requirements

### Requirement: Images must upload immediately upon selection

**Priority**: HIGH  
**Status**: Modified from deferred upload to immediate upload

The system MUST upload images to the server immediately when a user selects or pastes them on the homepage, matching the behavior of the chat page.

#### Scenario: User selects single image on homepage

**Given** the user is on the homepage  
**When** the user selects an image file via the file picker  
**Then** the image should be uploaded to the server immediately  
**And** the upload progress should be visible to the user  
**And** the image should be stored in imageStore with 'uploading' status  
**And** upon successful upload, the server should return an image ID  
**And** imageStore should update with server ID and URL  
**And** the image status should change to 'success'

**Acceptance Criteria**:
- Upload begins within 100ms of image selection
- Progress indicator visible during upload
- Server ID available before app creation
- No re-upload during app creation

#### Scenario: User selects multiple images simultaneously

**Given** the user is on the homepage  
**When** the user selects 3 images at once  
**Then** all 3 images should begin uploading in parallel  
**And** each image should have independent upload status  
**And** each image should show its own progress indicator  
**And** failed uploads should not block successful uploads  
**And** the user should see overall status: "Uploading 2/3 images..."

**Acceptance Criteria**:
- Maximum 5 images can be uploaded (enforced by ImageUploader)
- Parallel uploads (not sequential)
- Independent error handling per image
- Overall progress summary visible

#### Scenario: Upload fails due to network error

**Given** the user has selected an image  
**And** the upload is in progress  
**When** the network connection is lost  
**Then** the image status should change to 'error'  
**And** an error message should be displayed to the user  
**And** a retry button should be available for that image  
**And** other successfully uploaded images should remain in 'success' status

**Acceptance Criteria**:
- Error message is specific and actionable
- Retry button only appears on failed images
- Successful uploads are not affected
- User can proceed with partial images

---

### Requirement: App creation must use pre-uploaded images

**Priority**: HIGH  
**Status**: Modified from upload-during-creation to use-existing-uploads

The system MUST use images that have already been uploaded when creating an app, rather than uploading them during the app creation process.

#### Scenario: User creates app with pre-uploaded images

**Given** the user has uploaded 2 images successfully  
**And** both images have server IDs: [101, 102]  
**When** the user clicks "Create App"  
**Then** the system should retrieve imageIds from imageStore  
**And** the app creation request should include imageIds: [101, 102]  
**And** NO upload requests should be made during app creation  
**And** the app should be created with imageIds associated

**Acceptance Criteria**:
- No `/app/upload/image` requests during app creation
- imageIds correctly extracted from imageStore
- App creation request includes imageIds parameter
- App created with images already associated

#### Scenario: User creates app with partially failed uploads

**Given** the user uploaded 3 images  
**And** 2 images succeeded with IDs [101, 102]  
**And** 1 image failed with error status  
**When** the user clicks "Create App"  
**Then** the system should warn: "1 image failed to upload. Continue with 2 images?"  
**And** if user confirms, app should be created with imageIds: [101, 102]  
**And** if user cancels, they can retry failed uploads

**Acceptance Criteria**:
- Warning shown for partial failures
- User has choice to proceed or retry
- Only successful imageIds included in request
- Failed images do not block app creation

---

### Requirement: Image state must persist across page navigation

**Priority**: MEDIUM  
**Status**: New requirement to support imageStore-based navigation

The system MUST maintain uploaded images and their metadata in imageStore when navigating from homepage to chat page, without requiring URL parameters.

#### Scenario: User navigates to chat page after uploading images

**Given** the user has uploaded 2 images on homepage  
**And** images are stored in imageStore with full metadata  
**When** the user creates an app and is redirected to chat page  
**Then** the imageStore should still contain both images  
**And** the images should have server IDs and URLs  
**And** the chat page should access images from imageStore  
**And** NO additional API calls should be needed to fetch image metadata

**Acceptance Criteria**:
- Pinia store (imageStore) persists during SPA navigation
- Full image metadata available (ID, URL, name, size)
- No URL query parameters needed for imageIds
- Chat page can immediately access uploaded images

#### Scenario: User refreshes page after uploading images

**Given** the user has uploaded images on homepage  
**When** the user refreshes the browser page  
**Then** the imageStore should be cleared (expected behavior)  
**And** uploaded images should be lost from UI  
**And** the user must re-upload images if needed  
**And** orphaned images on server will be cleaned by backend job

**Acceptance Criteria**:
- Page refresh clears imageStore (known limitation)
- User informed that refresh loses images
- No persistent storage in localStorage (future enhancement)
- Backend handles orphaned image cleanup

---

## ADDED Requirements

### Requirement: Upload progress must be visible to user

**Priority**: MEDIUM  
**Status**: New requirement for UX improvement

The system MUST display real-time feedback about upload progress to users so they understand the current system state.

#### Scenario: User sees upload progress indicators

**Given** the user has selected 3 images  
**When** uploads are in progress  
**Then** each image should display a progress indicator  
**And** the progress should update in real-time (0-100%)  
**And** an overall status should show: "Uploading 2/3 images..."  
**And** completed uploads should show checkmark icon  
**And** failed uploads should show error icon with retry option

**Acceptance Criteria**:
- Progress visible per image
- Overall count visible (X/Y uploaded)
- Icons differentiate success/error/uploading states
- Retry available for failed uploads only

---

### Requirement: Temporary app ID must be used for homepage uploads

**Priority**: HIGH  
**Status**: New requirement to support upload-before-app-creation

The system MUST use a temporary app ID strategy (appId=0) for homepage uploads since no app exists yet at upload time.

#### Scenario: Homepage uploads image with temporary app ID

**Given** the user is on homepage (no app exists yet)  
**When** the user selects an image  
**Then** the upload request should use `appId=0` as temporary identifier  
**And** the backend should accept appId=0 as valid  
**And** the uploaded image should be stored with appId=0  
**And** when app is created, backend should reassociate image from appId=0 to real appId

**Acceptance Criteria**:
- Upload succeeds with appId=0
- Backend handles appId=0 correctly
- Image reassociation happens on app creation
- No errors for temporary appId usage

---

### Requirement: Code must be consistent with chat page pattern

**Priority**: MEDIUM  
**Status**: New requirement for maintainability

The homepage upload implementation MUST follow the same code patterns as the chat page to ensure consistency and maintainability.

#### Scenario: Homepage uses same upload functions as chat page

**Given** the chat page has `handleImagesUpload()` and `uploadImageToServer()`  
**When** homepage is implemented  
**Then** homepage should have identical `handleImagesUpload()` logic  
**And** homepage should have identical `uploadImageToServer()` logic (with appId=0)  
**And** both pages should use the same imageStore methods  
**And** error handling should match between pages

**Acceptance Criteria**:
- Function signatures match (except appId parameter)
- Error handling logic is identical
- imageStore usage is consistent
- Code duplication is intentional and documented

---

## REMOVED Requirements

### Requirement: Images must be uploaded during app creation (DEPRECATED)

**Priority**: N/A  
**Status**: Removed - replaced by immediate upload

~~Users should upload images when creating an app.~~ This requirement is replaced by immediate upload on selection.

**Rationale for Removal**:
- Poor UX (delayed upload causes wait time)
- No early error detection
- Inconsistent with chat page pattern
- Required temporary appId=0 handling during creation

**Migration Path**:
- Delete `uploadImagesBeforeCreate()` function
- Remove upload logic from `createApp()`
- Use imageStore for pre-uploaded images

---

### Requirement: Image IDs must be passed via URL query parameters (DEPRECATED)

**Priority**: N/A  
**Status**: Removed - replaced by imageStore persistence

~~When redirecting to chat page, imageIds should be passed via URL query string.~~ This requirement is replaced by using imageStore for state transfer.

**Rationale for Removal**:
- URL length limits with multiple images
- Only passes IDs, not full metadata (URLs, names, sizes)
- Requires additional API call in chat page to fetch metadata
- Inconsistent with Pinia store architecture

**Migration Path**:
- Remove `imageIds` from router.push() query params
- Remove `autoSend` from query params
- Rely on imageStore persistence across navigation
- Chat page checks imageStore directly

---

## Cross-References

**Related Capabilities**:
- `chat-page-upload` - Chat page upload flow (reference standard)
- `image-store-management` - imageStore state management
- `app-creation-flow` - App creation with images

**Dependencies**:
- Backend must support `appId=0` for temporary uploads ✅ **IMPLEMENTED**
- Backend must support `imageIds` parameter in app creation API ✅ **ALREADY SUPPORTED**
- Backend must handle image reassociation from appId=0 to real appId ⚠️ **PARTIAL** (images stored with appId=0, manual reassociation needed)

**Assumptions**:
- Pinia stores persist during Vue Router SPA navigation ✅ **VERIFIED**
- Backend has cleanup job for orphaned images (appId=0 without app) ⏳ **FUTURE ENHANCEMENT**
- Users understand page refresh loses uploaded images (known limitation) ✅ **ACCEPTED**

**Implementation Notes**:
- Backend modified: `AppImageServiceImpl.java` now accepts `appId=0`
- Validation changed from `appId <= 0` to `appId < 0`
- App validation skipped when `appId == 0`
- Images stored in `images/0/` directory
- Frontend implementation complete in `HomePage.vue`
