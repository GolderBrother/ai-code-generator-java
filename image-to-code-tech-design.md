# 图片转代码功能技术方案

## 功能概述

实现图片生成代码应用的功能，支持用户上传多张图片，AI根据图片内容生成相应的网站代码。

## 前端功能（已实现）

### 1. 图片上传方式
- ✅ 方式一：点击输入框右下角的附件图标上传图片
- ✅ 方式二：支持 Ctrl+V / Command+V 粘贴图片

### 2. 图片管理
- ✅ 上传后在文本框左上角显示缩略图
- ✅ 点击缩略图可预览
- ✅ 鼠标hover显示删除按钮（X图标）
- ✅ 支持多张图片（最多5张）

### 3. 相关组件
- `ImageUploader.vue` - 图片上传组件
- `imageStore.ts` - 图片状态管理
- `AppChatPage.vue` - 对话页面（集成图片上传）

## 后端功能（需实现）

### 1. 当前状态

#### 已实现的功能
- ✅ 图片上传接口：`POST /app/upload/image`
- ✅ 图片删除接口：`DELETE /app/delete/image`
- ✅ 图片列表接口：`GET /app/images`
- ✅ 图片数据库存储（app_image表）
- ✅ 代码生成接口支持图片ID参数：`GET /app/chat/gen/code?imageIds=1,2,3`

#### 已有的服务
- `AppImageService` - 图片服务
- `AppImageServiceImpl` - 图片服务实现
- `AppService.chatToGenCodeWithImages()` - 支持图片的代码生成方法

### 2. 需要实现的功能

#### 2.1 配置视觉理解模型

**模型选择**：阿里云百炼 `qwen-vl-max-2025-08-13`（视觉理解大模型）

**配置位置**：`src/main/resources/application.yml`

**配置内容**：
```yaml
langchain4j:
  open-ai:
    # 视觉理解模型 - qwen-vl-max-2025-08-13，用于图片识别和理解
    vision-chat-model:
      base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
      api-key: sk-7a4041098c9b4ad3926e56807dfdb985
      model-name: qwen-vl-max-2025-08-13
      max-tokens: 4096
      temperature: 0.1
      log-requests: true
      log-responses: true
```

#### 2.2 创建视觉模型Bean配置

**文件**：`src/main/java/com/yupi/yuaicodemother/config/VisionModelConfig.java`

**功能**：
- 创建视觉理解模型的ChatLanguageModel Bean
- 支持图片URL输入
- 返回图片描述和分析结果

#### 2.3 实现图片分析服务

**文件**：`src/main/java/com/yupi/yuaicodemother/service/ImageAnalysisService.java`

**功能**：
- 接收图片ID列表
- 从数据库获取图片URL
- 调用qwen-vl-max-2025-08-13模型分析图片
- 返回图片描述和设计要素

**核心方法**：
```java
/**
 * 分析图片并生成描述
 * @param imageIds 图片ID列表
 * @return 图片分析结果（包含设计要素、布局、颜色等）
 */
String analyzeImages(List<Long> imageIds);
```

#### 2.4 集成到代码生成流程

**修改文件**：
- `AiCodeGeneratorService.java` - 添加支持图片的方法签名
- `AiCodeGeneratorFacade.java` - 在代码生成前先分析图片

**流程**：
1. 用户发送消息 + 图片ID列表
2. 后端调用ImageAnalysisService分析图片
3. 将图片分析结果添加到用户消息中
4. 调用代码生成模型生成代码

**示例提示词增强**：
```
用户需求：生成一个电商网站

[图片分析结果]
图片1：展示了一个现代化的电商首页，采用卡片式布局，主色调为蓝色和白色
- 顶部导航栏：包含Logo、搜索框、购物车图标
- 轮播图：3张产品宣传图
- 商品网格：4列布局，每个商品卡片包含图片、标题、价格、购买按钮
- 底部：包含公司信息、联系方式、社交媒体链接

图片2：展示了商品详情页
- 左侧：商品大图 + 缩略图
- 右侧：商品名称、价格、规格选择、数量选择、立即购买按钮
- 底部：商品详情、用户评价标签页

请根据以上图片设计生成相应的网站代码。
```

## 技术实现细节

### 1. 模型调用方式

使用LangChain4j的多模态支持：

```java
@Service
public class ImageAnalysisService {
    
    @Resource
    private ChatLanguageModel visionChatModel;
    
    @Resource
    private AppImageService appImageService;
    
    public String analyzeImages(List<Long> imageIds) {
        // 1. 获取图片信息
        List<AppImage> images = appImageService.getImagesByIds(imageIds);
        
        // 2. 构建多模态消息
        List<Content> contents = new ArrayList<>();
        contents.add(TextContent.from("请详细分析以下图片的设计要素，包括：布局结构、颜色方案、组件类型、交互元素等。"));
        
        for (AppImage image : images) {
            contents.add(ImageContent.from(image.getUrl()));
        }
        
        UserMessage userMessage = UserMessage.from(contents);
        
        // 3. 调用模型
        AiMessage response = visionChatModel.generate(userMessage).content();
        
        return response.text();
    }
}
```

### 2. 数据库表结构（已存在）

`app_image` 表：
- `id` - 图片ID
- `app_id` - 应用ID
- `url` - 图片URL（OSS地址）
- `description` - 图片描述
- `user_id` - 上传用户ID
- `create_time` - 创建时间
- `update_time` - 更新时间

### 3. API接口设计

#### 现有接口（已实现）
```
POST /app/upload/image
参数：
- file: MultipartFile - 图片文件
- appId: Long - 应用ID
- description: String - 图片描述（可选）

返回：ImageUploadVO
{
  "id": 1,
  "url": "https://...",
  "description": "..."
}
```

#### 代码生成接口（已支持图片）
```
GET /app/chat/gen/code
参数：
- appId: Long - 应用ID
- message: String - 用户消息
- imageIds: String - 图片ID列表，逗号分隔（可选）

返回：SSE流式响应
```

## 实现步骤

### 第一步：配置视觉模型
1. 在 `application.yml` 中添加 `qwen-vl-max-2025-08-13` 配置
2. 创建 `VisionModelConfig.java` 配置类
3. 注册 `visionChatModel` Bean

### 第二步：实现图片分析服务
1. 创建 `ImageAnalysisService` 接口
2. 创建 `ImageAnalysisServiceImpl` 实现类
3. 实现 `analyzeImages()` 方法

### 第三步：集成到代码生成流程
1. 修改 `AppServiceImpl.chatToGenCodeWithImages()` 方法
2. 在生成代码前调用图片分析服务
3. 将分析结果添加到提示词中

### 第四步：测试验证
1. 上传测试图片
2. 发送代码生成请求（带图片ID）
3. 验证图片分析结果
4. 验证生成的代码是否符合图片设计

## 注意事项

1. **图片URL格式**：确保图片URL可公网访问，qwen-vl-max-2025-08-13需要下载图片
2. **模型限制**：qwen-vl-max-2025-08-13单次最多支持10张图片
3. **Token消耗**：图片分析会消耗较多Token，需要合理控制
4. **错误处理**：图片分析失败时，应降级为纯文本模式
5. **性能优化**：可以缓存图片分析结果，避免重复分析

## 预期效果

用户上传设计图后：
1. AI能识别图片中的UI元素和布局
2. 生成的代码能还原图片中的设计
3. 支持多张图片组合分析（如首页+详情页）
4. 提升代码生成的准确性和用户体验
