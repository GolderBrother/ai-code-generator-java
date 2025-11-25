# Spec: Vision-Based Code Generation

**Capability:** `vision-code-generation`  
**Domain:** Image-to-Code Microservice  
**Status:** New  

---

## ADDED Requirements

### Requirement: System SHALL integrate vision model for code generation

The system shall integrate Qwen-VL-Max vision model to generate frontend code from UI screenshot images.

#### Scenario: User generates code from uploaded UI screenshot

**Given:**
- User has uploaded a UI screenshot image to COS
- Image upload record exists in database with valid COS URL
- Qwen API key is configured
- User has sufficient quota for code generation

**When:**
- User triggers code generation for the uploaded image
- System retrieves image metadata from database
- System extracts COS image URL
- System calls QwenVLCodeGenerationProvider with COS URL

**Then:**
- Provider validates COS URL format (HTTP/HTTPS)
- Provider builds vision model prompt based on generation options
- Provider calls Qwen-VL-Max with ImageContent from COS URL
- Vision model fetches image from COS and analyzes UI elements
- Vision model generates HTML/CSS/JavaScript code
- Provider extracts generated code from response
- System saves generated code to database with metadata
- System returns generation result to user

**And:**
- Processing completes within 60 seconds
- Generated code includes semantic HTML markup
- Generated code includes complete CSS styles
- Generated code includes JavaScript for interactive elements (if detected)
- Token usage is tracked and logged
- Processing time is recorded

---

#### Scenario: URL validation rejects non-HTTP protocols

**Given:**
- System has received code generation request
- Image record contains invalid URL protocol

**When:**
- Image URL starts with "file://"
- OR Image URL starts with "ftp://"
- OR Image URL is blank or null

**Then:**
- Provider throws ImageValidationException
- Error message clearly states "Image URL must be HTTP/HTTPS"
- Error code is "INVALID_URL_PROTOCOL"
- No vision API call is made
- User receives actionable error message
- Error is logged with URL (sanitized)

---

#### Scenario: Vision model handles different code language options

**Given:**
- User has uploaded UI screenshot
- User specifies code language preference

**When:**
- User requests HTML code generation
- OR User requests Vue code generation  
- OR User requests React code generation

**Then:**
- Provider builds language-specific prompt
- Vision model generates code in requested language/framework
- Generated code follows framework conventions
- For Vue: Includes `<template>`, `<script setup>`, `<style scoped>`
- For React: Includes JSX components with proper hooks
- For HTML: Includes standalone HTML file with embedded CSS/JS

---

#### Scenario: Generation options affect code output

**Given:**
- User has uploaded UI screenshot
- User specifies generation options

**When:**
- User enables responsive design option
- User enables accessibility option
- User enables code comments option

**Then:**
- Responsive design: Generated code includes media queries and mobile-first CSS
- Accessibility: Generated code includes ARIA labels, alt text, semantic HTML
- Comments: Generated code includes explanatory comments for key sections
- All options are reflected in the vision model prompt
- Generated code quality meets specified requirements

---

#### Scenario: Error handling for COS URL accessibility issues

**Given:**
- System attempts to generate code
- COS URL is formatted correctly but inaccessible

**When:**
- Qwen-VL-Max attempts to fetch image from COS URL
- COS returns 403 Forbidden or 404 Not Found
- OR Network timeout occurs

**Then:**
- Vision model returns error response
- Provider catches error and builds failure result
- Error message indicates URL accessibility issue
- Processing time is still recorded
- Generation status is marked as FAILED
- Error details are saved for debugging
- User sees clear error message suggesting to re-upload image

---

### Requirement: System SHALL support provider configuration and selection

The system shall support multiple code generation providers with runtime selection.

#### Scenario: Mock provider is used for development/testing

**Given:**
- Application configuration sets `code-generation.provider=mock`

**When:**
- System starts up
- Spring context initializes beans

**Then:**
- MockAIProvider bean is created
- QwenVLCodeGenerationProvider bean is NOT created (conditional)
- CodeGenerationService uses MockAIProvider
- Generated code is hardcoded sample HTML/Vue
- No external API calls are made
- Processing simulates 2-second delay

---

#### Scenario: Qwen-VL provider is used for production

**Given:**
- Application configuration sets `code-generation.provider=qwen-vl`
- QWEN_API_KEY environment variable is set

**When:**
- System starts up
- Spring context initializes beans

**Then:**
- QwenVLCodeGenerationProvider bean is created
- VisionChatModel bean is configured with Qwen API credentials
- CodeGenerationService uses QwenVLCodeGenerationProvider
- Real vision model calls are made
- Generated code comes from actual AI analysis

---

#### Scenario: Provider health check

**Given:**
- Code generation provider is configured

**When:**
- System health check is requested
- `isAvailable()` method is called on provider

**Then:**
- Mock provider always returns true
- Qwen-VL provider returns true if visionChatModel bean exists
- Health status reflects provider availability
- Unavailable provider triggers alert/warning

---

### Requirement: System SHALL configure vision model with optimal parameters

The system shall configure LangChain4j vision model with appropriate settings for code generation.

#### Scenario: Vision model is configured with optimal parameters

**Given:**
- System is starting up
- Configuration properties are loaded from application.yml

**When:**
- VisionModelConfig bean initialization occurs

**Then:**
- ChatLanguageModel bean is created with name "visionChatModel"
- Model name is set to "qwen-vl-max"
- Base URL is "https://dashscope.aliyuncs.com/compatible-mode/v1"
- API key is loaded from QWEN_API_KEY environment variable
- Timeout is set to 60 seconds (for long code generation tasks)
- Temperature is set to 0.1 (deterministic output)
- Max tokens is set to 8192 (allow long code responses)
- Request/response logging is enabled for debugging

---

#### Scenario: Missing API key prevents startup

**Given:**
- Configuration sets `code-generation.provider=qwen-vl`
- QWEN_API_KEY environment variable is NOT set

**When:**
- System attempts to start
- VisionModelConfig attempts to create visionChatModel bean

**Then:**
- Bean creation fails
- Application startup fails with clear error message
- Error message indicates missing QWEN_API_KEY
- Application does not start in broken state

---

### Requirement: System SHALL capture generation metadata

The system shall capture and persist comprehensive metadata about code generation.

#### Scenario: Successful generation saves complete metadata

**Given:**
- Vision model has successfully generated code
- Provider returns successful CodeGenerationResult

**When:**
- CodeGenerationService processes the result

**Then:**
- Generated code is saved to database
- Model name ("qwen-vl-max") is recorded
- Processing time in milliseconds is recorded
- Token usage JSON is saved (prompt_tokens, completion_tokens, total_tokens)
- Generation status is set to COMPLETED
- Quality score can be calculated (future enhancement)
- Timestamp records when generation completed

---

#### Scenario: Failed generation saves error details

**Given:**
- Vision model call has failed
- Provider returns failed CodeGenerationResult with error message

**When:**
- CodeGenerationService processes the result

**Then:**
- Generation status is set to FAILED
- Error message is saved to database
- Processing time is still recorded
- Generated code field is empty
- User can view error details
- System logs full error context for debugging

---

### Requirement: System SHALL use effective prompts for quality code

The system shall construct effective prompts that guide the vision model to generate high-quality code.

#### Scenario: System prompt establishes role and expectations

**Given:**
- Provider is preparing to call vision model

**When:**
- System prompt is constructed

**Then:**
- Prompt establishes role as "expert frontend developer"
- Prompt instructs to analyze UI and generate production-ready code
- Prompt specifies code quality requirements
- Prompt emphasizes clean, maintainable code
- Prompt requests semantic HTML, modern CSS, proper JavaScript
- Prompt is in Chinese (matching main app's language)

---

#### Scenario: User prompt includes specific instructions

**Given:**
- User has specified generation options
- Provider is building user message

**When:**
- User prompt is constructed

**Then:**
- Prompt specifies desired code language
- Prompt lists specific requirements (responsive, accessibility, comments)
- Prompt instructs to "只返回代码,不要其他解释" (code only, no explanations)
- Prompt is clear and unambiguous
- Image is included via ImageContent.from(cosUrl)

---

## MODIFIED Requirements

### Requirement: CodeGenerationProvider interface SHALL accept image URLs instead of streams

**Previous Behavior:**
- Interface method: `CodeGenerationResult generateCode(InputStream imageData, ...)`
- Providers receive image as input stream
- Implies local file reading

**New Behavior:**
- Interface method: `CodeGenerationResult generateCode(String imageUrl, ...)`
- Providers receive image as URL
- Enables direct cloud API usage

**Rationale:**
Cloud vision APIs (Qwen-VL-Max, GPT-4 Vision, etc.) require publicly accessible URLs, not local file streams. Using URLs is simpler, faster, and aligns with cloud architecture.

#### Scenario: Provider receives COS URL instead of input stream

**Given:**
- Image has been uploaded to COS with public URL
- Image metadata is stored in database

**When:**
- CodeGenerationService calls provider.generateCode()

**Then:**
- Provider receives String imageUrl parameter (e.g., "https://cos.ap-guangzhou.myqcloud.com/image.jpg")
- Provider does NOT receive InputStream
- URL can be passed directly to vision API
- No local file reading required

---

### Requirement: CodeGenerationService SHALL use COS URLs directly

**Previous Behavior:**
- Service reads image from local storage path
- Creates InputStream from file
- Passes stream to provider

**New Behavior:**
- Service retrieves COS URL from database
- Validates URL format
- Passes URL directly to provider

**Rationale:**
Images are already uploaded to COS with public URLs. No need to download locally just to pass to a cloud API that will fetch from COS anyway.

#### Scenario: Service extracts COS URL from database and passes to provider

**Given:**
- ImageUpload record exists with id=123
- ImageUpload.storageUrl = "https://cos.ap-guangzhou.myqcloud.com/abc123.jpg"
- User requests code generation for image 123

**When:**
- CodeGenerationService.generateCode(123, userId, options) is called

**Then:**
- Service retrieves ImageUpload from database
- Service extracts storageUrl field
- Service calls codeGenerationProvider.generateCode(storageUrl, options)
- No local file reading occurs
- No InputStream is created
- URL is passed directly to provider

---

## REMOVED Requirements

### Requirement: Local File Storage for Code Generation

**Previous:**
- System downloads images from COS to local temporary directory
- System creates file:// URIs from local paths
- System passes file URIs to providers
- System cleans up temporary files after processing

**Removed Because:**
- Cloud vision APIs cannot access local file:// URIs
- Unnecessary download step adds latency (5-10s)
- Disk I/O overhead
- Complexity of temp file management
- Risk of orphaned files on disk

**Impact:**
- Faster processing (no download step)
- Simpler code (remove ~150 lines)
- No disk space concerns
- More reliable (fewer failure points)

---

## Acceptance Criteria

### Functional Criteria
- [ ] Real code generation works (not just mock)
- [ ] COS URLs used directly (no file:// URIs in logs)
- [ ] Multiple code languages supported (HTML, Vue, React)
- [ ] Generation options affect output (responsive, accessibility, comments)
- [ ] Error handling is robust and clear
- [ ] Both mock and qwen-vl providers work correctly

### Performance Criteria
- [ ] Code generation completes within 60 seconds
- [ ] No unnecessary file downloads
- [ ] Processing time is logged
- [ ] Token usage is tracked

### Quality Criteria
- [ ] Generated code is syntactically valid
- [ ] Generated code includes semantic HTML
- [ ] Generated code includes complete CSS
- [ ] Generated code matches UI screenshot visually
- [ ] Code follows modern best practices

### Operational Criteria
- [ ] Provider selection via configuration
- [ ] Health checks work
- [ ] Logging is comprehensive
- [ ] Errors are actionable
- [ ] Metrics are tracked

---

## Dependencies

**Upstream:**
- Image upload to COS (must be working)
- Database records must include storageUrl field
- Qwen API key must be obtained

**Downstream:**
- Frontend must handle potentially long wait times (15-30s)
- Frontend should display loading indicators
- Users should be informed of quota limits

---

## Monitoring

### Metrics to Track
- Code generation success rate
- Average processing time
- Token usage per request
- Error rate by error type
- Provider availability status

### Alerts
- Alert if success rate drops below 90%
- Alert if average processing time exceeds 45s
- Alert if error rate exceeds 10%
- Alert if provider becomes unavailable

---

## Security Considerations

### API Key Management
- API keys stored in environment variables only
- Never commit API keys to code or config files
- Rotate keys periodically
- Monitor quota usage to detect abuse

### URL Validation
- Only accept http:// and https:// protocols
- Validate URL domain (should be from configured COS bucket)
- Prevent SSRF attacks (no localhost, internal IPs, etc.)
- Log all URLs for audit trail

### Generated Code Safety
- Never execute generated code on server
- Return code as plain text only
- Frontend can preview in sandboxed iframe
- Warn users to review code before production use

---

## Future Enhancements

After initial implementation, consider:

1. **Caching:** Cache generated code for identical images (MD5 hash)
2. **Batch Processing:** Generate code for multiple images in parallel
3. **Streaming:** Stream generated code as it's produced
4. **Quality Scoring:** Automatically rate code quality
5. **Refinement:** Allow users to request modifications via follow-up prompts
6. **Component Libraries:** Integrate with Ant Design Vue, Element Plus, etc.
7. **Multi-Image Support:** Analyze multiple screenshots for complete websites
8. **Style Transfer:** Apply custom design systems/themes

---

## References

**Related Specs:**
- Image upload spec (COS integration)
- User quota spec (rate limiting)
- Main app vision model spec (same Qwen-VL-Max usage pattern)

**External Documentation:**
- [Qwen-VL-Max API Docs](https://help.aliyun.com/zh/dashscope/developer-reference/qwen-vl-max)
- [LangChain4j Documentation](https://docs.langchain4j.dev/)
- [Spring Boot Conditional Beans](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.developing-auto-configuration.condition-annotations)
