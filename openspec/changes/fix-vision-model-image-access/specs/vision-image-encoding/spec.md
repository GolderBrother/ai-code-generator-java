# Spec: Vision Model Image Encoding

**Capability**: `vision-image-encoding`  
**Version**: 1.0  
**Status**: Proposed  
**Owner**: Backend Team  

---

## Overview

This spec defines the requirements for encoding images as base64 data URLs before sending to the vision model API, enabling successful image analysis when URL-based access fails.

---

## ADDED Requirements

### Requirement: Download Images from COS URLs

**ID**: `VIE-001`  
**Priority**: Critical  

The system must download images from COS (Cloud Object Storage) URLs to memory before processing.

#### Scenario: Download PNG image from COS

**Given** a valid COS image URL `https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/test.png`  
**When** the image analysis service attempts to download the image  
**Then** the image bytes are successfully downloaded to memory  
**And** the download completes within 30 seconds  
**And** the downloaded data size matches the Content-Length header  

#### Scenario: Reject oversized images

**Given** a COS image URL pointing to a 15MB file  
**When** the download process checks the Content-Length header  
**Then** the download is rejected before fetching  
**And** an error message "图片文件过大（最大10MB）" is returned  
**And** no data is downloaded  

#### Scenario: Handle network timeout

**Given** a COS image URL that is slow to respond  
**When** the connection timeout of 10 seconds is exceeded  
**Then** an IOException is thrown  
**And** the error is logged with the URL  
**And** a user-friendly error message is returned  

#### Scenario: Validate HTTP response code

**Given** a COS image URL that returns HTTP 404  
**When** the download process checks the response code  
**Then** an IOException is thrown with message "下载图片失败: HTTP 404"  
**And** the failure is logged  
**And** user sees error "图片文件不存在，请重新上传"  

---

### Requirement: Detect Image MIME Type

**ID**: `VIE-002`  
**Priority**: High  

The system must correctly identify the MIME type of images based on file extension.

#### Scenario: Detect PNG image

**Given** an image URL ending with `.png`  
**When** MIME type detection is performed  
**Then** the MIME type `image/png` is returned  

#### Scenario: Detect JPEG image

**Given** an image URL ending with `.jpg` or `.jpeg`  
**When** MIME type detection is performed  
**Then** the MIME type `image/jpeg` is returned  

#### Scenario: Handle unknown extension

**Given** an image URL ending with `.unknown`  
**When** MIME type detection is performed  
**Then** the default MIME type `image/png` is returned  
**And** a warning is logged  

#### Scenario: Case-insensitive matching

**Given** an image URL ending with `.PNG` or `.JPG` (uppercase)  
**When** MIME type detection is performed  
**Then** the correct MIME type is returned regardless of case  

---

### Requirement: Encode Images to Base64

**ID**: `VIE-003`  
**Priority**: Critical  

The system must encode image byte arrays to base64 format for transmission to the vision model API.

#### Scenario: Encode small image

**Given** a byte array of size 100KB  
**When** base64 encoding is applied  
**Then** a base64 string of approximately 133KB is returned  
**And** the encoding completes within 10 milliseconds  

#### Scenario: Encode large image

**Given** a byte array of size 5MB  
**When** base64 encoding is applied  
**Then** a base64 string of approximately 6.7MB is returned  
**And** the encoding completes within 100 milliseconds  
**And** no memory errors occur  

#### Scenario: Handle empty byte array

**Given** an empty byte array  
**When** base64 encoding is applied  
**Then** an empty base64 string is returned  
**And** no errors occur  

---

### Requirement: Construct Data URLs

**ID**: `VIE-004`  
**Priority**: Critical  

The system must construct properly formatted data URLs from MIME type and base64 data.

#### Scenario: Create PNG data URL

**Given** MIME type `image/png`  
**And** base64 data `iVBORw0KGgoAAAA...`  
**When** a data URL is constructed  
**Then** the result is `data:image/png;base64,iVBORw0KGgoAAAA...`  
**And** the format exactly matches RFC 2397 specification  

#### Scenario: Create JPEG data URL

**Given** MIME type `image/jpeg`  
**And** base64 data `/9j/4AAQSkZJRg...`  
**When** a data URL is constructed  
**Then** the result is `data:image/jpeg;base64,/9j/4AAQSkZJRg...`  

#### Scenario: Validate inputs

**Given** null MIME type or null base64 data  
**When** data URL construction is attempted  
**Then** a NullPointerException is prevented  
**And** an appropriate error is logged  

---

### Requirement: Integrate Base64 Encoding into Vision Analysis

**ID**: `VIE-005`  
**Priority**: Critical  

The vision analysis service must use base64-encoded data URLs instead of HTTP URLs when calling the vision model.

#### Scenario: Analyze single image with base64

**Given** a user request to analyze image ID 50  
**And** the image URL is `https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/test.png`  
**When** the vision analysis service processes the request  
**Then** the image is downloaded from the URL  
**And** the image is encoded to base64  
**And** a data URL is created  
**And** the ImageContent is created from the data URL  
**And** the vision model receives the base64-encoded image  
**And** the vision model returns specific analysis (not "无法查看图片")  

#### Scenario: Analyze multiple images with base64

**Given** a user request to analyze image IDs [50, 51, 52]  
**When** the vision analysis service processes the request  
**Then** all 3 images are downloaded and encoded  
**And** 3 ImageContent objects are created with data URLs  
**And** the vision model receives all 3 base64-encoded images  
**And** the analysis includes details from all 3 images  

#### Scenario: Log base64 processing steps

**Given** any image analysis request  
**When** base64 encoding is performed  
**Then** logs include "开始下载图片: {url}"  
**And** logs include "图片下载成功: size={bytes} bytes"  
**And** logs include "添加Base64编码图片: base64Length={length}"  
**And** logs include "调用视觉模型分析图片（Base64模式）"  

---

### Requirement: Handle Image Download Errors

**ID**: `VIE-006`  
**Priority**: High  

The system must gracefully handle all image download failures with user-friendly error messages.

#### Scenario: Network error during download

**Given** a COS image URL  
**And** the network connection fails mid-download  
**When** an IOException occurs  
**Then** the error is caught and wrapped in ImageProcessingException  
**And** user sees "图片下载失败，请检查网络连接"  
**And** the full error is logged for debugging  

#### Scenario: Invalid Content-Type

**Given** a URL that returns Content-Type `text/html`  
**When** the download process validates Content-Type  
**Then** an IOException is thrown with message "URL不是图片: Content-Type=text/html"  
**And** user sees "URL不是有效的图片文件"  

#### Scenario: HTTP 403 Forbidden

**Given** a COS image URL that returns HTTP 403  
**When** the download is attempted  
**Then** an IOException is thrown  
**And** user sees "图片访问被拒绝，请检查权限设置"  
**And** the error includes the URL for debugging  

---

### Requirement: Maintain Performance Standards

**ID**: `VIE-007`  
**Priority**: Medium  

The base64 encoding process must not significantly degrade system performance.

#### Scenario: Single image processing time

**Given** a 500KB PNG image  
**When** the download, encode, and analysis workflow completes  
**Then** the total added latency (download + encode) is less than 2 seconds  
**And** the vision model call completes within 10 seconds total  

#### Scenario: Multiple images processing time

**Given** 3 images of 500KB each  
**When** all are downloaded and encoded  
**Then** the total processing time is less than 15 seconds  
**And** downloads occur sequentially (not parallel, to avoid memory spike)  

#### Scenario: Memory usage limits

**Given** 3 images of 2MB each  
**When** all are loaded into memory simultaneously  
**Then** the peak memory usage is less than 50MB  
**And** memory is released after analysis completes  
**And** no memory leaks occur across multiple requests  

---

### Requirement: Maintain Resource Cleanup

**ID**: `VIE-008`  
**Priority**: High  

The system must properly release all resources (connections, streams, memory) after image processing.

#### Scenario: Close HTTP connections

**Given** an image download via HttpURLConnection  
**When** the download completes (success or failure)  
**Then** the connection.disconnect() method is called  
**And** no connections are left open  

#### Scenario: Release memory after encoding

**Given** large image byte arrays loaded into memory  
**When** base64 encoding completes  
**Then** the byte arrays are eligible for garbage collection  
**And** no strong references remain  

#### Scenario: Cleanup on exception

**Given** an IOException during image download  
**When** the exception is thrown  
**Then** all opened streams are closed  
**And** all connections are disconnected  
**And** partial data is discarded  

---

## MODIFIED Requirements

### Requirement: Vision Model Image Analysis (Modified)

**ID**: `VMA-001` (existing requirement, now modified)  
**Priority**: Critical  

**Previous Behavior**:
- Vision model received HTTP URLs via `ImageContent.from(httpUrl)`
- Model attempted to fetch images from external URLs
- Failed with "无法查看图片" errors

**New Behavior**:
- Vision model receives base64-encoded data URLs via `ImageContent.from(dataUrl)`
- Image data is embedded directly in the request
- Model successfully analyzes images without external URL fetching

#### Scenario: Vision model receives base64 instead of URL

**Given** an image analysis request  
**When** the UserMessage is constructed  
**Then** the ImageContent contains a data URL starting with `data:image/`  
**And** the data URL includes base64-encoded image data  
**And** the vision model does NOT receive any `https://` URLs  

#### Scenario: Vision model returns specific analysis

**Given** a base64-encoded UI design image  
**When** the vision model processes the request  
**Then** the response contains specific design details from the actual image  
**And** the response does NOT contain "无法直接查看或分析图片内容"  
**And** the response does NOT contain generic templates or frameworks  
**And** the response includes actual color values, layout descriptions, and component details  

---

## REMOVED Requirements

None. This change is purely additive and improves existing functionality without removing features.

---

## Dependencies

### Internal Dependencies
- **Image Upload Service**: Must continue storing COS URLs in database
- **COS Manager**: URLs must remain publicly accessible for backend downloads
- **Vision Analysis Service**: Must support data URLs in ImageContent

### External Dependencies
- **Alibaba DashScope API**: Must support base64-encoded images in OpenAI-compatible mode
- **LangChain4j Library**: Must properly serialize data URLs in API requests
- **COS (Tencent Cloud)**: Image URLs must return 200 OK with `image/*` Content-Type

---

## Testing Requirements

### Unit Tests
- `testDownloadImageFromUrl()` - Verify download logic
- `testDetectMimeType()` - Verify MIME type detection
- `testEncodeToBase64()` - Verify base64 encoding
- `testCreateDataUrl()` - Verify data URL construction
- `testDownloadError_NetworkTimeout()` - Verify timeout handling
- `testDownloadError_InvalidContentType()` - Verify validation
- `testDownloadError_FileTooLarge()` - Verify size limit

### Integration Tests
- `testAnalyzeImage_WithBase64_PNG()` - End-to-end PNG analysis
- `testAnalyzeImage_WithBase64_JPEG()` - End-to-end JPEG analysis
- `testAnalyzeMultipleImages_WithBase64()` - Multiple images
- `testVisionModelResponse_NotGenericTemplate()` - Verify actual analysis
- `testErrorHandling_InvalidURL()` - Error handling flow

### Performance Tests
- `testPerformance_SingleImage()` - Measure latency
- `testPerformance_MultipleImages()` - Measure bulk processing
- `testMemoryUsage_LargeImages()` - Verify memory limits
- `testNoMemoryLeaks()` - Verify cleanup across multiple requests

---

## Acceptance Criteria

### Functional
1. ✅ Images are downloaded from COS URLs successfully
2. ✅ MIME types are detected correctly for PNG, JPEG, GIF, WebP
3. ✅ Base64 encoding produces valid output
4. ✅ Data URLs are properly formatted
5. ✅ Vision model receives base64-encoded images
6. ✅ Vision model returns specific image analysis
7. ✅ Code generation completes successfully
8. ✅ Error handling covers all failure modes

### Non-Functional
9. ✅ Single image processing adds < 2s latency
10. ✅ Multiple images (3x) complete within 15s
11. ✅ Memory usage < 50MB for 3 images
12. ✅ All resources properly released
13. ✅ No memory leaks across requests

### Quality
14. ✅ All methods have JavaDoc comments
15. ✅ Error messages are user-friendly
16. ✅ Comprehensive logging for debugging
17. ✅ Code follows existing style conventions

---

## Rollback Criteria

Rollback if:
1. Vision model still returns "无法查看图片" errors after base64 implementation
2. Performance degrades beyond acceptable limits (> 15s for single image)
3. Memory usage exceeds 100MB per request
4. Critical bugs discovered in production within first 24 hours

---

## Monitoring

### Key Metrics
- **Success Rate**: % of image analyses that return specific (not generic) responses
- **Latency**: P50, P95, P99 for download + encode + vision model call
- **Error Rate**: % of requests failing at download, encoding, or analysis stages
- **Memory Usage**: Peak heap usage during image processing

### Alerts
- Success rate drops below 90% → Investigate immediately
- P95 latency exceeds 20 seconds → Performance review
- Error rate exceeds 10% → Check COS availability or API issues
- Memory usage exceeds 200MB → Possible memory leak

---

## Future Enhancements

1. **Image Caching**: Cache base64-encoded images in Redis to avoid re-downloading
2. **Parallel Downloads**: Download multiple images concurrently (with memory limits)
3. **Image Compression**: Automatically compress images > 2MB before encoding
4. **Fallback Strategy**: Try URL first, fall back to base64 if model supports it
5. **CDN Integration**: Use CDN for faster image downloads
