# 修复视觉模型HTTP超时配置

## 变更ID
`fix-vision-model-http-timeout`

## 状态
🚧 提议中 (Proposed)

## 提议日期
2025-11-23

## 概述

在修复图片格式问题后，视觉模型现在能正确接收图片URL，但出现了新的HTTP读取超时错误。根本原因是LangChain4j的`timeout`配置（30秒）仅控制整体超时，而底层Spring RestClient的HTTP读取超时使用了默认值（通常为10秒），导致在图片分析过程中超时。

## 问题陈述

### 当前错误

```
dev.langchain4j.exception.TimeoutException: I/O error on POST request for 
https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions: Read timed out

Caused by: java.net.SocketTimeoutException: Read timed out
```

### 根本原因

LangChain4j 1.1.0使用`langchain4j-http-client-spring-restclient`，其HTTP客户端超时配置有两层：

1. **LangChain4j层超时** (`VisionChatModelConfig.timeout = "30s"`) - 已配置✅
2. **Spring RestClient HTTP读取超时** - **未配置**❌，使用默认值（约10秒）

当Qwen VL分析图片时（下载图片→视觉处理→生成分析结果），可能需要15-30秒，超过了HTTP客户端的默认读取超时。

### 为什么之前没有超时？

修复图片格式问题之前，Qwen VL无法加载图片，快速返回错误消息（"无法访问图片..."），不会触发超时。现在能正确分析图片，耗时更长，暴露了HTTP超时配置不足的问题。

## 解决方案

### 技术方案

在`application.yml`中添加Spring HTTP客户端超时配置：

```yaml
spring:
  threads:
    virtual:
      enabled: true
  http:
    client:
      timeout:
        connect: 10s      # 连接超时：10秒
        read: 90s         # 读取超时：90秒（足够图片分析）
```

**配置说明：**
- `connect-timeout`: 连接建立超时（10秒足够）
- `read-timeout`: 读取响应超时（90秒，为图片分析预留充足时间）

### 为什么选择90秒？

- Qwen VL图片分析实测耗时：5-30秒
- 多张图片（最多10张）可能需要更长时间
- 网络波动预留时间
- 90秒 = 30秒（单张图片）× 3（安全系数）

### 备选方案：仅为Vision Model配置独立HTTP客户端

创建自定义`HttpClient` Bean：

```java
@Bean
public HttpClient visionHttpClient() {
    return HttpClients.custom()
        .setDefaultRequestConfig(RequestConfig.custom()
            .setConnectTimeout(10, TimeUnit.SECONDS)
            .setResponseTimeout(90, TimeUnit.SECONDS)
            .build())
        .build();
}
```

**不推荐理由**：
- 更复杂，需要修改VisionChatModelConfig构建逻辑
- 全局配置更简单，且不影响其他HTTP请求（其他请求通常很快）

## 受影响的组件

### 配置文件
- `src/main/resources/application.yml` - 添加`spring.http.client.timeout`配置

### 无需修改的文件
- ✅ `VisionChatModelConfig.java` - 保持不变
- ✅ `ImageAnalysisServiceImpl.java` - 保持不变
- ✅ Reactor超时配置（AppServiceImpl中的30秒超时）- 保持不变

## 风险评估

### 低风险
- ✅ 仅修改配置文件，无代码改动
- ✅ 不影响其他HTTP请求（如代码生成API调用，通常<10秒）
- ✅ 向后兼容，仅增加超时时间

### 需要验证
- ⚠️ 确认90秒足够应对最慢的图片分析场景
- ⚠️ 确认不会影响其他Spring HTTP客户端使用

## 测试计划

1. **单张图片分析**：验证5-15秒内完成，无超时
2. **多张图片分析**（3-5张）：验证30-60秒内完成，无超时
3. **大图片分析**：上传大尺寸图片，验证不超过90秒
4. **正常代码生成**：确认其他API调用不受影响

## 向后兼容性

✅ 完全兼容
- 不影响API接口
- 不影响现有功能
- 仅增加HTTP超时阈值

## 实施计划

1. **修改配置文件**（预计5分钟）
2. **重启服务验证**（预计5分钟）
3. **测试图片分析**（预计15分钟）

**总计**：约25分钟

## 参考

- [Spring Boot HTTP Client Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/io.html#io.rest-client)
- 错误日志：`/Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/image-to-code.log`
- Stack trace: `java.net.SocketTimeoutException: Read timed out`

---

**最后更新：** 2025-11-23  
**文档版本：** 1.0  
**提议人：** AI Assistant
