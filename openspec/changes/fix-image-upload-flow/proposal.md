# Change: Fix Image Upload Flow in Homepage

## Why

The image-to-code feature had a broken user flow where:
1. Images were uploaded AFTER app creation, causing the app to be created without knowledge of images
2. The app creation request didn't include `imageIds`, even though the backend API already supported it
3. When images were present, the system didn't automatically select `vue_project` as the code generation type
4. After app creation, users weren't automatically redirected with image context, requiring manual re-upload

This resulted in poor UX where users would upload images on the homepage but those images wouldn't be used in the initial code generation.

## What Changes

- **Modified** `HomePage.vue` to upload images BEFORE creating the app (using temporary appId=0)
- **Modified** `buildCreateAppRequest()` to accept and include `imageIds` parameter
- **Added** logic to auto-select `vue_project` type when images are present
- **Modified** `createApp()` to pass `imageIds` and `autoSend=1` query params when redirecting
- **Modified** `AppChatPage.vue` to detect URL params and auto-send initial message with images
- **Added** `uploadImagesBeforeCreate()` helper function to handle pre-upload
- **Added** `loadImagesFromIds()` placeholder function for future image loading

## Impact

**Affected code:**
- `yu-ai-code-mother-frontend/src/pages/HomePage.vue` (3 functions modified, 1 added)
- `yu-ai-code-mother-frontend/src/pages/app/AppChatPage.vue` (2 functions modified, 1 added)

**Affected specs:**
- `image-to-code` (capability needs to be formalized with proper requirements)

**User-visible changes:**
- Users now experience seamless flow: upload images → create app → auto-generate code
- Images are properly associated with apps from the start
- Vue project type is automatically selected when images are present

**Breaking changes:**
- None (changes are additive and backward compatible)

## Implementation Status

**Note:** This is a retroactive proposal. The changes have already been implemented as bug fixes to restore the intended behavior that was partially implemented in the backend but broken in the frontend flow.

## Related Work

- Backend already supports `imageIds` in `AppAddRequest.java`
- Backend already implements `chatToGenCodeWithImages()` in `AppServiceImpl.java`
- Backend already has `ImageAnalysisService` for vision model integration
- Frontend components (`ImageUploader.vue`) were already built but not properly integrated
