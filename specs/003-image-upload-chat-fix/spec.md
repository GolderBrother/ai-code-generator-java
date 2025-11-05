# Feature Specification: Chat Image Display and Upload Fixes

**Feature Branch**: `003-image-upload-chat-fix`  
**Created**: 2025-11-02  
**Status**: Draft  
**Input**: User description: "1,问题修复:发出去的图片,在对话消息中需要展示出来,现在展示的是[破图] 2,问题修复,在对话页面,图片+提示词发送出去后,前端一直卡在生成中,代码没有生成,后端日志如下:2025-11-02T11:06:36.300+08:00 INFO 20205 --- [yu-ai-code-mother-backend] [nio-8123-exec-8] c.y.y.service.impl.AppServiceImpl : 开始分析 1 张图片... 2025-11-02T11:06:36.301+08:00 INFO 20205 --- [yu-ai-code-mother-backend] [nio-8123-exec-8] c.y.y.s.impl.ImageAnalysisServiceImpl : 开始分析 1 张图片 2025-11-02T11:06:36.301+08:00 INFO 20205 --- [yu-ai-code-mother-backend] [nio-8123-exec-8] c.y.y.s.impl.ImageAnalysisServiceImpl : 添加图片 1: /api/app/image/340061750122647552/2c0a810a-371d-4766-8086-bffd695fe213.png 2025-11-02T11:06:36.302+08:00 INFO 20205 --- [yu-ai-code-mother-backend] [nio-8123-exec-8] c.y.y.s.impl.ImageAnalysisServiceImpl : 调用视觉模型分析图片，提示词长度: 588 字符 2025-11-02T11:06:36.302+08:00 INFO 20205 --- [yu-ai-code-mother-backend] [nio-8123-exec-8] d.l.http.client.log.LoggingHttpClient : HTTP request: - method: POST - url: https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions - headers: [Authorization: Beare...b5], [User-Agent: langchain4j-openai], [Content-Type: application/json] - body: { model : qwen-vl-max-2025-08-13, messages : [ { role : user, content : 请详细分析以下网页设计图片，提取关键的设计要素，用于生成网站代码。\n\n请按照以下结构进行分析：\n\n1. **整体布局**：\n   - 页面类型（首页/详情页/列表页等）\n   - 布局方式（单栏/双栏/多栏/网格等）\n   - 主要区域划分（头部/导航/内容区/侧边栏/底部等）\n\n2. **设计风格**：\n   - 主色调和配色方案\n   - 设计风格（现代/简约/商务/创意等）\n   - 视觉特点\n\n3. **组件清单**：\n   - 导航栏（位置、样式、菜单项）\n   - 按钮（样式、颜色、位置）\n   - 卡片/列表（布局、内容结构）\n   - 表单（输入框、选择器等）\n   - 图片/图标（位置、大小）\n   - 其他UI组件\n\n4. **交互元素**：\n   - 可点击元素\n   - 悬停效果\n   - 动画效果\n\n5. **内容结构**：\n   - 标题层级\n   - 文本内容\n   - 图片内容\n   - 数据展示方式\n\n6. **响应式设计**：\n   - 是否需要响应式\n   - 移动端适配要点\n\n请用清晰、结构化的方式描述，便于AI理解并生成相应的代码。\n\n\n请分析以下图片：\n\n图片 1：/api/app/image/340061750122647552/2c0a810a-371d-4766-8086-bffd695fe213.png\n\n } ], temperature : 0.1, stream : false, max_tokens : 4096 } 3,首页的上传附件(图片)生成代码功能还是缺少,要补充,参考聊天界面上传附件(图片)功能"

## User Scenarios & Testing

### User Story 1 - Chat Image Display (Priority: P1)

Users can send images in the chat conversation and see them displayed correctly in the message history, rather than seeing broken image indicators.

**Why this priority**: This is the most critical issue as it directly impacts the core user experience. Users cannot effectively use the image-based conversation feature if uploaded images don't display properly.

**Independent Test**: Can be fully tested by uploading an image in the chat interface and verifying it displays correctly in the conversation history, delivering immediate visual feedback to users.

**Acceptance Scenarios**:

1. **Given** a user is in a chat conversation, **When** they upload an image and send it, **Then** the image displays correctly in their message bubble
2. **Given** a user has sent an image in chat, **When** they scroll through the conversation history, **Then** the previously sent image remains visible and correctly displayed
3. **Given** a user refreshes the chat page after sending images, **When** the page reloads, **Then** all previously sent images are still displayed correctly

---

### User Story 2 - Image Analysis and Code Generation (Priority: P1)

Users can upload an image with a text prompt in the chat, and the system successfully analyzes the image and generates code without the frontend hanging in a "generating" state.

**Why this priority**: This is equally critical as it's the core functionality of the application. The backend receives the image but fails to complete the processing pipeline, leaving users with an unusable interface.

**Independent Test**: Can be tested by uploading an image with a prompt, verifying the system completes analysis and returns generated code within expected timeframes (under 30 seconds for typical images).

**Acceptance Scenarios**:

1. **Given** a user uploads an image with a text prompt in chat, **When** they submit the request, **Then** the frontend shows a processing indicator and receives a response within reasonable time
2. **Given** the backend is analyzing an image, **When** the analysis completes, **Then** the frontend receives the generated code and displays it to the user
3. **Given** the backend encounters an error during image analysis, **When** the error occurs, **Then** the frontend receives an error message and exits the "generating" state with a clear error indication
4. **Given** a user uploads multiple images with prompts, **When** each request is submitted, **Then** each completes independently without blocking subsequent requests

---

### User Story 3 - Homepage Image Upload (Priority: P2)

Users can upload images from the homepage to generate code, similar to the upload functionality available in the chat interface.

**Why this priority**: This enhances user experience by providing multiple entry points to the image-to-code functionality, but is less critical than fixing the broken core features.

**Independent Test**: Can be tested by accessing the homepage, uploading an image through the homepage interface, and verifying it triggers the same code generation workflow as the chat interface.

**Acceptance Scenarios**:

1. **Given** a user is on the homepage, **When** they click the upload area, **Then** a file selection dialog opens allowing image selection
2. **Given** a user has selected an image on the homepage, **When** the image uploads successfully, **Then** a preview of the image is displayed
3. **Given** a user has uploaded an image on the homepage and optionally entered a prompt, **When** they submit the request, **Then** the system generates code based on the image
4. **Given** a user uploads an invalid file type on the homepage, **When** the validation occurs, **Then** a clear error message indicates acceptable file formats

---

### Edge Cases

- What happens when the uploaded image URL is inaccessible or malformed (causing broken image display)?
- How does the system handle network timeouts during image analysis (preventing frontend from hanging indefinitely)?
- What happens when the vision model API (dashscope.aliyuncs.com) is unavailable or returns errors?
- How does the system handle extremely large images that may timeout during analysis?
- What happens when a user uploads multiple images in rapid succession?
- How does the system handle concurrent image analysis requests from multiple users?
- What happens when the image URL path changes or expires after being sent in chat?
- How does the system handle images that fail to upload to COS (object storage)?

## Requirements

### Functional Requirements

- **FR-001**: System MUST display uploaded images correctly in chat message bubbles without broken image indicators
- **FR-002**: System MUST persist image URLs correctly so images remain viewable after page refresh
- **FR-003**: System MUST complete image analysis requests without leaving the frontend in an indefinite "generating" state
- **FR-004**: System MUST return either generated code or a clear error message to the frontend after image analysis
- **FR-005**: System MUST provide visual feedback to users during image upload and analysis (loading states, progress indicators)
- **FR-006**: System MUST handle image analysis timeouts gracefully with appropriate error messages
- **FR-007**: System MUST support image uploads from the homepage with the same functionality as chat interface
- **FR-008**: System MUST validate image file types and sizes before accepting uploads
- **FR-009**: System MUST generate publicly accessible URLs for uploaded images stored in COS
- **FR-010**: System MUST handle vision model API failures without crashing or hanging the user interface
- **FR-011**: System MUST log sufficient diagnostic information for troubleshooting image analysis failures
- **FR-012**: System MUST support concurrent image analysis requests from multiple users without interference

### Key Entities

- **Chat Message**: Represents a single message in a conversation, may contain text content, image URLs, and metadata about the sender and timestamp
- **Image Upload**: Represents an uploaded image file with attributes including file path, storage URL, upload timestamp, user ID, and analysis status
- **Image Analysis Result**: Contains the output from the vision model analysis, including extracted design elements, error information if analysis failed, and processing duration
- **Code Generation Request**: Links an image upload with user prompt text and tracks the status of code generation (pending, processing, completed, failed)

## Success Criteria

### Measurable Outcomes

- **SC-001**: 100% of uploaded images display correctly in chat messages without broken image indicators
- **SC-002**: Image analysis requests complete and return results (success or error) within 30 seconds for 95% of cases
- **SC-003**: Users can successfully upload images from both chat and homepage interfaces with identical functionality
- **SC-004**: Frontend never remains in "generating" state for more than 30 seconds without receiving a response
- **SC-005**: System successfully handles at least 10 concurrent image analysis requests without degradation
- **SC-006**: Error rates for image upload and analysis decrease to below 5% of all requests
- **SC-007**: Users receive clear, actionable error messages for all failure scenarios (invalid files, timeouts, API errors)

## Assumptions

- The existing COS (Tencent Cloud Object Storage) integration is functioning correctly for file uploads
- The vision model API endpoint (dashscope.aliyuncs.com) is the correct integration point and credentials are valid
- The chat interface already has image upload UI components that need fixing, not complete implementation from scratch
- The backend ImageAnalysisServiceImpl is receiving image upload requests but has issues in the processing pipeline
- Standard web image formats (PNG, JPG, JPEG, GIF, WebP) should be supported
- Reasonable image size limits are 10MB per file for web uploads
- The existing chat message data model can store image URL references
- Frontend and backend communicate via REST APIs with JSON responses
