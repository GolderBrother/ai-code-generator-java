# 设计文档 - 修复图片分析错误传播机制

## 变更ID
`fix-image-analysis-error-propagation`

## 设计概述

本设计文档详细描述了如何修复图片转代码功能中的错误处理机制。当前系统在图片分析失败时采用降级策略，导致生成不相关的代码；修复后将直接向用户返回错误信息，终止代码生成流程。

---

## 1. 架构设计

### 1.1 当前架构（有问题）

```
用户请求（带图片）
    ↓
AppController.doChat()
    ↓
AppServiceImpl.doChat()
    ↓
图片分析 (Mono<String>)
    ├─ 成功 → 继续
    └─ 失败 → onErrorResume → 返回降级文本 ❌
         ↓
    enhancedMessage = 用户消息 + 降级文本
         ↓
    代码生成（基于降级文本）❌
         ↓
    返回不相关的 Vue3 代码 ❌
```

**问题：** 
- 错误被 `onErrorResume` 捕获并转换为普通文本
- 系统继续执行代码生成，生成不符合用户预期的代码
- 用户无法得知真实错误原因

### 1.2 修复后架构（正确）

```
用户请求（带图片）
    ↓
AppController.doChat()
    ↓
AppServiceImpl.doChat()
    ↓
图片分析 (Mono<String>)
    ├─ 成功 → 继续代码生成
    └─ 失败 → 抛出异常 ✅
         ↓
    catch (ImageProcessingException e)
         ↓
    throw e (重新抛出) ✅
         ↓
    AppController 捕获异常
         ↓
    通过 SSE 返回错误给前端 ✅
         ↓
    用户看到错误提示，不生成代码 ✅
```

**改进：**
- 错误直接传播，不被降级处理
- 代码生成流程终止
- 用户获得清晰的错误反馈

---

## 2. 详细设计

### 2.1 错误处理流程

#### 2.1.1 图片分析阶段的异常处理

**位置：** `AppServiceImpl.java:160-215`

**当前代码（第160-190行）：**
```java
String enhancedMessage = message;
if (imageIds != null && !imageIds.isEmpty()) {
    try {
        log.info("开始分析 {} 张图片...", imageIds.size());
        
        String imageAnalysisResult = Mono.fromCallable(() -> {
                    log.info("调用视觉模型分析服务...");
                    return imageAnalysisService.analyzeImages(imageIds);
                })
                .timeout(Duration.ofSeconds(30))
                .doOnError(TimeoutException.class, e -> {
                    log.error("图片分析超时(30秒)，图片数量: {}", imageIds.size());
                })
                .doOnError(ImageProcessingException.class, e -> {
                    log.error("图片处理异常: {}", e.getMessage());
                })
                .onErrorResume(TimeoutException.class, e -> {
                    return Mono.error(ImageProcessingException.analysisTimeout());
                })
                // ❌ 问题代码开始 - 第181-190行
                .onErrorResume(ImageProcessingException.class, e -> {
                    log.warn("图片分析失败，降级为不使用图片分析: {}", e.getMessage());
                    return Mono.just("注意：图片分析服务暂时不可用（可能是API账户欠费或网络问题），将根据您的文字描述生成代码。建议您提供更详细的设计要求。");
                })
                .onErrorResume(Exception.class, e -> {
                    log.warn("图片分析服务异常，降级为不使用图片分析: {}", e.getMessage());
                    return Mono.just("注意：图片分析服务暂时不可用，将根据您的文字描述生成代码。建议您提供更详细的设计要求。");
                })
                // ❌ 问题代码结束
                .block();
        
        // 继续执行代码生成...
```

**修复后的代码：**
```java
String enhancedMessage = message;
if (imageIds != null && !imageIds.isEmpty()) {
    try {
        log.info("开始分析 {} 张图片...", imageIds.size());
        
        String imageAnalysisResult = Mono.fromCallable(() -> {
                    log.info("调用视觉模型分析服务...");
                    return imageAnalysisService.analyzeImages(imageIds);
                })
                .timeout(Duration.ofSeconds(30))
                .doOnError(TimeoutException.class, e -> {
                    log.error("图片分析超时(30秒)，图片数量: {}", imageIds.size());
                })
                .doOnError(ImageProcessingException.class, e -> {
                    log.error("图片处理异常: {}", e.getMessage());
                })
                .onErrorResume(TimeoutException.class, e -> {
                    return Mono.error(ImageProcessingException.analysisTimeout());
                })
                // ✅ 移除了降级逻辑，让异常自然传播
                .block();
        
        // 图片分析成功，继续执行代码生成...
        StringBuilder messageBuilder = new StringBuilder();
        messageBuilder.append(message);
        messageBuilder.append("\n\n=== 图片分析结果 ===\n");
        messageBuilder.append(imageAnalysisResult);
        messageBuilder.append("\n\n请根据以上图片分析结果和用户需求，生成相应的网站代码。");
        
        enhancedMessage = messageBuilder.toString();
        
    } catch (ImageProcessingException e) {
        log.error("图片分析失败: {}", e.getMessage());
        throw e;  // ✅ 重新抛出异常，传播到控制器层
    }
}
```

**关键变更：**
1. **删除第181-185行：** `onErrorResume(ImageProcessingException.class, ...)` - 移除 ImageProcessingException 降级逻辑
2. **删除第186-190行：** `onErrorResume(Exception.class, ...)` - 移除通用异常降级逻辑
3. **保留第175-179行：** `onErrorResume(TimeoutException.class, ...)` - 保留超时异常转换（将 TimeoutException 转为 ImageProcessingException）
4. **保留第206-214行：** `catch (ImageProcessingException e)` 块负责重新抛出异常

#### 2.1.2 异常传播路径

```
ImageAnalysisService.analyzeImages()
    ↓ 抛出异常
Mono.fromCallable(...)
    ↓ 异常在 Reactive Stream 中
.timeout()
    ↓ 可能抛出 TimeoutException
.onErrorResume(TimeoutException.class, ...)
    ↓ 转换为 ImageProcessingException
.block()
    ↓ 阻塞等待结果，异常重新抛出
catch (ImageProcessingException e)
    ↓ 捕获异常
throw e
    ↓ 重新抛出，传播到调用者
AppController.doChat()
    ↓ 控制器层处理
SSE 返回错误事件给前端
    ↓
前端展示错误信息
```

---

### 2.2 异常类型设计

#### 2.2.1 ImageProcessingException

**位置：** `com.yupi.yuaicodemother.exception.ImageProcessingException`

**当前异常类型（推测）：**
```java
public class ImageProcessingException extends RuntimeException {
    
    public ImageProcessingException(String message) {
        super(message);
    }
    
    public ImageProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
    
    // 静态工厂方法
    public static ImageProcessingException analysisTimeout() {
        return new ImageProcessingException("图片分析超时，请稍后重试或检查网络连接");
    }
    
    public static ImageProcessingException imageNotFound(Long imageId) {
        return new ImageProcessingException(
            String.format("图片未找到，ID: %d", imageId)
        );
    }
    
    public static ImageProcessingException imageAccessFailed(String url) {
        return new ImageProcessingException(
            String.format("无法访问图片：%s，请检查图片链接是否有效", url)
        );
    }
}
```

**设计建议 - 优化错误消息：**

| 异常场景 | 当前消息（推测） | 优化后消息 | 优化理由 |
|---------|----------------|-----------|---------|
| 分析超时 | "图片分析超时" | "图片分析超时，请稍后重试或检查网络连接" | 提供可操作建议 |
| 图片未找到 | "图片未找到" | "图片不存在或已被删除，请重新上传图片" | 说明原因和解决方案 |
| 图片访问失败 | "无法访问图片链接" | "无法访问图片：{url}，请检查图片链接是否有效" | 提供具体URL便于排查 |
| API账户欠费 | "API调用失败" | "图片分析服务暂时不可用，可能是账户余额不足" | 明确指出可能原因 |
| 网络错误 | "网络异常" | "网络连接失败，请检查网络后重试" | 提供具体操作指引 |

---

### 2.3 控制器层错误处理

#### 2.3.1 AppController.doChat() SSE 错误处理

**位置：** `AppController.java`

**当前设计（推测）：**
```java
@GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<ServerSentEvent<String>> doChat(
    @RequestParam Long appId,
    @RequestParam String message,
    @RequestParam(required = false) List<Long> imageIds,
    HttpServletRequest request
) {
    User loginUser = userService.getLoginUser(request);
    
    return appService.doChat(appId, message, imageIds, loginUser)
        .map(chunk -> ServerSentEvent.builder(chunk).build())
        .onErrorResume(e -> {
            log.error("代码生成失败: {}", e.getMessage(), e);
            String errorMessage = e.getMessage();
            return Flux.just(
                ServerSentEvent.<String>builder()
                    .event("error")
                    .data(errorMessage)
                    .build()
            );
        });
}
```

**需要确认的事项：**
1. `onErrorResume` 是否正确捕获 `ImageProcessingException`
2. SSE 错误事件的格式是否符合前端期望
3. 错误发生后 SSE 连接是否正确关闭

**可能的优化：**
```java
.onErrorResume(e -> {
    log.error("处理失败: {}", e.getMessage(), e);
    
    // 根据异常类型返回不同的错误信息
    String errorMessage;
    if (e instanceof ImageProcessingException) {
        errorMessage = "图片处理失败：" + e.getMessage();
    } else if (e instanceof BusinessException) {
        errorMessage = e.getMessage();
    } else {
        errorMessage = "服务暂时不可用，请稍后重试";
    }
    
    return Flux.just(
        ServerSentEvent.<String>builder()
            .event("error")
            .data(errorMessage)
            .build()
    );
});
```

---

### 2.4 前端 SSE 错误处理

#### 2.4.1 ChatPage.vue 和 HomePage.vue

**位置：** 
- `yu-ai-code-mother-frontend/src/pages/ChatPage.vue`
- `yu-ai-code-mother-frontend/src/pages/HomePage.vue`

**当前设计（推测）：**
```typescript
const eventSource = new EventSource(url)

eventSource.addEventListener('message', (event: MessageEvent) => {
  const data = event.data
  // 处理代码片段...
})

eventSource.addEventListener('error', (event: MessageEvent) => {
  // 可能的错误处理
  message.error('生成失败')
  eventSource.close()
})
```

**建议的错误处理设计：**
```typescript
// 监听自定义 error 事件（后端发送）
eventSource.addEventListener('error', (event: MessageEvent) => {
  try {
    const errorMessage = event.data
    
    // 展示用户友好的错误信息
    message.error({
      content: errorMessage,
      duration: 5, // 延长显示时间，便于用户阅读
    })
    
    // 清理状态
    generating.value = false
    eventSource.close()
    
  } catch (parseError) {
    console.error('解析错误信息失败:', parseError)
    message.error('生成失败，请重试')
  }
})

// 监听连接错误（网络问题等）
eventSource.onerror = (event) => {
  console.error('SSE 连接错误:', event)
  message.error('网络连接失败，请检查网络后重试')
  generating.value = false
  eventSource.close()
}
```

---

## 3. 数据流设计

### 3.1 正常流程（图片分析成功）

```
前端
  ↓ [POST /api/app/chat?appId=1&message=生成登录页&imageIds=1,2]
AppController.doChat()
  ↓ [Flux<String>]
AppServiceImpl.doChat()
  ↓
图片分析
  ├─ imageAnalysisService.analyzeImages([1, 2])
  │   ↓ [调用 Qwen3-VL-Plus API]
  │   ↓
  │   └─ 返回: "这是一个包含登录表单的页面，包含用户名和密码输入框..."
  │
  └─ enhancedMessage = "用户需求 + \n\n=== 图片分析结果 ===\n + 分析结果 + ..."
      ↓
代码生成
  ├─ aiManager.doStreamRequest(enhancedMessage)
  │   ↓ [调用 Qwen3-Coder-Plus API，流式返回]
  │   ↓
  │   └─ 返回 Flux: "<template>...", "<div>...", "</template>", ...
  │
  └─ 返回给前端
      ↓ [SSE 流式传输]
前端
  └─ 逐步接收代码片段，实时展示
```

### 3.2 异常流程（图片分析失败）

```
前端
  ↓ [POST /api/app/chat?appId=1&message=生成登录页&imageIds=1,2]
AppController.doChat()
  ↓ [Flux<String>]
AppServiceImpl.doChat()
  ↓
图片分析
  ├─ imageAnalysisService.analyzeImages([1, 2])
  │   ↓ [调用 Qwen3-VL-Plus API]
  │   ↓ [抛出异常：网络超时 / 图片链接无效 / API账户欠费]
  │   └─ 抛出 TimeoutException 或其他异常
  │
  ├─ .timeout(Duration.ofSeconds(30))
  │   └─ 超时则抛出 TimeoutException
  │
  ├─ .onErrorResume(TimeoutException.class, e -> Mono.error(ImageProcessingException.analysisTimeout()))
  │   └─ 转换为 ImageProcessingException: "图片分析超时，请稍后重试或检查网络连接"
  │
  ├─ .block()
  │   └─ 重新抛出 ImageProcessingException
  │
  └─ catch (ImageProcessingException e)
      └─ throw e (重新抛出)
          ↓ [异常传播到控制器层]
AppController.doChat()
  └─ .onErrorResume(e -> Flux.just(ServerSentEvent.error("图片处理失败：图片分析超时...")))
      ↓ [SSE 错误事件]
前端
  └─ eventSource.addEventListener('error', ...) 
      └─ message.error("图片处理失败：图片分析超时，请稍后重试或检查网络连接")
      └─ 不展示生成的代码
```

---

## 4. 非功能需求设计

### 4.1 性能要求

| 指标 | 要求 | 说明 |
|-----|------|-----|
| 图片分析超时 | 30秒 | 已在代码中配置 `.timeout(Duration.ofSeconds(30))` |
| 错误响应时间 | < 100ms | 异常直接返回，无需等待代码生成 |
| SSE 连接清理 | 立即 | 错误发生后立即关闭 SSE 连接，释放资源 |

### 4.2 可靠性要求

1. **异常不丢失：** 所有异常都应该被记录到日志（已通过 `log.error()` 实现）
2. **用户可操作：** 错误消息包含可操作的建议（如"请稍后重试"）
3. **资源清理：** SSE 连接、Reactor 订阅等资源在错误时正确清理

### 4.3 可维护性要求

1. **统一错误处理：** 所有图片处理相关异常使用 `ImageProcessingException`
2. **清晰的异常消息：** 避免技术术语，使用用户友好的语言
3. **完善的日志：** 错误发生时记录完整的上下文信息（图片ID、用户ID、错误类型等）

---

## 5. 测试设计

### 5.1 单元测试用例

#### 测试类：`AppServiceImplTest`

**测试方法1：** `testDoChat_ImageAnalysisTimeout_ShouldThrowException()`
```java
@Test
void testDoChat_ImageAnalysisTimeout_ShouldThrowException() {
    // Given
    Long appId = 1L;
    String message = "生成登录页";
    List<Long> imageIds = Arrays.asList(1L, 2L);
    User loginUser = new User();
    
    // Mock 图片分析服务超时
    when(imageAnalysisService.analyzeImages(imageIds))
        .thenAnswer(invocation -> {
            Thread.sleep(35000); // 超过30秒超时限制
            return "不会返回这个结果";
        });
    
    // When & Then
    assertThrows(ImageProcessingException.class, () -> {
        appService.doChat(appId, message, imageIds, loginUser);
    });
    
    // Verify
    verify(imageAnalysisService).analyzeImages(imageIds);
    verify(aiManager, never()).doStreamRequest(any()); // 不应该调用代码生成
}
```

**测试方法2：** `testDoChat_ImageAccessFailed_ShouldThrowException()`
```java
@Test
void testDoChat_ImageAccessFailed_ShouldThrowException() {
    // Given
    Long appId = 1L;
    String message = "生成登录页";
    List<Long> imageIds = Arrays.asList(1L);
    User loginUser = new User();
    
    // Mock 图片访问失败
    when(imageAnalysisService.analyzeImages(imageIds))
        .thenThrow(ImageProcessingException.imageAccessFailed("http://example.com/image.jpg"));
    
    // When & Then
    ImageProcessingException exception = assertThrows(
        ImageProcessingException.class,
        () -> appService.doChat(appId, message, imageIds, loginUser)
    );
    
    // 验证异常消息
    assertTrue(exception.getMessage().contains("无法访问图片"));
    assertTrue(exception.getMessage().contains("http://example.com/image.jpg"));
}
```

**测试方法3：** `testDoChat_ImageAnalysisSuccess_ShouldGenerateCode()`
```java
@Test
void testDoChat_ImageAnalysisSuccess_ShouldGenerateCode() {
    // Given
    Long appId = 1L;
    String message = "生成登录页";
    List<Long> imageIds = Arrays.asList(1L);
    User loginUser = new User();
    
    String analysisResult = "这是一个登录页面，包含用户名和密码输入框";
    
    // Mock 图片分析成功
    when(imageAnalysisService.analyzeImages(imageIds))
        .thenReturn(analysisResult);
    
    // Mock 代码生成
    when(aiManager.doStreamRequest(any()))
        .thenReturn(Flux.just("<template>", "<div>登录</div>", "</template>"));
    
    // When
    Flux<String> result = appService.doChat(appId, message, imageIds, loginUser);
    
    // Then
    StepVerifier.create(result)
        .expectNext("<template>")
        .expectNext("<div>登录</div>")
        .expectNext("</template>")
        .verifyComplete();
    
    // Verify 图片分析结果被包含在 enhancedMessage 中
    verify(aiManager).doStreamRequest(argThat(msg -> 
        msg.contains(message) && msg.contains(analysisResult)
    ));
}
```

### 5.2 集成测试场景

| 场景 | 测试步骤 | 预期结果 |
|-----|---------|---------|
| 无效图片链接 | 1. 修改数据库图片URL为无效链接<br>2. 上传图片并生成代码 | SSE返回错误："无法访问图片：xxx" |
| 图片分析超时 | 1. 临时设置超时为1秒<br>2. 使用大图片触发超时 | SSE返回错误："图片分析超时..." |
| API账户欠费 | 1. 使用欠费账户（测试环境）<br>2. 发起请求 | SSE返回错误："图片分析服务暂时不可用..." |
| 正常流程 | 1. 使用有效图片<br>2. 发起请求 | 成功生成代码，无错误 |

---

## 6. 部署设计

### 6.1 部署步骤

1. **代码部署：** 
   - 修改 `AppServiceImpl.java`（移除降级逻辑）
   - 编译打包：`mvn clean package -DskipTests`

2. **灰度发布（可选）：**
   - 先部署到测试环境验证
   - 使用流量切换逐步放开到生产环境

3. **监控验证：**
   - 监控 `ImageProcessingException` 日志数量
   - 监控 SSE 错误事件数量
   - 监控用户反馈

### 6.2 回滚计划

如果发现问题，可以快速回滚：
```bash
# 回滚到上一个版本
git revert <commit-hash>
mvn clean package -DskipTests
# 重新部署
```

或者临时恢复降级逻辑（不推荐）：
```java
// 临时恢复（仅应急使用）
.onErrorResume(ImageProcessingException.class, e -> {
    log.warn("图片分析失败，临时降级: {}", e.getMessage());
    return Mono.just("注意：图片分析服务暂时不可用...");
})
```

---

## 7. 监控和日志设计

### 7.1 关键日志点

```java
// 1. 开始图片分析
log.info("开始分析 {} 张图片，appId: {}, userId: {}", imageIds.size(), appId, loginUser.getId());

// 2. 图片分析超时
log.error("图片分析超时(30秒)，appId: {}, 图片数量: {}, imageIds: {}", appId, imageIds.size(), imageIds);

// 3. 图片处理异常
log.error("图片分析失败，appId: {}, userId: {}, 错误: {}", appId, loginUser.getId(), e.getMessage(), e);

// 4. 异常重新抛出
log.error("图片分析失败，终止代码生成: {}", e.getMessage());
```

### 7.2 监控指标

| 指标 | 说明 | 告警阈值 |
|-----|------|---------|
| `image_analysis_error_count` | 图片分析错误次数 | > 10次/小时 |
| `image_analysis_timeout_count` | 图片分析超时次数 | > 5次/小时 |
| `image_access_failed_count` | 图片访问失败次数 | > 10次/小时 |
| `sse_error_event_count` | SSE错误事件数量 | > 20次/小时 |

---

## 8. 安全考虑

### 8.1 信息泄露防护

确保错误消息不泄露敏感信息：
- ❌ 错误："API Key无效：sk-xxx123"
- ✅ 正确："图片分析服务暂时不可用"

- ❌ 错误："数据库连接失败：jdbc:mysql://internal-db:3306"
- ✅ 正确："服务暂时不可用，请稍后重试"

### 8.2 DoS 防护

防止恶意用户通过大量无效图片消耗资源：
- 已有超时机制（30秒）
- 建议添加用户级别的请求频率限制（如：每分钟最多5次图片分析请求）

---

## 9. 依赖和假设

### 9.1 依赖组件

- **Project Reactor：** Mono/Flux 响应式编程框架
- **LangChain4j：** AI集成库
- **Qwen3-VL-Plus：** 视觉模型（图片分析）
- **Qwen3-Coder-Plus：** 代码生成模型
- **Spring WebFlux：** SSE支持

### 9.2 假设条件

1. `AppController.doChat()` 已正确配置 SSE 错误处理
2. 前端能正确处理 SSE 错误事件
3. `ImageProcessingException` 已定义且包含静态工厂方法
4. 数据库中的图片URL在插入时已验证有效性

---

## 10. 未来优化方向

### 10.1 短期优化（1-2周）

1. **错误分类统计：** 区分超时、访问失败、API错误等类型，分别统计
2. **智能重试：** 对于临时性错误（如网络波动），自动重试1-2次
3. **错误恢复建议：** 根据错误类型提供更具体的操作建议

### 10.2 长期优化（1-3个月）

1. **图片预检查：** 上传时验证图片可访问性，提前发现问题
2. **降级开关：** 通过配置中心控制是否启用降级（用于紧急情况）
3. **用户自助排查：** 提供图片分析日志查询功能，便于用户自助排查问题

---

## 11. 附录

### 11.1 相关文档

- `/docs/图片转代码功能架构设计文档.md` - 整体架构设计
- `openspec/changes/fix-image-analysis-error-propagation/proposal.md` - 变更提议
- `openspec/changes/fix-image-analysis-error-propagation/tasks.md` - 任务清单

### 11.2 代码位置

- `src/main/java/com/yupi/yuaicodemother/service/impl/AppServiceImpl.java:160-215` - 主要修改点
- `src/main/java/com/yupi/yuaicodemother/exception/ImageProcessingException.java` - 异常定义
- `src/main/java/com/yupi/yuaicodemother/controller/AppController.java` - SSE控制器

---

**最后更新：** 2025-11-23  
**文档版本：** 1.0  
**作者：** AI Assistant  
**审阅者：** 待定
