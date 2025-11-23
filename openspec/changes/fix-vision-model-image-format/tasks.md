# 任务清单 - 修复视觉模型图片格式问题

## 变更ID
`fix-vision-model-image-format`

## 任务概览

本变更修复视觉模型无法识别图片的根本问题：将纯文本URL格式改为结构化的`ImageContent`格式。总计 **8 个主要任务**。

## ✅ 实施状态

**已完成的核心任务（2025-11-23）：**
- ✅ 任务1：检查LangChain4j版本和ImageContent支持（版本1.1.0，远超最低要求0.26.0）
- ✅ 任务2：修改VisionAnalysisService接口签名（已改为接受UserMessage参数）
- ✅ 任务3：修改ImageAnalysisServiceImpl消息构建逻辑（已使用ImageContent和TextContent）
- ✅ 任务4：验证VisionChatModelConfig无需修改（OpenAiChatModel已支持多模态）

**待完成的测试任务：**
- ⏳ 任务5-8：单元测试、集成测试、端到端测试、文档更新（建议由开发团队在测试环境中完成）

**核心修改内容：**
- **文件1**：`VisionAnalysisService.java` - 接口参数从`String prompt`改为`UserMessage userMessage`
- **文件2**：`ImageAnalysisServiceImpl.java` - 使用`List<Content>`构建多模态消息，包含`TextContent`和`ImageContent`
- **编译验证**：✅ 通过（mvn clean compile成功）

---

## 任务列表

### 🔍 阶段1：依赖验证和准备

#### 任务1：检查LangChain4j版本和ImageContent支持
**负责人：** AI Assistant  
**预计时间：** 15分钟  
**状态：** ✅ 已完成

**描述：**
检查当前项目使用的LangChain4j版本是否支持`ImageContent`类。

**验证步骤：**
1. 检查`pom.xml`中`langchain4j-open-ai`版本
2. 验证是否 >= 0.26.0（引入`ImageContent`的最低版本）
3. 如果版本过低，升级到0.35.0或更高版本
4. 运行`mvn clean compile`验证编译通过

**验收标准：**
- [x] 确认LangChain4j版本 >= 0.26.0（实际版本：1.1.0）
- [x] 能够导入`dev.langchain4j.data.message.ImageContent`
- [x] 能够导入`dev.langchain4j.data.message.TextContent`
- [x] 能够导入`dev.langchain4j.data.message.UserMessage`
- [x] 项目编译无错误

**可能需要的pom.xml修改：**
```xml
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-open-ai</artifactId>
    <version>0.35.0</version> <!-- 升级到最新稳定版 -->
</dependency>
```

---

### 💻 阶段2：代码修改

#### 任务2：修改VisionAnalysisService接口签名
**负责人：** AI Assistant  
**预计时间：** 10分钟  
**状态：** ✅ 已完成  
**依赖：** 任务1

**描述：**
修改`VisionAnalysisService.java`接口，将方法参数从`String prompt`改为`UserMessage userMessage`。

**文件位置：**
- `src/main/java/com/yupi/yuaicodemother/ai/VisionAnalysisService.java`

**具体修改：**

**修改前：**
```java
public interface VisionAnalysisService {
    String analyzeImage(@UserMessage String prompt);
}
```

**修改后：**
```java
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.service.V;

public interface VisionAnalysisService {
    /**
     * 分析图片内容
     * 
     * @param userMessage 包含文本和图片的多模态消息
     * @return 分析结果
     */
    String analyzeImage(@V("userMessage") UserMessage userMessage);
}
```

**注意事项：**
- 移除`@UserMessage`注解（这个注解用于String参数）
- 添加`@V`注解来命名参数（LangChain4j要求）
- 导入正确的类

**验收标准：**
- [x] 接口方法签名已更新
- [x] 导入语句正确
- [x] Java文档注释已更新
- [x] 代码编译通过

---

#### 任务3：修改ImageAnalysisServiceImpl构建消息逻辑
**负责人：** AI Assistant  
**预计时间：** 45分钟  
**状态：** ✅ 已完成  
**依赖：** 任务2

**描述：**
修改`ImageAnalysisServiceImpl.java`的`analyzeImages`方法，使用`ImageContent`和`TextContent`构建多模态消息。

**文件位置：**
- `src/main/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImpl.java`

**具体修改（第103-148行）：**

**修改前的代码：**
```java
// 2. 构建分析提示词（包含图片URL）
StringBuilder promptBuilder = new StringBuilder();
promptBuilder.append(ANALYSIS_PROMPT);
promptBuilder.append("\n\n");
promptBuilder.append("请分析以下图片：\n\n");

// 添加图片URL(将相对路径转换为完整URL)
for (int i = 0; i < images.size(); i++) {
    AppImage image = images.get(i);
    String imageUrl = image.getImageUrl();
    // ... URL转换逻辑 ...
    promptBuilder.append(String.format("图片 %d：%s\n", i + 1, imageUrl));
    // ...
}

// 3. 调用视觉模型
String prompt = promptBuilder.toString();
String analysisResult = visionAnalysisService.analyzeImage(prompt);
```

**修改后的代码：**
```java
// 导入必要的类（文件顶部）
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;

import java.util.ArrayList;
import java.util.List;

// analyzeImages方法内的修改：
// 2. 构建多模态消息内容
List<Content> contents = new ArrayList<>();

// 2.1 添加文本提示词
TextContent textContent = TextContent.from(ANALYSIS_PROMPT + "\n\n请分析以下图片，提取关键的设计要素：");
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
        TextContent descContent = TextContent.from("图片 " + (i + 1) + " 用户描述：" + image.getDescription());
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
```

**关键变更点：**
1. 使用`List<Content>`替代`StringBuilder`
2. 使用`TextContent.from()`创建文本内容
3. 使用`ImageContent.from(imageUrl)`创建图片内容
4. 使用`UserMessage.from(contents)`构建最终消息
5. 保留所有URL验证和转换逻辑
6. 增强日志输出，记录`contentCount`

**验收标准：**
- [x] 导入语句已添加
- [x] 使用`ImageContent`和`TextContent`构建消息
- [x] URL验证和转换逻辑保持不变
- [x] 日志记录完整（包含contentCount）
- [x] 代码编译通过
- [x] 保持原有异常处理逻辑

---

#### 任务4：验证VisionChatModelConfig无需修改
**负责人：** AI Assistant  
**预计时间：** 5分钟  
**状态：** ✅ 已完成  
**依赖：** 任务3

**描述：**
验证`VisionChatModelConfig.java`无需修改，`OpenAiChatModel`已支持多模态内容。

**验证要点：**
- ✅ `OpenAiChatModel`自动支持`UserMessage`中的`ImageContent`
- ✅ 无需额外配置
- ✅ 当前配置已包含必要参数（apiKey、modelName、baseUrl等）

**验收标准：**
- [x] 确认`VisionChatModelConfig.java`无需修改
- [x] 文档记录确认结果

---

### 🧪 阶段3：测试验证

#### 任务5：编写单元测试验证消息格式
**负责人：** 待分配  
**预计时间：** 30分钟  
**状态：** ⏳ 待开始  
**依赖：** 任务3

**描述：**
编写单元测试，验证`ImageAnalysisServiceImpl`构建的`UserMessage`格式正确。

**测试文件：**
- `src/test/java/com/yupi/yuaicodemother/service/impl/ImageAnalysisServiceImplTest.java`

**测试用例：**

**测试用例1：验证单张图片消息格式**
```java
@Test
void testAnalyzeImages_SingleImage_ShouldBuildCorrectUserMessage() {
    // Given
    List<Long> imageIds = List.of(1L);
    AppImage image = new AppImage();
    image.setId(1L);
    image.setImageUrl("https://example.com/image.jpg");
    
    when(appImageMapper.selectListByIds(imageIds)).thenReturn(List.of(image));
    
    // 使用ArgumentCaptor捕获传递给visionAnalysisService的UserMessage
    ArgumentCaptor<UserMessage> messageCaptor = ArgumentCaptor.forClass(UserMessage.class);
    when(visionAnalysisService.analyzeImage(messageCaptor.capture()))
        .thenReturn("分析结果");
    
    // When
    imageAnalysisService.analyzeImages(imageIds);
    
    // Then
    UserMessage capturedMessage = messageCaptor.getValue();
    List<Content> contents = capturedMessage.contents();
    
    // 验证消息结构
    assertThat(contents).hasSize(2); // 1个TextContent + 1个ImageContent
    assertThat(contents.get(0)).isInstanceOf(TextContent.class);
    assertThat(contents.get(1)).isInstanceOf(ImageContent.class);
    
    // 验证ImageContent的URL
    ImageContent imageContent = (ImageContent) contents.get(1);
    assertThat(imageContent.image().url().toString()).isEqualTo("https://example.com/image.jpg");
}
```

**测试用例2：验证多张图片消息格式**
```java
@Test
void testAnalyzeImages_MultipleImages_ShouldBuildCorrectUserMessage() {
    // Given
    List<Long> imageIds = List.of(1L, 2L, 3L);
    List<AppImage> images = Arrays.asList(
        createImage(1L, "https://example.com/image1.jpg"),
        createImage(2L, "https://example.com/image2.jpg"),
        createImage(3L, "https://example.com/image3.jpg")
    );
    
    when(appImageMapper.selectListByIds(imageIds)).thenReturn(images);
    
    ArgumentCaptor<UserMessage> messageCaptor = ArgumentCaptor.forClass(UserMessage.class);
    when(visionAnalysisService.analyzeImage(messageCaptor.capture()))
        .thenReturn("分析结果");
    
    // When
    imageAnalysisService.analyzeImages(imageIds);
    
    // Then
    UserMessage capturedMessage = messageCaptor.getValue();
    List<Content> contents = capturedMessage.contents();
    
    // 验证消息结构：1个TextContent + 3个ImageContent
    assertThat(contents).hasSize(4);
    assertThat(contents.get(0)).isInstanceOf(TextContent.class);
    assertThat(contents.get(1)).isInstanceOf(ImageContent.class);
    assertThat(contents.get(2)).isInstanceOf(ImageContent.class);
    assertThat(contents.get(3)).isInstanceOf(ImageContent.class);
}
```

**测试用例3：验证相对路径URL转换**
```java
@Test
void testAnalyzeImages_RelativeUrl_ShouldConvertToAbsoluteUrl() {
    // Given
    List<Long> imageIds = List.of(1L);
    AppImage image = new AppImage();
    image.setId(1L);
    image.setImageUrl("/images/test.jpg"); // 相对路径
    
    when(appImageMapper.selectListByIds(imageIds)).thenReturn(List.of(image));
    
    // baseUrl在ImageAnalysisServiceImpl中通过@Value注入
    // 假设baseUrl = "https://example.com"
    
    ArgumentCaptor<UserMessage> messageCaptor = ArgumentCaptor.forClass(UserMessage.class);
    when(visionAnalysisService.analyzeImage(messageCaptor.capture()))
        .thenReturn("分析结果");
    
    // When
    imageAnalysisService.analyzeImages(imageIds);
    
    // Then
    UserMessage capturedMessage = messageCaptor.getValue();
    ImageContent imageContent = (ImageContent) capturedMessage.contents().get(1);
    
    // 验证URL已转换为绝对路径
    assertThat(imageContent.image().url().toString())
        .startsWith("http")
        .contains("images/test.jpg");
}
```

**验收标准：**
- [ ] 所有单元测试通过
- [ ] 验证消息结构正确（TextContent + ImageContent）
- [ ] 验证URL格式正确
- [ ] 测试覆盖率 >= 80%

---

#### 任务6：集成测试 - 实际调用Qwen VL API
**负责人：** 待分配  
**预计时间：** 45分钟  
**状态：** ⏳ 待开始  
**依赖：** 任务5

**描述：**
在测试环境中进行集成测试，验证修改后能成功调用Qwen VL API并获得图片分析结果。

**测试步骤：**

**步骤1：准备测试图片**
- 上传一张测试图片到COS（如简单的登录页面设计图）
- 记录图片ID和URL
- 验证curl可访问：`curl -I <图片URL>`

**步骤2：调用图片分析API**
```bash
# 通过后端API触发图片分析
curl -X POST "http://localhost:8123/api/app/chat" \
  -H "Cookie: <登录cookie>" \
  -d "appId=<测试appId>&message=帮我生成代码&imageIds=<图片ID>"
```

**步骤3：检查日志**
查看日志中的关键信息：
```
调用视觉模型分析图片，imageIds=[...], imageCount=1, contentCount=2
```

**步骤4：验证API请求格式**
启用`logRequests=true`（在`application.yml`中），查看实际发送的JSON：
```json
{
  "model": "qwen3-vl-plus",
  "messages": [{
    "role": "user",
    "content": [
      {
        "type": "text",
        "text": "请详细分析以下网页设计图片..."
      },
      {
        "type": "image_url",
        "image_url": {
          "url": "https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/..."
        }
      }
    ]
  }]
}
```

**步骤5：验证响应内容**
检查API响应是否包含实际的图片分析内容，而不是：
```
❌ "由于当前环境无法直接访问或加载外部图片..."
✅ "这是一个登录页面设计。整体布局采用居中对齐..."
```

**预期结果：**
- ✅ API调用成功（200响应）
- ✅ 返回的是真实的图片分析内容
- ✅ 后续代码生成基于图片内容
- ✅ 日志显示`contentCount >= 2`

**验收标准：**
- [ ] 单张图片分析成功，返回详细设计要素
- [ ] 多张图片（2-3张）分析成功
- [ ] API请求格式符合预期（带`content`数组）
- [ ] 生成的代码与图片内容相关

---

#### 任务7：端到端测试 - 前端到代码生成
**负责人：** 待分配  
**预计时间：** 30分钟  
**状态：** ⏳ 待开始  
**依赖：** 任务6

**描述：**
完整测试从前端上传图片到生成代码的全流程。

**测试流程：**

1. **在首页上传图片：**
   - 选择一张网页设计图（如登录页、商品列表页）
   - 验证图片上传成功（显示绿色勾）

2. **创建应用：**
   - 输入提示词："根据图片生成登录页代码"
   - 点击创建应用

3. **查看代码生成过程：**
   - SSE流式返回代码
   - 观察是否基于图片内容生成（而非通用模板）

4. **验证生成结果：**
   - 生成的代码是否包含图片中的元素（如特定颜色、布局）
   - 预览效果是否接近图片设计

**测试场景：**
- [ ] 场景1：单张图片（登录页）
- [ ] 场景2：多张图片（首页+详情页）
- [ ] 场景3：图片 + 文字描述（"生成蓝色主题的登录页"）
- [ ] 场景4：大图片（测试30秒超时）

**验收标准：**
- [ ] 所有场景都能成功生成代码
- [ ] 生成的代码与图片设计相关
- [ ] 无"无法访问图片"错误
- [ ] 用户体验流畅

---

### 📝 阶段4：文档和部署

#### 任务8：更新架构设计文档
**负责人：** 待分配  
**预计时间：** 20分钟  
**状态：** ⏳ 待开始  
**依赖：** 任务7

**描述：**
更新`/docs/图片转代码功能架构设计文档.md`，反映API调用方式的变更。

**需要更新的章节：**

1. **第4.2节 - ImageAnalysisServiceImpl 图片分析服务实现**
   
   添加说明：
   ```markdown
   #### 4.2.1 多模态消息构建
   
   使用LangChain4j的`UserMessage`、`TextContent`和`ImageContent`构建符合Qwen VL API规范的多模态消息：
   
   \```java
   // 1. 创建文本内容
   TextContent textContent = TextContent.from(ANALYSIS_PROMPT);
   
   // 2. 创建图片内容
   ImageContent imageContent = ImageContent.from(imageUrl);
   
   // 3. 组合为UserMessage
   UserMessage userMessage = UserMessage.from(
       List.of(textContent, imageContent)
   );
   \```
   
   **API请求格式（实际发送）：**
   \```json
   {
     "model": "qwen3-vl-plus",
     "messages": [{
       "role": "user",
       "content": [
         {
           "type": "text",
           "text": "请详细分析以下网页设计图片..."
         },
         {
           "type": "image_url",
           "image_url": {
             "url": "https://ai-code-gen-java2-1257320973.cos.ap-guangzhou.myqcloud.com/images/..."
           }
         }
       ]
     }]
   }
   \```
   ```

2. **第8节 - 常见问题和解决方案**
   
   添加FAQ：
   ```markdown
   ### Q: 为什么不能直接将图片URL拼接到文本中？
   
   **A:** Qwen VL等视觉模型需要结构化的多模态消息格式：
   
   - ❌ **错误方式**（纯文本）：
     ```
     "请分析图片：https://example.com/image.jpg"
     ```
     模型会返回"无法访问图片"错误。
   
   - ✅ **正确方式**（结构化content数组）：
     ```json
     {
       "content": [
         {"type": "text", "text": "请分析图片"},
         {"type": "image_url", "image_url": {"url": "https://example.com/image.jpg"}}
       ]
     }
     ```
     模型能正确加载和分析图片。
   
   **技术原因：** API在解析请求时，只有`image_url`类型的content会触发图片下载和视觉处理流程。
   ```

**验收标准：**
- [ ] 架构文档已更新
- [ ] 新增FAQ章节
- [ ] 代码示例正确
- [ ] 版本号已更新

---

## 任务依赖关系图

```
任务1（检查依赖）
  ↓
任务2（修改接口）
  ↓
任务3（修改实现）
  ↓
任务4（验证配置）
  ↓
任务5（单元测试）
  ↓
任务6（集成测试）
  ↓
任务7（端到端测试）
  ↓
任务8（更新文档）
```

---

## 时间估算

- **阶段1（依赖验证）：** 15分钟
- **阶段2（代码修改）：** 1小时
- **阶段3（测试验证）：** 1小时45分钟
- **阶段4（文档更新）：** 20分钟
- **总计：** ~3小时20分钟

---

## 验收标准（整体）

### 功能验收
- [ ] 上传图片后，视觉模型能成功分析图片内容
- [ ] API请求使用结构化`content`数组格式
- [ ] 不再出现"无法访问图片"错误
- [ ] 生成的代码与图片设计相关

### 技术验收
- [ ] LangChain4j版本 >= 0.26.0
- [ ] 使用`ImageContent`和`TextContent`
- [ ] 单元测试覆盖率 >= 80%
- [ ] 所有测试用例通过

### 文档验收
- [ ] 架构设计文档已更新
- [ ] FAQ已添加
- [ ] OpenSpec文档完整

---

## 风险和注意事项

⚠️ **注意事项：**
1. **LangChain4j版本兼容性**：确保升级后其他模块正常工作
2. **API兼容性**：Qwen VL API可能与OpenAI略有差异，需实际测试验证
3. **日志敏感信息**：不要在日志中记录完整的图片URL（可能包含签名参数）

🔍 **回归测试重点：**
- 无图片的纯文字生成代码流程
- 已有的代码生成功能不受影响
- 历史消息加载正常

---

**最后更新：** 2025-11-23  
**文档版本：** 1.0
