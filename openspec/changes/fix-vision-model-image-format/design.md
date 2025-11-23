# 设计文档 - 修复视觉模型图片格式问题

## 变更ID
`fix-vision-model-image-format`

## 设计概述

本设计文档详细说明如何修复视觉模型无法识别图片的根本问题：从纯文本URL格式改为符合OpenAI/Qwen VL API规范的结构化多模态消息格式（`ImageContent`）。

---

## 1. 问题根因分析

### 1.1 技术栈概述

```
前端上传图片 → 腾讯云COS → 数据库记录URL → 图片分析服务 → Qwen VL API
                     ↓                              ↓
            Content-Disposition: inline    错误：纯文本URL格式
                                                   ↓
                                          模型无法加载图片
```

### 1.2 当前实现的错误

**错误点1：ImageAnalysisServiceImpl构建纯文本prompt**

```java
// src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java:133
StringBuilder promptBuilder = new StringBuilder();
promptBuilder.append(ANALYSIS_PROMPT);
promptBuilder.append("\n\n请分析以下图片：\n\n");

for (AppImage image : images) {
    String imageUrl = image.getImageUrl();
    // 错误：将URL作为纯文本拼接
    promptBuilder.append(String.format("图片 %d：%s\n", i + 1, imageUrl));
}

String prompt = promptBuilder.toString();
// 发送纯文本字符串
String analysisResult = visionAnalysisService.analyzeImage(prompt);
```

**错误点2：VisionAnalysisService接口使用String参数**

```java
// src/main/java/com/yupi/yuaicodemother/ai/VisionAnalysisService.java:19
public interface VisionAnalysisService {
    String analyzeImage(@UserMessage String prompt);  // ❌ String类型
}
```

**实际发送的API请求（错误格式）：**

```json
{
  "model": "qwen3-vl-plus",
  "messages": [{
    "role": "user",
    "content": "请详细分析以下网页设计图片...\n\n请分析以下图片：\n\n图片 1：https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/350013976714928128/1c03df37-986a-4685-89b3-97a7ed37de0e.png\n"
  }]
}
```

**问题：**
- `content`字段是一个字符串，而非结构化数组
- Qwen VL API无法识别纯文本中的URL并加载图片
- 模型返回"无法访问图片"错误

### 1.3 为什么Content-Disposition无关

用户设置了`Content-Disposition: inline`，curl能正常访问：

```bash
$ curl -I https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/...
HTTP/1.1 200 OK
Content-Disposition: inline  # ✅ 已设置
```

但这**不能解决问题**，因为：
- `Content-Disposition` 是HTTP响应头，影响浏览器如何处理文件（预览vs下载）
- Qwen VL API的问题在于**请求格式不正确**，而非HTTP响应
- 即使图片URL可访问，API也不会加载，因为它期待`image_url`类型的content

**类比：**
```html
<!-- 错误：URL在alt属性中 -->
<img alt="https://example.com/image.jpg" />  ❌ 不显示图片

<!-- 正确：URL在src属性中 -->
<img src="https://example.com/image.jpg" />  ✅ 显示图片
```

---

## 2. 正确的API格式规范

### 2.1 OpenAI Vision API标准

根据[OpenAI Vision API文档](https://platform.openai.com/docs/guides/vision)，多模态消息格式为：

```json
{
  "model": "gpt-4-vision-preview",
  "messages": [{
    "role": "user",
    "content": [
      {
        "type": "text",
        "text": "What's in this image?"
      },
      {
        "type": "image_url",
        "image_url": {
          "url": "https://example.com/image.jpg"
        }
      }
    ]
  }]
}
```

**关键要素：**
1. `content`是**数组**，不是字符串
2. 每个元素有`type`字段（`text` 或 `image_url`）
3. `image_url`类型包含嵌套的`image_url`对象，其中有`url`字段

### 2.2 Qwen VL API兼容性

Qwen VL通过`/compatible-mode/v1/chat/completions`端点兼容OpenAI格式：

```json
POST https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions
{
  "model": "qwen3-vl-plus",
  "messages": [{
    "role": "user",
    "content": [
      {"type": "text", "text": "请分析这张图片"},
      {"type": "image_url", "image_url": {"url": "https://..."}}
    ]
  }]
}
```

**验证点：**
- ✅ 支持OpenAI格式的`content`数组
- ✅ 支持`image_url`类型
- ✅ 自动下载并处理外部URL图片

### 2.3 LangChain4j的支持

LangChain4j从0.26.0版本开始支持多模态消息：

```java
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;

// 构建多模态消息
TextContent text = TextContent.from("请分析这张图片");
ImageContent image = ImageContent.from("https://example.com/image.jpg");

UserMessage message = UserMessage.from(text, image);
```

LangChain4j会将`UserMessage`序列化为正确的JSON格式。

---

## 3. 架构设计

### 3.1 修改前的架构

```
┌─────────────────────────────────────────────┐
│ ImageAnalysisServiceImpl                    │
├─────────────────────────────────────────────┤
│ 1. 从数据库获取图片URL                      │
│ 2. 构建StringBuilder                        │
│ 3. 拼接文本："图片1: https://..."           │
│ 4. 调用visionAnalysisService.analyzeImage() │
│    ↓ 参数类型: String                       │
└─────────────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────┐
│ VisionAnalysisService (接口)                │
├─────────────────────────────────────────────┤
│ String analyzeImage(@UserMessage String);   │
│    ↓ LangChain4j将String包装为简单消息     │
└─────────────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────┐
│ OpenAiChatModel                             │
├─────────────────────────────────────────────┤
│ 发送JSON：                                   │
│ {                                           │
│   "content": "文本包含URL"  ❌               │
│ }                                           │
└─────────────────────────────────────────────┘
                  ↓
        Qwen VL API (无法识别)
```

### 3.2 修改后的架构

```
┌─────────────────────────────────────────────┐
│ ImageAnalysisServiceImpl                    │
├─────────────────────────────────────────────┤
│ 1. 从数据库获取图片URL                      │
│ 2. 创建List<Content>                        │
│ 3. 添加TextContent.from(PROMPT)            │
│ 4. 添加ImageContent.from(imageUrl)         │
│ 5. 构建UserMessage.from(contents)          │
│ 6. 调用visionAnalysisService.analyzeImage() │
│    ↓ 参数类型: UserMessage ✅               │
└─────────────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────┐
│ VisionAnalysisService (接口)                │
├─────────────────────────────────────────────┤
│ String analyzeImage(@V UserMessage);        │
│    ↓ 接收结构化消息                        │
└─────────────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────────┐
│ OpenAiChatModel                             │
├─────────────────────────────────────────────┤
│ 序列化为JSON：                               │
│ {                                           │
│   "content": [                              │
│     {"type": "text", "text": "..."},       │
│     {"type": "image_url", "image_url": {}} │
│   ]                                         │
│ }  ✅                                        │
└─────────────────────────────────────────────┘
                  ↓
        Qwen VL API (成功加载图片)
                  ↓
            返回图片分析结果
```

---

## 4. 详细设计

### 4.1 VisionAnalysisService接口修改

**文件：** `src/main/java/com/yupi/yuaicodemother/ai/VisionAnalysisService.java`

**修改前：**
```java
package com.yupi.yuaicodemother.ai;

import dev.langchain4j.service.UserMessage;

public interface VisionAnalysisService {
    /**
     * 分析图片内容
     * 
     * @param prompt 分析提示词（包含图片URL）
     * @return 分析结果
     */
    String analyzeImage(@UserMessage String prompt);
}
```

**修改后：**
```java
package com.yupi.yuaicodemother.ai;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.service.V;

/**
 * 视觉分析AI服务
 * 用于调用视觉理解模型分析图片
 * 
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
public interface VisionAnalysisService {

    /**
     * 分析图片内容
     * 
     * @param userMessage 包含文本提示词和图片URL的多模态消息
     * @return 分析结果
     */
    String analyzeImage(@V("userMessage") UserMessage userMessage);
}
```

**关键变更：**
1. 移除`@UserMessage`注解（仅用于String参数）
2. 添加`@V("userMessage")`注解（用于命名参数）
3. 参数类型从`String`改为`UserMessage`
4. 更新JavaDoc注释

### 4.2 ImageAnalysisServiceImpl实现修改

**文件：** `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`

**修改前的代码结构（第103-148行）：**
```java
try {
    // 1. 获取图片信息
    List<AppImage> images = appImageMapper.selectListByIds(imageIds);
    
    // 2. 构建分析提示词（包含图片URL）
    StringBuilder promptBuilder = new StringBuilder();
    promptBuilder.append(ANALYSIS_PROMPT);
    promptBuilder.append("\n\n请分析以下图片：\n\n");
    
    // 添加图片URL(将相对路径转换为完整URL)
    for (int i = 0; i < images.size(); i++) {
        AppImage image = images.get(i);
        String imageUrl = image.getImageUrl();
        
        // URL验证和转换...
        
        promptBuilder.append(String.format("图片 %d：%s\n", i + 1, imageUrl));
    }
    
    // 3. 调用视觉模型
    String prompt = promptBuilder.toString();
    String analysisResult = visionAnalysisService.analyzeImage(prompt);
    
    return analysisResult;
}
```

**修改后的代码结构：**
```java
// 添加导入（文件顶部）
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import java.util.ArrayList;
import java.util.List;

// analyzeImages方法修改
try {
    // 1. 获取图片信息
    List<AppImage> images = appImageMapper.selectListByIds(imageIds);
    if (CollUtil.isEmpty(images)) {
        throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "未找到图片信息");
    }
    
    log.info("开始分析 {} 张图片", images.size());
    
    // 2. 构建多模态消息内容
    List<Content> contents = new ArrayList<>();
    
    // 2.1 添加文本提示词
    String textPrompt = ANALYSIS_PROMPT + "\n\n请分析以下图片，提取关键的设计要素：";
    TextContent textContent = TextContent.from(textPrompt);
    contents.add(textContent);
    
    // 2.2 添加图片内容
    for (int i = 0; i < images.size(); i++) {
        AppImage image = images.get(i);
        String imageUrl = image.getImageUrl();
        
        // URL验证和转换（保持原有逻辑）
        if (StrUtil.isBlank(imageUrl)) {
            throw ImageProcessingException.invalidUrl("图片URL为空");
        }
        
        // 如果是相对路径，转换为完整URL
        if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
            String relativePath = imageUrl.startsWith("/") ? imageUrl.substring(1) : imageUrl;
            imageUrl = baseUrl + "/" + relativePath;
            log.info("相对路径已转换为完整URL: {} -> {}", image.getImageUrl(), imageUrl);
        }
        
        // 最终URL验证
        if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
            log.error("URL转换后仍不是有效的HTTP/HTTPS地址: {}", imageUrl);
            throw ImageProcessingException.invalidUrl("图片URL必须是完整的HTTP/HTTPS地址: " + imageUrl);
        }
        
        // 添加图片内容（关键修改）
        ImageContent imageContent = ImageContent.from(imageUrl);
        contents.add(imageContent);
        
        log.info("添加图片 {} 到多模态消息: {}", i + 1, imageUrl);
        
        // 如果有用户描述，作为额外的文本内容添加
        if (image.getDescription() != null && !image.getDescription().isEmpty()) {
            TextContent descContent = TextContent.from(
                String.format("图片 %d 用户描述：%s", i + 1, image.getDescription())
            );
            contents.add(descContent);
        }
    }
    
    // 2.3 构建UserMessage
    UserMessage userMessage = UserMessage.from(contents);
    
    // 3. 调用视觉模型
    log.info("调用视觉模型分析图片，imageIds={}, imageCount={}, contentCount={}", 
             imageIds, images.size(), contents.size());
    
    long startTime = System.currentTimeMillis();
    String analysisResult = visionAnalysisService.analyzeImage(userMessage);
    long duration = System.currentTimeMillis() - startTime;
    
    log.info("图片分析完成: imageIds={}, duration={}ms, resultLength={}", 
             imageIds, duration, analysisResult.length());
    
    return analysisResult;
    
} catch (ImageProcessingException e) {
    log.error("图片处理异常: imageIds={}, error={}", imageIds, e.getMessage());
    throw e;
}
```

**关键变更说明：**

1. **数据结构变更：**
   - 从`StringBuilder`改为`List<Content>`
   - 明确区分文本内容和图片内容

2. **内容构建方式：**
   - 使用`TextContent.from(text)`创建文本内容
   - 使用`ImageContent.from(url)`创建图片内容
   - 使用`UserMessage.from(contents)`组合为最终消息

3. **URL处理逻辑不变：**
   - 保留相对路径→绝对路径转换
   - 保留URL验证逻辑
   - 保留错误处理

4. **日志增强：**
   - 添加`contentCount`记录（便于调试）
   - 记录每张图片的添加过程

### 4.3 消息序列化流程

**LangChain4j内部处理流程：**

```java
// 1. 应用代码构建
UserMessage userMessage = UserMessage.from(
    TextContent.from("请分析图片"),
    ImageContent.from("https://example.com/image.jpg")
);

// 2. AiServices代理调用
visionAnalysisService.analyzeImage(userMessage);

// 3. LangChain4j内部序列化
OpenAiChatModel.generate(List.of(userMessage));

// 4. 转换为API请求体
{
  "model": "qwen3-vl-plus",
  "messages": [
    {
      "role": "user",
      "content": [
        {
          "type": "text",
          "text": "请分析图片"
        },
        {
          "type": "image_url",
          "image_url": {
            "url": "https://example.com/image.jpg"
          }
        }
      ]
    }
  ]
}

// 5. 发送HTTP POST请求
POST https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions
```

**验证点：**
- ✅ LangChain4j自动处理序列化
- ✅ 自动添加`type`字段
- ✅ 自动嵌套`image_url`对象

---

## 5. 数据流设计

### 5.1 完整的图片分析流程

```
┌─────────────┐
│ 前端上传图片 │
└──────┬──────┘
       ↓
┌──────────────────┐
│ AppImageService  │ 上传到COS，设置Content-Disposition: inline
└──────┬───────────┘
       ↓
┌──────────────────┐
│ 数据库（app_image）│ 存储图片URL和metadata
└──────┬───────────┘
       ↓
┌──────────────────────────────────────┐
│ ImageAnalysisService.analyzeImages() │
├──────────────────────────────────────┤
│ 1. 从数据库查询图片记录               │
│ 2. 转换URL为绝对路径                 │
│ 3. 构建List<Content>:               │
│    - TextContent (prompt)           │
│    - ImageContent (URL 1)           │
│    - ImageContent (URL 2)           │
│    - ...                            │
│ 4. 构建UserMessage                  │
│ 5. 调用VisionAnalysisService        │
└──────┬───────────────────────────────┘
       ↓
┌──────────────────────────────────────┐
│ VisionAnalysisService (LangChain4j)  │
├──────────────────────────────────────┤
│ AiServices代理，自动序列化消息        │
└──────┬───────────────────────────────┘
       ↓
┌──────────────────────────────────────┐
│ OpenAiChatModel                      │
├──────────────────────────────────────┤
│ 构造HTTP请求：                        │
│ {                                    │
│   "model": "qwen3-vl-plus",          │
│   "messages": [{                     │
│     "role": "user",                  │
│     "content": [                     │
│       {"type": "text", "text": "..."}, │
│       {"type": "image_url", ...}     │
│     ]                                │
│   }]                                 │
│ }                                    │
└──────┬───────────────────────────────┘
       ↓
┌──────────────────────────────────────┐
│ Qwen VL API                          │
├──────────────────────────────────────┤
│ 1. 解析content数组                   │
│ 2. 识别image_url类型                 │
│ 3. 下载图片：GET https://COS...      │
│ 4. 视觉模型处理图片                   │
│ 5. 生成分析结果                      │
└──────┬───────────────────────────────┘
       ↓
┌──────────────────┐
│ 返回分析结果（JSON）│
├──────────────────┤
│ {                │
│   "choices": [{  │
│     "message": { │
│       "content": "这是一个登录页面..." │
│     }            │
│   }]             │
│ }                │
└──────┬───────────┘
       ↓
┌──────────────────────────┐
│ ImageAnalysisService返回  │
│ String analysisResult    │
└──────┬───────────────────┘
       ↓
┌──────────────────────────┐
│ AppService.doChat()      │
│ 将分析结果添加到prompt    │
│ 调用代码生成模型          │
└──────────────────────────┘
```

### 5.2 错误场景处理

**场景1：图片URL无效**
```
ImageAnalysisServiceImpl
  ↓ 验证URL格式
  ↓ if (!url.startsWith("http"))
  ↓ 抛出 ImageProcessingException.invalidUrl()
  ↓
AppServiceImpl.doChat()
  ↓ catch (ImageProcessingException)
  ↓ throw e (传播到控制器)
  ↓
AppController
  ↓ SSE返回错误事件
  ↓
前端展示错误信息
```

**场景2：Qwen VL API超时**
```
visionAnalysisService.analyzeImage()
  ↓ OpenAiChatModel配置timeout=30s
  ↓ 30秒后抛出 TimeoutException
  ↓
ImageAnalysisServiceImpl
  ↓ Mono.timeout(Duration.ofSeconds(30))
  ↓ .onErrorResume(TimeoutException, e -> Mono.error(ImageProcessingException.analysisTimeout()))
  ↓
AppServiceImpl
  ↓ catch (ImageProcessingException)
  ↓ throw e
  ↓
SSE返回超时错误
```

**场景3：Qwen VL仍无法访问图片（极少数情况）**

可能原因：
- COS临时故障
- 网络问题
- API防火墙限制

处理方式：
```
Qwen VL API返回错误响应：
{
  "error": {
    "message": "Failed to fetch image from URL"
  }
}
  ↓
LangChain4j抛出异常
  ↓
ImageAnalysisServiceImpl catch (Exception e)
  ↓ throw ImageProcessingException.analysisFailed()
  ↓
返回错误给用户
```

---

## 6. 非功能性设计

### 6.1 性能优化

**图片URL验证性能：**
- 当前实现：字符串操作，O(1)时间复杂度
- 无性能影响

**消息构建性能：**
- `List<Content>`替代`StringBuilder`
- 多张图片场景（最多10张）：
  - 原实现：~10次字符串拼接
  - 新实现：~10次对象创建
  - 性能差异：<1ms，可忽略

**序列化性能：**
- LangChain4j使用Jackson序列化
- 已优化，无需额外处理

### 6.2 可靠性设计

**超时控制：**
```java
// 1. Reactor层面超时（ImageAnalysisServiceImpl）
Mono.fromCallable(() -> visionAnalysisService.analyzeImage(userMessage))
    .timeout(Duration.ofSeconds(30))
    
// 2. HTTP客户端层面超时（VisionChatModelConfig）
OpenAiChatModel.builder()
    .timeout(Duration.parse("PT30S"))
```

**双层超时保护：**
- 第1层：Reactor超时（AppServiceImpl）
- 第2层：HTTP客户端超时（OpenAiChatModel）
- 任一超时都会抛出异常，避免无限等待

**重试机制：**
- 当前不实现自动重试（避免浪费API配额）
- 用户可手动重试

### 6.3 可观测性设计

**日志记录点：**

1. **图片URL转换：**
   ```java
   log.info("相对路径已转换为完整URL: {} -> {}", oldUrl, newUrl);
   ```

2. **添加图片到消息：**
   ```java
   log.info("添加图片 {} 到多模态消息: {}", i + 1, imageUrl);
   ```

3. **调用视觉模型：**
   ```java
   log.info("调用视觉模型分析图片，imageIds={}, imageCount={}, contentCount={}", 
            imageIds, images.size(), contents.size());
   ```

4. **分析完成：**
   ```java
   log.info("图片分析完成: imageIds={}, duration={}ms, resultLength={}", 
            imageIds, duration, analysisResult.length());
   ```

**监控指标：**
- `image_analysis_success_count` - 成功次数
- `image_analysis_failure_count` - 失败次数
- `image_analysis_duration_ms` - 分析耗时
- `image_analysis_image_count` - 每次分析的图片数量

### 6.4 安全性设计

**敏感信息保护：**
```java
// ❌ 不要记录完整URL（可能包含签名参数）
log.info("Image URL: {}", imageUrl);  // 可能泄露签名

// ✅ 只记录路径部分
String path = imageUrl.substring(imageUrl.lastIndexOf("/") + 1);
log.info("Adding image: {}", path);
```

**URL验证：**
```java
// 验证URL协议
if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
    throw ImageProcessingException.invalidUrl("仅支持HTTP/HTTPS协议");
}

// 验证URL格式
try {
    new URL(imageUrl);  // 抛出MalformedURLException
} catch (MalformedURLException e) {
    throw ImageProcessingException.invalidUrl("URL格式无效");
}
```

---

## 7. 测试设计

### 7.1 单元测试

**测试类：** `ImageAnalysisServiceImplTest`

**测试1：验证单张图片消息结构**
```java
@Test
void testAnalyzeImages_SingleImage_BuildsCorrectUserMessage() {
    // Arrange
    Long imageId = 1L;
    AppImage image = createMockImage(imageId, "https://example.com/image.jpg");
    when(appImageMapper.selectListByIds(List.of(imageId)))
        .thenReturn(List.of(image));
    
    ArgumentCaptor<UserMessage> captor = ArgumentCaptor.forClass(UserMessage.class);
    when(visionAnalysisService.analyzeImage(captor.capture()))
        .thenReturn("分析结果");
    
    // Act
    imageAnalysisService.analyzeImages(List.of(imageId));
    
    // Assert
    UserMessage message = captor.getValue();
    List<Content> contents = message.contents();
    
    assertThat(contents).hasSize(2);  // TextContent + ImageContent
    assertThat(contents.get(0)).isInstanceOf(TextContent.class);
    assertThat(contents.get(1)).isInstanceOf(ImageContent.class);
    
    ImageContent imageContent = (ImageContent) contents.get(1);
    assertThat(imageContent.image().url().toString())
        .isEqualTo("https://example.com/image.jpg");
}
```

**测试2：验证多张图片消息结构**
```java
@Test
void testAnalyzeImages_MultipleImages_BuildsCorrectUserMessage() {
    // Arrange
    List<Long> imageIds = Arrays.asList(1L, 2L);
    List<AppImage> images = Arrays.asList(
        createMockImage(1L, "https://example.com/image1.jpg"),
        createMockImage(2L, "https://example.com/image2.jpg")
    );
    when(appImageMapper.selectListByIds(imageIds)).thenReturn(images);
    
    ArgumentCaptor<UserMessage> captor = ArgumentCaptor.forClass(UserMessage.class);
    when(visionAnalysisService.analyzeImage(captor.capture()))
        .thenReturn("分析结果");
    
    // Act
    imageAnalysisService.analyzeImages(imageIds);
    
    // Assert
    UserMessage message = captor.getValue();
    assertThat(message.contents()).hasSize(3);  // 1 TextContent + 2 ImageContent
}
```

**测试3：验证URL转换**
```java
@Test
void testAnalyzeImages_RelativeUrl_ConvertsToAbsolute() {
    // Arrange
    Long imageId = 1L;
    AppImage image = createMockImage(imageId, "/images/test.jpg");
    when(appImageMapper.selectListByIds(List.of(imageId)))
        .thenReturn(List.of(image));
    
    // baseUrl通过@Value注入，测试时使用@TestPropertySource设置
    // @TestPropertySource(properties = {"app.base-url=https://example.com"})
    
    ArgumentCaptor<UserMessage> captor = ArgumentCaptor.forClass(UserMessage.class);
    when(visionAnalysisService.analyzeImage(captor.capture()))
        .thenReturn("分析结果");
    
    // Act
    imageAnalysisService.analyzeImages(List.of(imageId));
    
    // Assert
    UserMessage message = captor.getValue();
    ImageContent imageContent = (ImageContent) message.contents().get(1);
    
    assertThat(imageContent.image().url().toString())
        .startsWith("https://")
        .contains("images/test.jpg");
}
```

### 7.2 集成测试

**测试场景：**

1. **真实API调用测试**（需要真实API key）
   ```java
   @Test
   @EnabledIf("hasRealApiKey")
   void testAnalyzeImages_RealAPI_Success() {
       // 使用真实图片URL测试
       List<Long> imageIds = List.of(realImageId);
       
       String result = imageAnalysisService.analyzeImages(imageIds);
       
       assertThat(result)
           .isNotEmpty()
           .doesNotContain("无法访问")
           .contains("布局", "颜色");  // 预期包含设计要素描述
   }
   ```

2. **超时场景测试**
   ```java
   @Test
   void testAnalyzeImages_Timeout_ThrowsException() {
       // Mock一个非常慢的响应
       when(visionAnalysisService.analyzeImage(any()))
           .thenAnswer(invocation -> {
               Thread.sleep(35000);  // 超过30秒
               return "结果";
           });
       
       assertThrows(ImageProcessingException.class, () -> {
           imageAnalysisService.analyzeImages(List.of(1L));
       });
   }
   ```

---

## 8. 部署设计

### 8.1 依赖升级策略

**步骤1：检查当前版本**
```bash
mvn dependency:tree | grep langchain4j
```

**步骤2：升级依赖（如需要）**
```xml
<!-- pom.xml -->
<properties>
    <langchain4j.version>0.35.0</langchain4j.version>
</properties>

<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-open-ai</artifactId>
    <version>${langchain4j.version}</version>
</dependency>
```

**步骤3：验证编译**
```bash
mvn clean compile
```

### 8.2 发布流程

**阶段1：本地验证**
1. 运行所有单元测试
2. 本地启动，手动测试图片分析
3. 检查日志，验证API请求格式

**阶段2：测试环境部署**
1. 部署到测试环境
2. 启用`logRequests=true`，查看实际API请求
3. 使用真实图片测试
4. 监控错误率

**阶段3：生产环境部署**
1. 灰度发布（10% → 50% → 100%）
2. 监控关键指标：
   - 图片分析成功率
   - 平均响应时间
   - 错误率
3. 准备回滚脚本

### 8.3 回滚方案

**快速回滚：**
```bash
# 回滚到上一个版本
git revert <commit-hash>
mvn clean package -DskipTests
# 重新部署
```

**临时修复（紧急情况）：**
恢复旧的String参数方式，但在日志中标记：
```java
// 临时：使用旧格式（待修复）
log.warn("使用降级方案：纯文本URL格式");
String prompt = "请分析图片：" + imageUrl;
```

---

## 9. 监控和日志

### 9.1 关键日志

**成功流程日志：**
```
INFO  ImageAnalysisServiceImpl - 开始分析 2 张图片
INFO  ImageAnalysisServiceImpl - 相对路径已转换为完整URL: /images/test.jpg -> https://example.com/images/test.jpg
INFO  ImageAnalysisServiceImpl - 添加图片 1 到多模态消息: https://example.com/images/test.jpg
INFO  ImageAnalysisServiceImpl - 添加图片 2 到多模态消息: https://example.com/images/test2.jpg
INFO  ImageAnalysisServiceImpl - 调用视觉模型分析图片，imageIds=[1, 2], imageCount=2, contentCount=3
INFO  ImageAnalysisServiceImpl - 图片分析完成: imageIds=[1, 2], duration=5234ms, resultLength=1024
```

**错误流程日志：**
```
ERROR ImageAnalysisServiceImpl - URL转换后仍不是有效的HTTP/HTTPS地址: file:///local/image.jpg
ERROR ImageAnalysisServiceImpl - 图片处理异常: imageIds=[1], error=图片URL必须是完整的HTTP/HTTPS地址
```

### 9.2 监控指标

**成功率监控：**
```java
// 在ImageAnalysisServiceImpl中添加
@Autowired
private MeterRegistry meterRegistry;

public String analyzeImages(List<Long> imageIds) {
    try {
        // ... 分析逻辑 ...
        meterRegistry.counter("image_analysis_success").increment();
        return result;
    } catch (Exception e) {
        meterRegistry.counter("image_analysis_failure").increment();
        throw e;
    }
}
```

**响应时间监控：**
```java
Timer.Sample sample = Timer.start(meterRegistry);
String result = visionAnalysisService.analyzeImage(userMessage);
sample.stop(meterRegistry.timer("image_analysis_duration"));
```

---

## 10. FAQ

### Q1: 为什么不直接使用Base64编码图片？

**A:** 
- ❌ **极大增加请求体积**：一张2MB图片编码后约2.7MB
- ❌ **增加网络传输时间**
- ❌ **可能超过API请求大小限制**
- ✅ **URL方式更高效**：Qwen VL直接从URL下载，无需经过我们的服务器

### Q2: 如果Qwen VL仍然无法访问图片怎么办？

**A:** 检查以下可能原因：
1. **COS配置问题：** 确认bucket权限为公开读
2. **防火墙限制：** Qwen VL服务器可能无法访问某些IP段
3. **图片格式问题：** 确认是常见格式（JPEG、PNG、WebP）
4. **图片大小：** 确认不超过10MB
5. **URL签名：** 如果使用签名URL，确认未过期

**解决方案：**
- 添加更详细的错误日志
- 在COS控制台查看访问日志
- 考虑使用CDN加速

### Q3: 为什么需要@V注解？

**A:** LangChain4j在序列化`UserMessage`参数时需要知道参数名称。`@V("userMessage")`显式指定参数名，避免因Java编译器优化导致参数名丢失。

### Q4: 如何验证API请求格式是否正确？

**A:** 在`application.yml`中启用请求日志：
```yaml
langchain4j:
  open-ai:
    vision-chat-model:
      log-requests: true
      log-responses: true
```

然后查看日志，应该看到：
```json
{
  "content": [
    {"type": "text", "text": "..."},
    {"type": "image_url", "image_url": {"url": "..."}}
  ]
}
```

---

**最后更新：** 2025-11-23  
**文档版本：** 1.0  
**作者：** AI Assistant
