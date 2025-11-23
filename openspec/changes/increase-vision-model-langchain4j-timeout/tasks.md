# 任务清单 - 增加视觉模型LangChain4j超时配置

## 变更ID
`increase-vision-model-langchain4j-timeout`

## 任务概览

本变更通过同步增加LangChain4j和Reactor层的超时配置，解决视觉模型图片分析在30秒时提前超时的问题。总计 **4 个任务**，预计25分钟完成。

---

## 任务列表

### 任务1：修改application.yml增加LangChain4j视觉模型超时

**负责人：** 待分配  
**预计时间：** 2分钟  
**状态：** ⏳ 待开始

**描述：**
在 `application.yml` 中将 `langchain4j.open-ai.vision-chat-model.timeout` 从 **30s** 增加到 **90s**。

**文件位置：**
- `src/main/resources/application.yml`

**具体修改：**

找到视觉模型配置段（约第138-147行）：

```yaml
# 视觉理解模型 - qwen3-vl-plus，用于图片识别和理解
vision-chat-model:
  base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
  api-key: sk-7a4041098c9b4ad3926e56807dfdb985
  model-name: qwen3-vl-plus
  max-tokens: 4096
  temperature: 0.1
  timeout: 30s  # ❌ 修改这一行
  log-requests: true
  log-responses: true
```

修改为：

```yaml
# 视觉理解模型 - qwen3-vl-plus，用于图片识别和理解
vision-chat-model:
  base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
  api-key: sk-7a4041098c9b4ad3926e56807dfdb985
  model-name: qwen3-vl-plus
  max-tokens: 4096
  temperature: 0.1
  timeout: 90s  # ✅ 从30s增加到90s，与HTTP客户端超时一致
  log-requests: true
  log-responses: true
```

**配置说明：**
- `timeout: 90s` - 与HTTP客户端读取超时保持一致
- 为图片分析预留充足时间（单张5-30s，多张最多90s）
- 不影响其他AI模型配置（chat-model, streaming-chat-model等保持不变）

**验收标准：**
- [ ] `langchain4j.open-ai.vision-chat-model.timeout` 已修改为 `90s`
- [ ] YAML语法正确，无缩进错误
- [ ] 其他配置项保持不变

---

### 任务2：修改AppServiceImpl.java增加Reactor超时

**负责人：** 待分配  
**预计时间：** 3分钟  
**状态：** ⏳ 待开始  
**依赖：** 无（可与任务1并行）

**描述：**
修改 `AppServiceImpl.chatToGenCodeWithImages()` 方法中的 Reactor `Mono.timeout()` 从 **30秒** 增加到 **120秒**。

**文件位置：**
- `src/main/java/com/yupi/yuaicodemother/service/impl/AppServiceImpl.java`

**具体修改：**

找到图片分析调用代码（约第168行）：

```java
Mono<String> imageAnalysisMono = Mono.fromCallable(() -> {
            log.info("调用视觉模型分析服务...");
            return imageAnalysisService.analyzeImages(imageIds, userId);
        })
        .timeout(Duration.ofSeconds(30))  // ❌ 修改这一行
        .doOnSuccess(result -> log.info("图片分析成功"))
        .doOnError(error -> log.error("图片分析失败: {}", error.getMessage(), error));
```

修改为：

```java
Mono<String> imageAnalysisMono = Mono.fromCallable(() -> {
            log.info("调用视觉模型分析服务...");
            return imageAnalysisService.analyzeImages(imageIds, userId);
        })
        .timeout(Duration.ofSeconds(120))  // ✅ 从30秒增加到120秒（兜底保护）
        .doOnSuccess(result -> log.info("图片分析成功"))
        .doOnError(error -> log.error("图片分析失败: {}", error.getMessage(), error));
```

**为什么是120秒而不是90秒？**
- LangChain4j超时：90秒（主要超时控制）
- Reactor超时：120秒（兜底保护，确保LangChain4j超时优先触发）
- 120秒 > 90秒，避免Reactor提前中断，让LangChain4j提供清晰的超时错误信息

**验收标准：**
- [ ] `Mono.timeout(Duration.ofSeconds(120))` 已修改
- [ ] 代码编译通过
- [ ] 日志输出逻辑保持不变

---

### 任务3：重启服务并验证配置生效

**负责人：** 待分配  
**预计时间：** 5分钟  
**状态：** ⏳ 待开始  
**依赖：** 任务1和任务2

**描述：**
重启服务，验证超时配置已生效。

**验证步骤：**

1. **停止当前服务：**
   ```bash
   # 查找当前运行的进程
   lsof -ti:8123
   
   # 停止服务
   kill <PID>
   ```

2. **重新启动：**
   ```bash
   mvn spring-boot:run
   # 或使用IDE重启
   ```

3. **检查启动日志：**
   - 确认应用成功启动
   - 无YAML解析错误
   - 无配置加载错误

4. **验证配置加载（可选）：**
   可以通过日志或调试确认LangChain4j使用了新的90秒超时配置。

**验收标准：**
- [ ] 服务成功重启
- [ ] 无配置加载错误
- [ ] 启动日志无YAML解析错误
- [ ] 应用可正常访问（http://localhost:8123/api）

---

### 任务4：测试图片分析功能，验证超时问题已解决

**负责人：** 待分配  
**预计时间：** 15分钟  
**状态：** ⏳ 待开始  
**依赖：** 任务3

**描述：**
实际测试图片分析功能，验证不再出现30秒超时错误。

**测试场景：**

#### 场景1：单张图片分析（快速场景）
```bash
# 上传一张标准大小的图片（<2MB）
# 前端操作：上传图片 → 创建应用 → 生成代码
```

**预期结果：**
- ✅ 图片分析成功完成（5-30秒）
- ✅ 返回图片分析内容（如："这是一个登录页面..."）
- ✅ 无超时错误（不会在30秒时中断）
- ✅ 日志显示：
  ```
  开始分析 1 张图片...
  调用视觉模型分析图片，imageIds=[...], imageCount=1, contentCount=2
  图片分析成功
  图片分析完成: imageIds=[...], duration=XXXXms  (duration < 30000ms)
  ```

#### 场景2：单张图片分析（慢速场景，触发30-90秒等待）
```bash
# 上传一张大图片或复杂设计图
# 观察是否能在30秒后继续等待
```

**预期结果：**
- ✅ 图片分析成功完成（可能需要30-90秒）
- ✅ **关键验证**：超过30秒后不会中断，继续等待到完成或90秒
- ✅ 无 "Read timed out" 错误
- ✅ 日志显示 duration 可能在 30000-90000ms 之间

#### 场景3：多张图片分析（压力测试）
```bash
# 上传3-5张图片，触发批量分析
```

**预期结果：**
- ✅ 所有图片分析成功（30-90秒）
- ✅ 无超时错误
- ✅ 分析结果包含所有图片的设计要素

#### 场景4：监控超时日志
```bash
# 实时监控日志，确认无超时警告
tail -f /Users/zhangyaohuang/Desktop/ai/code/ai-code-generator-java/image-to-code.log | grep -i -E "(timeout|超时|duration)"
```

**预期结果：**
- ✅ 无 "Read timed out" 错误
- ✅ 无 "TimeoutException" 日志
- ✅ 看到成功日志：`图片分析完成: imageIds=[...], duration=XXXXms`
- ✅ duration值在合理范围内（5000-90000ms）

**如果仍然超时：**
1. 检查是否在90秒时超时（LangChain4j超时）
2. 检查是否在120秒时超时（Reactor超时）
3. 如果是，可能需要：
   - 检查图片大小（建议<5MB）
   - 检查网络连接（ping dashscope.aliyuncs.com）
   - 考虑进一步增加超时到120s（但通常不需要）

**验收标准：**
- [ ] 单张图片分析成功，duration < 30秒
- [ ] 单张大图片分析成功，即使超过30秒也不中断
- [ ] 多张图片分析成功，duration < 90秒
- [ ] 日志无 "Read timed out" 或 "TimeoutException" 错误
- [ ] 图片分析结果正确（包含设计要素描述）

---

## 任务依赖关系图

```
任务1（修改application.yml）  ┐
                            ├─ 可并行执行
任务2（修改AppServiceImpl.java）┘
         ↓
任务3（重启验证）
         ↓
任务4（测试图片分析）
```

---

## 时间估算

- **任务1（修改application.yml）：** 2分钟
- **任务2（修改AppServiceImpl.java）：** 3分钟
- **任务3（重启验证）：** 5分钟
- **任务4（测试验证）：** 15分钟
- **总计：** ~25分钟

---

## 验收标准（整体）

### 功能验收
- [ ] 图片分析成功完成，无30秒超时错误
- [ ] 单张图片分析时间：5-30秒
- [ ] 多张图片分析时间：30-90秒
- [ ] 分析结果准确包含图片设计要素

### 配置验收
- [ ] `application.yml` 中 `langchain4j.open-ai.vision-chat-model.timeout` 为 `90s`
- [ ] `AppServiceImpl.java` 中 `Mono.timeout(Duration.ofSeconds(120))`
- [ ] 代码编译通过
- [ ] YAML语法正确

### 日志验收
- [ ] 无 "Read timed out" 错误（HTTP层）
- [ ] 无 30秒时的 "TimeoutException" 错误（LangChain4j层）
- [ ] 无 30秒时的 "TimeoutException" 错误（Reactor层）
- [ ] 图片分析日志正常（显示duration和contentCount）

---

## 回滚方案

如果90秒超时仍然不够（极少情况），可以：

1. **进一步增加超时时间：**
   ```yaml
   # application.yml
   langchain4j:
     open-ai:
       vision-chat-model:
         timeout: 120s  # 增加到120秒
   ```
   
   ```java
   // AppServiceImpl.java
   .timeout(Duration.ofSeconds(180))  # 增加到180秒
   ```

2. **完全回滚到修改前：**
   - 恢复 `application.yml` 中 `timeout: 30s`
   - 恢复 `AppServiceImpl.java` 中 `timeout(Duration.ofSeconds(30))`
   - 重启服务
   
   **注意**：回滚会导致问题复现，仅用于紧急情况。

---

## 常见问题

### Q1: 为什么LangChain4j超时设置为90秒，而Reactor超时设置为120秒？

**A:** 超时分层设计：
- **LangChain4j超时（90s）**：主要超时控制，与HTTP客户端超时一致
- **Reactor超时（120s）**：兜底保护，确保LangChain4j超时优先触发，避免Reactor提前中断
- 120s > 90s，让LangChain4j提供更清晰的超时错误信息（而不是Reactor的超时错误）

### Q2: 90秒会不会太长？用户体验不好？

**A:** 权衡考虑：
- **必要性**：Qwen VL分析图片确实需要30-90秒（下载图片→视觉处理→生成分析）
- **用户体验**：大多数情况下5-30秒完成，90秒只是上限
- **替代方案**：未来可以考虑异步分析 + 进度提示，但当前是同步阻塞等待

### Q3: 这个配置会影响其他AI模型吗？

**A:** 不会：
- 只修改 `vision-chat-model.timeout`，不影响其他模型
- `chat-model`（代码生成）、`streaming-chat-model`、`reasoning-chat-model` 等保持不变
- 其他模型通常5-15秒完成，不需要90秒超时

### Q4: HTTP超时（90s）、LangChain4j超时（90s）、Reactor超时（120s），哪个会先触发？

**A:** 正常情况下的超时顺序：
1. **LangChain4j超时（90s）** - 最先触发，因为它包裹在HTTP客户端外层
2. **HTTP超时（90s）** - 理论上同时，但LangChain4j会先检测到并抛出异常
3. **Reactor超时（120s）** - 兜底保护，只有在LangChain4j没有正常工作时才会触发

**实际表现**：
- 图片分析在90秒内完成 → ✅ 成功
- 图片分析超过90秒 → ❌ LangChain4j TimeoutException（清晰的错误信息）
- LangChain4j失效 → ❌ Reactor TimeoutException（120秒）

---

**最后更新：** 2025-11-23  
**文档版本：** 1.0
