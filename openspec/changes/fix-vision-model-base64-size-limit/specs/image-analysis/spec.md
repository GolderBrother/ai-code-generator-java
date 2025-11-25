# Spec Delta: Image Analysis

**Change ID**: `fix-vision-model-base64-size-limit`  
**Capability**: `image-analysis`  

---

## ADDED Requirements

### Requirement: Temporary File Storage for Vision Analysis

The system SHALL store downloaded images as temporary local files during vision analysis to avoid base64 encoding overhead.

#### Scenario: Large image analysis without size limit errors

- **GIVEN** a user uploads a PNG image of 5MB
- **AND** the image is stored on COS with a public URL
- **WHEN** the system analyzes the image with the vision model
- **THEN** the system SHALL download the image to a temporary local file
- **AND** the system SHALL pass the file URI (file://) to the vision model
- **AND** the system SHALL NOT encode the image as base64
- **AND** the vision model SHALL successfully analyze the image without "input length" errors

#### Scenario: Automatic cleanup after successful analysis

- **GIVEN** multiple images have been downloaded to temporary local files
- **WHEN** the vision analysis completes successfully
- **THEN** the system SHALL delete all temporary files within 1 second
- **AND** the temp directory SHALL contain zero files for this request
- **AND** the cleanup SHALL be logged at INFO level

#### Scenario: Automatic cleanup after analysis failure

- **GIVEN** images have been downloaded to temporary local files
- **WHEN** the vision analysis fails with an exception
- **THEN** the system SHALL delete all temporary files in a finally block
- **AND** the cleanup SHALL execute regardless of the exception type
- **AND** the original exception SHALL be propagated to the caller

#### Scenario: Concurrent requests without file collisions

- **GIVEN** 10 concurrent requests are analyzing different images
- **WHEN** each request downloads images to temporary files
- **THEN** the system SHALL generate unique filenames using UUID
- **AND** no two requests SHALL write to the same file
- **AND** each request SHALL only delete its own temporary files

### Requirement: Startup Purge of Orphaned Files

The system SHALL purge orphaned temporary files on application startup to recover from crashes.

#### Scenario: Purge orphaned files from previous run

- **GIVEN** the application previously crashed leaving 3 orphaned temporary files
- **WHEN** the application starts up
- **THEN** the system SHALL delete all files in the temp directory
- **AND** the system SHALL log the count of purged files
- **AND** the application SHALL start successfully

#### Scenario: Startup with clean temp directory

- **GIVEN** the temp directory is empty or doesn't exist
- **WHEN** the application starts up
- **THEN** the system SHALL create the temp directory if needed
- **AND** the system SHALL log "0 orphaned files purged"
- **AND** the application SHALL start successfully

### Requirement: Configurable Temporary Directory

The system SHALL support configurable temporary directory location for vision analysis files.

#### Scenario: Default temp directory configuration

- **GIVEN** no custom temp directory is configured
- **WHEN** the application starts
- **THEN** the system SHALL use `${java.io.tmpdir}/ai-code-gen` as the base directory
- **AND** the system SHALL create a subdirectory `vision-analysis`
- **AND** the full path SHALL be `${java.io.tmpdir}/ai-code-gen/vision-analysis/`

#### Scenario: Custom temp directory configuration

- **GIVEN** the configuration property `app.temp-dir` is set to `/custom/temp`
- **WHEN** the application starts
- **THEN** the system SHALL use `/custom/temp/vision-analysis` for temporary files
- **AND** the system SHALL create the directory if it doesn't exist
- **AND** the system SHALL log the configured temp directory path

### Requirement: Secure File Naming Convention

The system SHALL use UUID-based filenames with original file extensions to prevent collisions and maintain format information.

#### Scenario: PNG image file naming

- **GIVEN** a PNG image is being downloaded from COS
- **WHEN** the system creates a temporary file
- **THEN** the filename SHALL match the pattern `{uuid}.png`
- **AND** the UUID SHALL be generated using `UUID.randomUUID()`
- **AND** the extension SHALL preserve the original MIME type

#### Scenario: JPEG image file naming

- **GIVEN** a JPEG image with URL ending in `.jpg`
- **WHEN** the system creates a temporary file
- **THEN** the filename SHALL match the pattern `{uuid}.jpg`
- **AND** the UUID SHALL be unique across all concurrent requests

#### Scenario: Unknown image type file naming

- **GIVEN** an image with unknown extension or no extension
- **WHEN** the system creates a temporary file
- **THEN** the filename SHALL default to `{uuid}.png`
- **AND** the system SHALL log a warning about unknown type

---

## MODIFIED Requirements

### Requirement: Image Download and Processing

The system SHALL download images from COS URLs and prepare them for vision model analysis using local file storage instead of base64 encoding.

**Modified Behavior**: Previously, images were downloaded to memory and base64-encoded. Now, images are saved directly to local temporary files.

#### Scenario: Download image to temporary file

- **GIVEN** an image URL from COS: `https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/test.png`
- **WHEN** the system downloads the image
- **THEN** the system SHALL save the image bytes to a local file
- **AND** the file SHALL be located in the temp directory
- **AND** the file SHALL have a UUID-based name with `.png` extension
- **AND** the download SHALL complete within 30 seconds
- **AND** the system SHALL log the file path and size

#### Scenario: Large file download success

- **GIVEN** an image of 8MB on COS
- **WHEN** the system downloads the image
- **THEN** the download SHALL succeed (no size rejection)
- **AND** the file SHALL be saved to disk
- **AND** the memory usage SHALL remain low (< 50MB)

#### Scenario: Oversized file rejection

- **GIVEN** an image of 12MB on COS
- **WHEN** the system attempts to download the image
- **THEN** the download SHALL fail with ImageProcessingException
- **AND** the error message SHALL indicate "图片文件过大（最大10MB）"
- **AND** no temporary file SHALL be created

### Requirement: Vision Model Integration

The system SHALL send image file URIs to the vision model instead of base64-encoded data URLs.

**Modified Behavior**: Previously used `data:image/png;base64,{base64data}`. Now uses `file:///absolute/path/uuid.png`.

#### Scenario: Create file URI for vision model

- **GIVEN** a temporary file at `/tmp/ai-code-gen/vision-analysis/abc-123.png`
- **WHEN** the system prepares the image for vision model analysis
- **THEN** the system SHALL create a file URI: `file:///tmp/ai-code-gen/vision-analysis/abc-123.png`
- **AND** the system SHALL create `ImageContent.from(fileUri)`
- **AND** the ImageContent SHALL be added to the UserMessage

#### Scenario: Vision model analyzes from local file

- **GIVEN** a UserMessage containing file URI `file:///tmp/ai-code-gen/vision-analysis/test.png`
- **WHEN** the vision model is invoked
- **THEN** the vision model SHALL read the image from the local file path
- **AND** the API request payload SHALL NOT contain base64 data
- **AND** the API request size SHALL be minimal (< 5KB excluding file content)

#### Scenario: Reduced payload size prevents input length errors

- **GIVEN** a 5MB image previously causing "input length [1, 129024]" error with base64
- **WHEN** the system sends the file URI to the vision model
- **THEN** the vision model SHALL successfully process the request
- **AND** the response SHALL contain actual image analysis
- **AND** no "invalid_parameter_error" SHALL occur

---

## REMOVED Requirements

### Requirement: Base64 Image Encoding

**Reason**: Base64 encoding inflates payload size by 33%, causing vision model API input length limit errors for images larger than ~300KB. Local file storage eliminates this overhead.

**Migration**: Existing code using `encodeToBase64()` and `createDataUrl()` methods will be replaced with `downloadToLocalFile()` and `createFileUri()` methods. No API changes for external clients.

#### Scenario: Previously - Base64 encoding (REMOVED)

- **GIVEN** an image of 400KB downloaded to memory
- **WHEN** the system prepared the image for vision model
- **THEN** the system would encode it to base64 (~533KB)
- **AND** create a data URL `data:image/png;base64,...`

**This scenario is REMOVED** - The system no longer uses base64 encoding.

### Requirement: Data URL Construction

**Reason**: No longer needed with file-based approach. Vision model reads directly from local files.

**Migration**: Replace `createDataUrl()` calls with `createFileUri()` calls.

#### Scenario: Previously - Data URL formatting (REMOVED)

- **GIVEN** a base64-encoded image string
- **AND** a MIME type `image/png`
- **WHEN** the system constructed the data URL
- **THEN** it would format as `data:image/png;base64,{base64data}`

**This scenario is REMOVED** - The system now uses file URIs instead of data URLs.
