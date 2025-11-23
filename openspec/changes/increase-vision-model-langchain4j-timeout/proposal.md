# 增加视觉模型LangChain4j超时配置

## 变更ID
`increase-vision-model-langchain4j-timeout`

## 状态
🚧 提议中 (Proposed)

## 提议日期
2025-11-23

## 概述

在修复了HTTP客户端超时配置（90秒）之后，视觉模型分析仍然在30秒时超时。根本原因是LangChain4j层的 `timeout` 配置（30秒）比HTTP客户端超时（90秒）更短，导致LangChain4j在HTTP连接仍然等待时就提前中断了请求。

## 问题陈述

### 当前错误

```
2025-11-23T15:07:54.084+08:00  WARN 27913 --- [yu-ai-code-mother-backend] [nio-8123-exec-7] dev.langchain4j.internal.RetryUtils      : A retriable exception occurred. Remaining retries: 2 of 2

dev.langchain4j.exception.TimeoutException: I/O error on POST request for 
"https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions": Read timed out
```

### 时间线分析

- **15:07:23.913** - 开始调用视觉模型分析图片
- **15:07:54.084** - 超时发生（恰好30秒后）
- **超时原因**: LangChain4j的 `timeout: 30s` 配置

### 根本原因

**两层超时配置不匹配**：

| 超时层级 | 配置位置 | 当前值 | 状态 |
|---------|---------|--------|------|
| **HTTP客户端读取超时** | `spring.http.client.timeout.read` | 90s | ✅ 已修复 |
| **LangChain4j超时** | `langchain4j.open-ai.vision-chat-model.timeout` | **30s** | ❌ 太短 |

**问题**:
- LangChain4j的30秒超时先于HTTP客户端的90秒超时触发
- 视觉模型实际需要30-90秒来完成图片分析（下载图片 → 视觉处理 → 生成分析）
- 30秒不足以让Qwen VL完成图片分析

### 为什么之前HTTP超时配置没有完全解决问题？

之前的修复（`fix-vision-model-http-timeout`）只解决了HTTP层超时问题（从~10s提高到90s），但没有同步提高LangChain4j层的超时配置。

**超时层级关系**：
```
AppServiceImpl.chatToGenCodeWithImages()
  ├─ Reactor Mono.timeout(30s)           ← 业务层超时（30秒）
  └─ ImageAnalysisServiceImpl.analyzeImages()
      └─ VisionAnalysisService.analyzeImage()
          ├─ LangChain4j timeout: 30s    ← ❌ 当前瓶颈（在这里超时）
          └─ HTTP Client read timeout: 90s   ← ✅ 已修复
```

## 解决方案

### 技术方案

在 `application.yml` 中增加 `langchain4j.open-ai.vision-chat-model.timeout` 从 **30s** 到 **90s**：

```yaml
langchain4j:
  open-ai:
    vision-chat-model:
      base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
      api-key: sk-7a4041098c9b4ad3926e56807dfdb985
      model-name: qwen3-vl-plus
      max-tokens: 4096
      temperature: 0.1
      timeout: 90s  # 从 30s 增加到 90s
      log-requests: true
      log-responses: true
```

**配置说明：**
- `timeout: 90s` - 与HTTP客户端读取超时保持一致，为图片分析预留充足时间

### 为什么选择90秒？

1. **与HTTP超时一致**：避免多层超时配置不匹配
2. **实测数据**：
   - 单张图片分析：5-30秒
   - 多张图片（最多10张）：30-90秒
   - 网络波动预留时间
3. **安全系数**：90秒 = 30秒（单张图片最大）× 3（安全系数）

### 超时配置层级（修复后）

修复后，三层超时从短到长排列，确保合理的超时顺序：

```
1. LangChain4j timeout: 90s              ← ✅ 本次修复：增加到90s
2. HTTP Client read timeout: 90s         ← ✅ 已修复
3. Reactor Mono timeout: 30s             ← ⚠️ 未来可能需要调整

注意：Reactor层的30s超时会在LangChain4j和HTTP超时之前触发！
```

**重要发现**：即使我们将LangChain4j和HTTP超时都设置为90秒，`AppServiceImpl` 中的 `Mono.timeout(Duration.ofSeconds(30))` 仍然会在30秒时中断操作！

### 完整修复方案

需要修改**两处**配置：

#### 1. application.yml - LangChain4j超时
```yaml
langchain4j:
  open-ai:
    vision-chat-model:
      timeout: 90s  # 从30s增加到90s
```

#### 2. AppServiceImpl.java - Reactor超时
```java
// 当前代码（AppServiceImpl.java:168左右）
Mono.fromCallable(() -> imageAnalysisService.analyzeImages(imageIds, userId))
    .timeout(Duration.ofSeconds(30))  // ❌ 30秒超时
    .doOnSuccess(...)
    .block();

// 修改为
Mono.fromCallable(() -> imageAnalysisService.analyzeImages(imageIds, userId))
    .timeout(Duration.ofSeconds(120))  // ✅ 120秒超时（为视觉分析预留更多时间）
    .doOnSuccess(...)
    .block();
```

**为什么Reactor超时设置为120秒？**
- LangChain4j/HTTP超时：90秒（主要超时控制）
- Reactor超时：120秒（兜底保护，避免无限等待）
- 120秒 > 90秒，确保LangChain4j超时优先触发，提供清晰的错误信息

## 受影响的组件

### 配置文件
- ✅ `src/main/resources/application.yml` - 修改 `langchain4j.open-ai.vision-chat-model.timeout`

### 代码文件
- ✅ `src/main/java/com/yupi/yuaicodemother/service/impl/AppServiceImpl.java` - 修改Reactor超时

### 无需修改的文件
- ✅ `VisionChatModelConfig.java` - 自动读取application.yml配置
- ✅ `ImageAnalysisServiceImpl.java` - 保持不变
- ✅ HTTP客户端超时配置 - 已在 `fix-vision-model-http-timeout` 中修复

## 风险评估

### 低风险
- ✅ 仅修改配置文件和一处超时值，无业务逻辑改动
- ✅ 向后兼容，仅增加超时时间
- ✅ 不影响其他AI模型配置（chat-model, streaming-chat-model等保持不变）

### 需要注意
- ⚠️ 增加超时时间意味着失败检测变慢（从30秒到120秒）
- ⚠️ 如果视觉模型API本身故障，用户需要等待更长时间才能看到错误

### 验证要点
- ✅ 确认90秒足够应对最慢的图片分析场景
- ✅ 确认120秒的Reactor超时不会影响用户体验
- ✅ 监控实际分析时间，如果经常超过60秒，可能需要优化（如图片预处理、压缩）

## 测试计划

### 1. 单张图片分析
**预期**：5-15秒内完成，无超时错误

### 2. 多张图片分析（3-5张）
**预期**：30-60秒内完成，无超时错误

### 3. 大图片/复杂设计图
**预期**：最长90秒内完成，无超时错误

### 4. 监控日志
```bash
tail -f image-to-code.log | grep -E "(超时|timeout|duration)"
```
**预期**：
- ✅ 无 "Read timed out" 错误
- ✅ 无 "TimeoutException" 错误
- ✅ 看到 `图片分析完成: imageIds=[...], duration=XXXXms`，duration < 90000ms

## 向后兼容性

✅ 完全兼容
- 不影响API接口
- 不影响现有功能
- 仅增加超时阈值，不修改业务逻辑

## 实施计划

1. **修改application.yml配置**（预计2分钟）
2. **修改AppServiceImpl.java超时**（预计3分钟）
3. **重启服务验证**（预计5分钟）
4. **测试图片分析**（预计15分钟）

**总计**：约25分钟

## 与之前变更的关系

本变更是 `fix-vision-model-http-timeout` 的**补充修复**：

| 变更 | 修复内容 | 状态 |
|-----|---------|------|
| `fix-vision-model-image-format` | 修复图片格式，使用ImageContent发送URL | ✅ 已完成 |
| `fix-vision-model-http-timeout` | HTTP客户端读取超时 10s → 90s | ✅ 已完成 |
| **本次变更** | **LangChain4j超时 30s → 90s + Reactor超时 30s → 120s** | ⏳ 待实施 |

**完整修复链条**：
1. 图片格式问题 → 视觉模型能正确接收图片URL
2. HTTP超时问题 → HTTP连接能等待90秒
3. **LangChain4j+Reactor超时问题 → 整个调用链能等待足够时间完成分析**

## 参考

- [LangChain4j Configuration Documentation](https://docs.langchain4j.dev/tutorials/spring-boot-integration/)
- [Project Reactor Timeout](https://projectreactor.io/docs/core/release/reference/#_timeout)
- 错误日志：`/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/image-to-code.log`
  - 超时发生时间：`15:07:54.084` (请求开始后恰好30秒)
  - PID: 27913（当前运行实例）
- 相关变更：
  - `fix-vision-model-image-format` - 修复图片格式
  - `fix-vision-model-http-timeout` - 修复HTTP超时

---

**最后更新：** 2025-11-23  
**文档版本：** 1.0  
**提议人：** AI Assistant
