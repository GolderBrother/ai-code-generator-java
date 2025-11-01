# API 接口设计文档

## 📋 文档概述

**模块名称**: RESTful API 接口设计  
**技术栈**: Spring Boot + MyBatis-Flex + SSE  
**接口风格**: RESTful + 流式响应  
**版本**: v1.0  
**最后更新**: 2025-11-01

---

## 🎯 设计原则

### 1. RESTful 规范

- **资源导向**: URL 表示资源，HTTP 方法表示操作
- **统一响应**: 使用统一的 `BaseResponse` 包装
- **状态码**: 合理使用 HTTP 状态码
- **版本控制**: 通过 URL 路径进行版本管理

### 2. 安全性

- **认证**: Session + Cookie 机制
- **授权**: 基于角色的权限控制（RBAC）
- **限流**: 防止接口滥用
- **参数校验**: 严格的参数验证

### 3. 性能优化

- **流式响应**: SSE 实现实时推送
- **缓存**: Redis 缓存热点数据
- **分页**: 避免大数据量查询
- **异步处理**: 耗时操作异步执行

---

## 📦 统一响应格式

### BaseResponse 结构

```java
public class BaseResponse<T> implements Serializable {
    /**
     * 状态码
     */
    private int code;
    
    /**
     * 响应数据
     */
    private T data;
    
    /**
     * 响应消息
     */
    private String message;
}
```

### 成功响应示例

```json
{
  "code": 0,
  "data": {
    "id": 1,
    "appName": "我的应用"
  },
  "message": "ok"
}
```

### 错误响应示例

```json
{
  "code": 40000,
  "data": null,
  "message": "请求参数错误"
}
```

---

## 🔐 用户模块 API

### 1. 用户注册

**接口**: `POST /api/user/register`

**请求参数**:
```json
{
  "userAccount": "testuser",
  "userPassword": "123456",
  "checkPassword": "123456",
  "email": "test@example.com",
  "emailCode": "123456"
}
```

**响应**:
```json
{
  "code": 0,
  "data": 1,
  "message": "ok"
}
```

**设计说明**:
- 支持账号密码注册和邮箱注册两种方式
- 密码长度至少 6 位
- 邮箱验证码有效期 5 分钟
- 注册成功后自动赠送新手积分

### 2. 用户登录

**接口**: `POST /api/user/login`

**请求参数**:
```json
{
  "userAccount": "testuser",
  "userPassword": "123456"
}
```

**响应**:
```json
{
  "code": 0,
  "data": {
    "id": 1,
    "userAccount": "testuser",
    "userName": "测试用户",
    "userAvatar": "https://...",
    "userRole": "user",
    "createTime": "2025-01-01T00:00:00"
  },
  "message": "ok"
}
```

**设计说明**:
- 使用 Session 保持登录状态
- 密码使用 BCrypt 加密
- 登录失败次数限制（防暴力破解）

### 3. 获取当前登录用户

**接口**: `GET /api/user/get/login`

**响应**:
```json
{
  "code": 0,
  "data": {
    "id": 1,
    "userAccount": "testuser",
    "userName": "测试用户",
    "userPoints": 1000
  },
  "message": "ok"
}
```

### 4. 用户注销

**接口**: `POST /api/user/logout`

**响应**:
```json
{
  "code": 0,
  "data": true,
  "message": "ok"
}
```

### 5. 发送邮箱验证码

**接口**: `POST /api/user/send-email-code`

**请求参数**:
```json
{
  "email": "test@example.com"
}
```

**响应**:
```json
{
  "code": 0,
  "data": true,
  "message": "ok"
}
```

**设计说明**:
- 验证码 6 位数字
- 有效期 5 分钟
- 同一邮箱 1 分钟内只能发送一次

### 6. 修改密码

**接口**: `POST /api/user/change-password`

**请求参数**:
```json
{
  "newPassword": "newpass123"
}
```

**响应**:
```json
{
  "code": 0,
  "data": true,
  "message": "ok"
}
```

---

## 📱 应用模块 API

### 1. 创建应用

**接口**: `POST /api/app/add`

**请求参数**:
```json
{
  "appName": "我的网站",
  "initPrompt": "创建一个简单的个人博客网站",
  "codeGenType": "vue_project"
}
```

**响应**:
```json
{
  "code": 0,
  "data": 1,
  "message": "ok"
}
```

**设计说明**:
- `appName` 可选，默认使用 `initPrompt` 前 12 位
- `codeGenType` 可选，默认由 AI 智能选择
- 支持的类型: `html_page`, `vue_project`

### 2. AI 对话生成代码（SSE 流式）

**接口**: `GET /api/app/chat/gen/code`

**请求参数**:
- `appId`: 应用 ID
- `message`: 用户消息
- `imageIds`: 图片 ID 列表（可选，逗号分隔）

**响应**: Server-Sent Events 流

```
data: {"d":"正在"}
data: {"d":"生成"}
data: {"d":"代码..."}
event: done
data: 
```

**设计说明**:
- 使用 SSE 实现实时流式响应
- 支持图片上传（图生代码）
- 自动保存对话历史
- 限流: 每用户每分钟 5 次

### 3. 部署应用

**接口**: `POST /api/app/deploy`

**请求参数**:
```json
{
  "appId": 1
}
```

**响应**:
```json
{
  "code": 0,
  "data": "http://localhost:8123/api/deploy/abc123/latest/",
  "message": "ok"
}
```

**设计说明**:
- 自动生成 6 位部署密钥
- Vue 项目自动执行构建
- 支持版本快照
- 异步生成应用截图

### 4. 下载应用代码

**接口**: `GET /api/app/download/{appId}`

**响应**: ZIP 文件流

**设计说明**:
- 只有应用创建者可以下载
- 打包为 ZIP 格式
- 文件名: `{appId}.zip`

### 5. 获取应用详情

**接口**: `GET /api/app/get/vo?id={appId}`

**响应**:
```json
{
  "code": 0,
  "data": {
    "id": 1,
    "appName": "我的网站",
    "cover": "https://...",
    "codeGenType": "vue_project",
    "deployKey": "abc123",
    "deployedTime": "2025-01-01T00:00:00",
    "user": {
      "id": 1,
      "userName": "测试用户"
    }
  },
  "message": "ok"
}
```

### 6. 分页获取我的应用

**接口**: `POST /api/app/my/list/page/vo`

**请求参数**:
```json
{
  "pageNum": 1,
  "pageSize": 10,
  "appName": "网站",
  "codeGenType": "vue_project"
}
```

**响应**:
```json
{
  "code": 0,
  "data": {
    "records": [...],
    "totalRow": 100,
    "pageNumber": 1,
    "pageSize": 10
  },
  "message": "ok"
}
```

**设计说明**:
- 只查询当前用户的应用
- 每页最多 20 条
- 支持按名称、类型筛选

### 7. 分页获取精选应用

**接口**: `POST /api/app/good/list/page/vo`

**请求参数**:
```json
{
  "pageNum": 1,
  "pageSize": 10
}
```

**响应**: 同上

**设计说明**:
- 只查询 `priority = 1` 的应用
- 使用 Redis 缓存（前 10 页）
- 缓存 key: `good_app_page:{pageNum}:{pageSize}`

### 8. 上传图片

**接口**: `POST /api/app/upload/image`

**请求参数**: `multipart/form-data`
- `file`: 图片文件
- `appId`: 应用 ID
- `description`: 图片描述（可选）

**响应**:
```json
{
  "code": 0,
  "data": {
    "id": "1",
    "url": "/api/app/image/1/abc.jpg",
    "name": "abc.jpg",
    "size": 102400,
    "type": "image/jpeg"
  },
  "message": "ok"
}
```

**设计说明**:
- 支持格式: JPG, PNG, GIF, WEBP, BMP
- 最大 5MB
- 限流: 每用户每分钟 10 次
- 自动生成缩略图

### 9. 获取项目文件列表

**接口**: `GET /api/app/files/{appId}`

**响应**:
```json
{
  "code": 0,
  "data": [
    {
      "id": "file-0",
      "name": "src/App.vue",
      "content": "<template>...</template>",
      "language": "vue"
    }
  ],
  "message": "ok"
}
```

**设计说明**:
- 只返回 Vue 项目的文件
- 排除 `node_modules`, `dist`, `.git`
- 用于代码预览功能

---

## 💬 对话历史 API

### 1. 获取对话历史

**接口**: `GET /api/chat/history/{appId}`

**响应**:
```json
{
  "code": 0,
  "data": [
    {
      "id": 1,
      "appId": 1,
      "message": "创建一个登录页面",
      "messageType": "user",
      "createTime": "2025-01-01T00:00:00"
    },
    {
      "id": 2,
      "appId": 1,
      "message": "好的，我来帮你创建...",
      "messageType": "assistant",
      "createTime": "2025-01-01T00:00:01"
    }
  ],
  "message": "ok"
}
```

### 2. 清空对话历史

**接口**: `DELETE /api/chat/history/{appId}`

**响应**:
```json
{
  "code": 0,
  "data": true,
  "message": "ok"
}
```

---

## 💰 积分模块 API

### 1. 获取用户积分

**接口**: `GET /api/user/points`

**响应**:
```json
{
  "code": 0,
  "data": 1000,
  "message": "ok"
}
```

### 2. 签到

**接口**: `POST /api/points/sign-in`

**响应**:
```json
{
  "code": 0,
  "data": {
    "points": 10,
    "continuousDays": 3,
    "totalDays": 10
  },
  "message": "ok"
}
```

**设计说明**:
- 每日签到奖励 10 积分
- 连续签到额外奖励
- 每天只能签到一次

### 3. 获取积分记录

**接口**: `POST /api/points/records`

**请求参数**:
```json
{
  "pageNum": 1,
  "pageSize": 20
}
```

**响应**:
```json
{
  "code": 0,
  "data": {
    "records": [
      {
        "id": 1,
        "userId": 1,
        "points": 10,
        "type": "SIGN_IN",
        "description": "每日签到",
        "createTime": "2025-01-01T00:00:00"
      }
    ],
    "totalRow": 100
  },
  "message": "ok"
}
```

---

## 📊 版本管理 API

### 1. 获取版本列表

**接口**: `GET /api/version/list/{appId}`

**响应**:
```json
{
  "code": 0,
  "data": {
    "currentVersionId": "v3",
    "versions": [
      {
        "versionId": "v3",
        "description": "",
        "deployUrl": "http://localhost:8123/api/deploy/abc123/latest/",
        "createdAt": "2025-01-01T12:00:00",
        "isOnline": true
      },
      {
        "versionId": "v2",
        "description": "",
        "deployUrl": "http://localhost:8123/api/deploy/abc123/versions/v2/",
        "createdAt": "2025-01-01T11:00:00",
        "isOnline": false
      }
    ]
  },
  "message": "ok"
}
```

### 2. 切换版本

**接口**: `POST /api/version/switch`

**请求参数**:
```json
{
  "appId": "1",
  "versionId": "v2"
}
```

**响应**:
```json
{
  "code": 0,
  "data": true,
  "message": "ok"
}
```

---

## 🔧 管理员 API

### 1. 管理员更新应用

**接口**: `POST /api/app/admin/update`

**权限**: 需要管理员角色

**请求参数**:
```json
{
  "id": 1,
  "appName": "新名称",
  "priority": 1
}
```

**响应**:
```json
{
  "code": 0,
  "data": true,
  "message": "ok"
}
```

**设计说明**:
- 更新 `priority` 会清除精选应用缓存
- 管理员可以修改任何应用

### 2. 管理员删除应用

**接口**: `POST /api/app/admin/delete`

**权限**: 需要管理员角色

**请求参数**:
```json
{
  "id": 1
}
```

**响应**:
```json
{
  "code": 0,
  "data": true,
  "message": "ok"
}
```

### 3. 管理员分页获取应用

**接口**: `POST /api/app/admin/list/page/vo`

**权限**: 需要管理员角色

**请求参数**:
```json
{
  "pageNum": 1,
  "pageSize": 20,
  "userId": 1,
  "codeGenType": "vue_project"
}
```

**响应**: 同普通分页接口

---

## 🎨 静态资源 API

### 1. 访问部署的应用

**接口**: `GET /api/deploy/{deployKey}/latest/`

**说明**: 访问最新版本的部署应用

### 2. 访问指定版本

**接口**: `GET /api/deploy/{deployKey}/versions/{versionId}/`

**说明**: 访问指定版本的部署应用

### 3. 访问应用图片

**接口**: `GET /api/app/image/{appId}/{fileName}`

**响应**: 图片文件流

---

## 🚨 错误码说明

| 错误码 | 说明 | HTTP 状态码 |
|-------|------|-----------|
| 0 | 成功 | 200 |
| 40000 | 请求参数错误 | 400 |
| 40100 | 未登录 | 401 |
| 40300 | 无权限 | 403 |
| 40400 | 请求数据不存在 | 404 |
| 40401 | 请求数据已存在 | 409 |
| 42900 | 请求过于频繁 | 429 |
| 50000 | 系统内部异常 | 500 |
| 50001 | 操作失败 | 500 |

---

## 🎯 接口设计亮点

### 1. 流式响应

使用 SSE（Server-Sent Events）实现 AI 对话的实时流式响应：

```java
@GetMapping(value = "/chat/gen/code", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<ServerSentEvent<String>> chatToGenCode(...) {
    return contentFlux
        .map(chunk -> ServerSentEvent.<String>builder()
            .data(JSONUtil.toJsonStr(Map.of("d", chunk)))
            .build())
        .concatWith(Mono.just(
            ServerSentEvent.<String>builder()
                .event("done")
                .data("")
                .build()
        ));
}
```

**优势**:
- 实时推送，用户体验好
- 降低服务器压力
- 支持断点续传

### 2. 统一异常处理

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public BaseResponse<?> businessExceptionHandler(BusinessException e) {
        return ResultUtils.error(e.getCode(), e.getMessage());
    }
}
```

**优势**:
- 统一错误格式
- 简化业务代码
- 便于前端处理

### 3. 权限控制

```java
@AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
public BaseResponse<Boolean> deleteAppByAdmin(...) {
    // ...
}
```

**优势**:
- 声明式权限控制
- 代码简洁
- 易于维护

### 4. 限流保护

```java
@RateLimit(limitType = RateLimitType.USER, rate = 5, rateInterval = 60)
public Flux<ServerSentEvent<String>> chatToGenCode(...) {
    // ...
}
```

**优势**:
- 防止接口滥用
- 保护系统稳定性
- 控制 AI 成本

---

## 📚 最佳实践

### 1. 接口命名

- **资源名称**: 使用复数形式（如 `/apps`, `/users`）
- **操作**: 使用 HTTP 方法表示（GET, POST, PUT, DELETE）
- **层级**: 不超过 3 层（如 `/api/app/files/{appId}`）

### 2. 参数校验

```java
ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用 ID 错误");
ThrowUtils.throwIf(StrUtil.isBlank(message), ErrorCode.PARAMS_ERROR, "提示词不能为空");
```

### 3. 权限校验

```java
// 仅本人可以访问
if (!app.getUserId().equals(loginUser.getId())) {
    throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限访问该应用");
}
```

### 4. 分页查询

```java
// 限制每页最多 20 个
ThrowUtils.throwIf(pageSize > 20, ErrorCode.PARAMS_ERROR, "每页最多查询 20 个应用");
```

---

**文档维护**: 请在接口变更时及时更新本文档
