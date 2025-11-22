# 图片转代码功能实现说明

## 功能概述

本功能实现了用户上传图片并基于图片内容生成网站代码的能力，支持多种上传方式和图片管理功能。

## 技术架构

### 前端架构
- **图片上传组件**: `ImageUploader.vue` - 支持点击上传和 Ctrl+V 粘贴
- **图片状态管理**: `imageStore.ts` - 使用 Pinia 管理图片状态
- **聊天页面集成**: `AppChatPage.vue` - 集成图片上传到聊天界面

### 后端架构
- **图片实体**: `AppImage.java` - 图片信息数据模型
- **图片服务**: `AppImageService.java` - 图片业务逻辑
- **图片接口**: `AppController.java` - 图片相关 API 接口
- **AI 集成**: 支持图片识别的代码生成服务

## 主要功能

### 1. 图片上传
- **方式一**: 点击附件按钮选择图片文件
- **方式二**: 使用 Ctrl+V (Command+V) 直接粘贴图片
- **支持格式**: JPG, JPEG, PNG, GIF, WebP, BMP
- **大小限制**: 单张图片最大 10MB
- **数量限制**: 最多同时上传 5 张图片

### 2. 图片管理
- **缩略图展示**: 在输入框上方显示已上传图片的缩略图
- **图片预览**: 点击缩略图可以查看大图
- **图片删除**: 支持单独删除某张图片
- **批量清理**: 发送消息后自动清理图片

### 3. 图片识别与代码生成
- **集成阿里云百炼**: 使用多模态大模型识别图片内容
- **智能分析**: 根据图片内容和用户描述生成相应的网站代码
- **流式响应**: 支持实时显示代码生成过程

## API 接口

### 图片上传
```
POST /api/app/upload/image
参数:
- file: 图片文件 (MultipartFile)
- appId: 应用ID (Long)
- description: 图片描述 (String, 可选)

返回:
{
  "code": 0,
  "data": {
    "id": "图片ID",
    "url": "图片访问URL",
    "name": "图片名称",
    "size": 文件大小,
    "type": "图片类型"
  }
}
```

### 图片访问
```
GET /api/app/image/{appId}/{fileName}
返回: 图片文件流
```

### 图片列表
```
GET /api/app/images/{appId}
返回: 应用下的所有图片列表
```

### 图片删除
```
POST /api/app/delete/image
参数:
- imageId: 图片ID (Long)

返回:
{
  "code": 0,
  "data": true
}
```

### 带图片的代码生成
```
GET /api/app/chat/gen/code
参数:
- appId: 应用ID (Long)
- message: 用户消息 (String)
- imageIds: 图片ID列表 (String, 逗号分隔, 可选)

返回: Server-Sent Events 流式响应
```

## 数据库设计

### app_image 表
```sql
CREATE TABLE `app_image` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
    `app_id` bigint NOT NULL COMMENT '应用 id',
    `user_id` bigint NOT NULL COMMENT '用户 id',
    `image_name` varchar(256) NOT NULL COMMENT '图片名称',
    `image_path` varchar(512) NOT NULL COMMENT '图片路径',
    `image_url` varchar(512) NOT NULL COMMENT '图片URL',
    `image_size` bigint NOT NULL COMMENT '图片大小（字节）',
    `image_type` varchar(64) NOT NULL COMMENT '图片类型',
    `description` text COMMENT '图片描述',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` tinyint NOT NULL DEFAULT '0' COMMENT '是否删除',
    PRIMARY KEY (`id`),
    KEY `idx_app_id` (`app_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='应用图片';
```

## 文件存储

### 存储路径
```
{CODE_OUTPUT_ROOT_DIR}/images/{appId}/{fileName}
```

### 访问路径
```
/api/app/image/{appId}/{fileName}
```

## 安全考虑

1. **文件类型验证**: 只允许上传指定格式的图片文件
2. **文件大小限制**: 限制单个文件最大 10MB
3. **权限控制**: 只有应用创建者可以上传和管理图片
4. **路径安全**: 使用 UUID 生成文件名，避免路径遍历攻击
5. **频率限制**: 使用 @RateLimit 注解限制上传频率

## 使用流程

1. **用户上传图片**
   - 点击附件按钮或使用 Ctrl+V 粘贴图片
   - 前端验证文件格式和大小
   - 调用上传接口保存图片

2. **图片管理**
   - 在输入框上方显示缩略图
   - 支持预览和删除操作

3. **发送消息**
   - 用户输入描述文字（可选）
   - 系统将图片信息添加到提示词中
   - 调用 AI 服务生成代码

4. **AI 处理**
   - 读取图片文件内容
   - 使用多模态大模型分析图片
   - 结合用户描述生成相应代码

## 阿里云百炼集成

### 配置要求
- 需要配置阿里云百炼 API Key
- 支持多模态模型（如 qwen-vl-max-2025-08-13）
- 配置图片识别相关参数

### 调用流程
1. 将本地图片转换为 Base64 或上传到云存储
2. 构建包含图片的多模态请求
3. 调用阿里云百炼 API 进行图片识别
4. 解析识别结果并生成代码

## 注意事项

1. **图片处理**: 建议图片尺寸在 480P-720P 之间，最高支持 1080P
2. **性能优化**: 大图片会自动压缩以提高处理速度
3. **存储清理**: 定期清理未使用的图片文件
4. **错误处理**: 完善的错误提示和异常处理机制

## 扩展功能

1. **图片压缩**: 自动压缩大尺寸图片
2. **批量上传**: 支持一次选择多张图片
3. **图片编辑**: 基础的图片裁剪和旋转功能
4. **云存储**: 支持上传到云存储服务
5. **图片标签**: 自动识别图片内容并添加标签

## 测试建议

1. **功能测试**
   - 测试不同格式图片的上传
   - 测试文件大小限制
   - 测试权限控制

2. **性能测试**
   - 测试大文件上传性能
   - 测试并发上传处理
   - 测试 AI 识别响应时间

3. **兼容性测试**
   - 测试不同浏览器的兼容性
   - 测试移动端适配
   - 测试粘贴功能在不同系统的表现