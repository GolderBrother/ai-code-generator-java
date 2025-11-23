# 任务清单 - 修复视觉模型HTTP超时配置

## 变更ID
`fix-vision-model-http-timeout`

## 任务概览

本变更通过配置Spring HTTP客户端超时参数，解决视觉模型图片分析时的HTTP读取超时问题。总计 **3 个任务**，预计25分钟完成。

---

## 任务列表

### 任务1：修改application.yml添加HTTP客户端超时配置

**负责人：** 待分配  
**预计时间：** 5分钟  
**状态：** ⏳ 待开始

**描述：**
在`application.yml`中添加Spring HTTP客户端的连接和读取超时配置。

**文件位置：**
- `src/main/resources/application.yml`

**具体修改：**

在`spring`配置段添加HTTP客户端超时配置：

```yaml
spring:
  threads:
    virtual:
      enabled: true
  # 新增：HTTP客户端超时配置
  http:
    client:
      timeout:
        connect: 10s      # 连接超时：10秒
        read: 90s         # 读取超时：90秒（视觉模型图片分析需要）
```

**配置说明：**
- `connect-timeout: 10s` - HTTP连接建立超时（10秒足够建立HTTPS连接）
- `read-timeout: 90s` - HTTP响应读取超时（为图片分析预留充足时间）
  - 单张图片分析：5-30秒
  - 多张图片（最多10张）：可能需要60秒+
  - 90秒 = 安全系数3×

**注意事项：**
- 配置应添加在`spring`顶级key下，与`threads`、`datasource`等同级
- 保持YAML缩进正确（2空格缩进）
- 不要修改`langchain4j.open-ai.vision-chat-model.timeout`配置（保持30s不变）

**验收标准：**
- [ ] `application.yml`已添加`spring.http.client.timeout`配置
- [ ] `connect-timeout`设置为10s
- [ ] `read-timeout`设置为90s
- [ ] YAML语法正确，无缩进错误

---

### 任务2：重启服务并验证配置生效

**负责人：** 待分配  
**预计时间：** 5分钟  
**状态：** ⏳ 待开始  
**依赖：** 任务1

**描述：**
重启服务，验证HTTP超时配置已生效。

**验证步骤：**

1. **重启服务：**
   ```bash
   # 停止服务
   # 重新启动
   mvn spring-boot:run
   # 或使用IDE重启
   ```

2. **检查启动日志：**
   查找类似以下日志（Spring Boot会记录HTTP客户端配置）：
   ```
   ...HTTP client configured with connect-timeout: 10s, read-timeout: 90s...
   ```

3. **验证配置加载：**
   启动后，HTTP客户端应使用新的超时配置，不会再出现10秒左右的读取超时。

**验收标准：**
- [ ] 服务成功重启
- [ ] 无配置加载错误
- [ ] 启动日志无YAML解析错误

---

### 任务3：测试图片分析功能，验证超时问题已解决

**负责人：** 待分配  
**预计时间：** 15分钟  
**状态：** ⏳ 待开始  
**依赖：** 任务2

**描述：**
实际测试图片分析功能，验证不再出现"Read timed out"错误。

**测试场景：**

#### 场景1：单张图片分析
```bash
# 上传一张测试图片，触发图片分析
# 前端操作：上传图片 → 创建应用 → 生成代码
```

**预期结果：**
- ✅ 图片分析成功完成（5-30秒）
- ✅ 返回图片分析内容（如："这是一个登录页面..."）
- ✅ 无"Read timed out"错误
- ✅ 日志显示：`图片分析完成: imageIds=[...], duration=XXXXms`

#### 场景2：多张图片分析（压力测试）
```bash
# 上传3-5张图片，触发批量分析
```

**预期结果：**
- ✅ 所有图片分析成功（30-90秒）
- ✅ 无超时错误
- ✅ 分析结果包含所有图片的设计要素

#### 场景3：监控超时日志
```bash
# 查看日志，确认无超时警告
tail -f logs/application.log | grep -i timeout
```

**预期结果：**
- ✅ 无"Read timed out"错误
- ✅ 无"TimeoutException"日志
- ✅ Reactor层的30秒超时配置正常工作（如果图片分析真的超过30秒，应该看到Reactor超时，而非HTTP超时）

**如果仍然超时：**
1. 检查图片大小（建议<5MB）
2. 检查网络连接（ping dashscope.aliyuncs.com）
3. 考虑增加`read-timeout`到120s（但通常90s足够）

**验收标准：**
- [ ] 单张图片分析成功，无超时
- [ ] 多张图片分析成功，无超时
- [ ] 日志无"Read timed out"错误
- [ ] 图片分析结果正确（包含设计要素描述）

---

## 任务依赖关系图

```
任务1（修改配置）
  ↓
任务2（重启验证）
  ↓
任务3（测试图片分析）
```

---

## 时间估算

- **任务1（修改配置）：** 5分钟
- **任务2（重启验证）：** 5分钟
- **任务3（测试验证）：** 15分钟
- **总计：** ~25分钟

---

## 验收标准（整体）

### 功能验收
- [ ] 图片分析成功完成，无HTTP超时错误
- [ ] 单张图片分析时间：5-30秒
- [ ] 多张图片分析时间：30-90秒
- [ ] 分析结果准确包含图片设计要素

### 配置验收
- [ ] `application.yml`包含`spring.http.client.timeout`配置
- [ ] `connect-timeout: 10s`
- [ ] `read-timeout: 90s`
- [ ] YAML语法正确

### 日志验收
- [ ] 无"Read timed out"错误
- [ ] 无"TimeoutException"相关错误
- [ ] 图片分析日志正常（显示duration和contentCount）

---

## 回滚方案

如果90秒超时仍然不够（极少情况），可以：

1. **增加超时时间：**
   ```yaml
   spring:
     http:
       client:
         timeout:
           read: 120s  # 增加到120秒
   ```

2. **移除配置（回滚到默认值）：**
   删除`spring.http.client.timeout`配置段，重启服务。
   
   **注意**：回滚会导致问题复现，仅用于紧急情况。

---

## 常见问题

### Q1: 为什么不修改LangChain4j的timeout配置？

**A:** LangChain4j的`timeout: 30s`是整体超时控制，但底层HTTP客户端有独立的读取超时。两者需要同时配置：
- LangChain4j timeout（30s）- 已配置✅
- Spring HTTP client read-timeout（默认~10s）- **本次修复**✅

### Q2: 90秒会不会太长？

**A:** 不会，原因：
- 仅影响视觉模型API调用（其他API调用通常<10秒，不受影响）
- Qwen VL需要下载图片→视觉处理→生成分析，确实需要时间
- 如果真的超过30秒，Reactor层超时会兜底（AppServiceImpl的Mono.timeout(30s)）

### Q3: 这个配置会影响其他HTTP请求吗？

**A:** 会，但影响很小：
- Spring全局HTTP客户端超时增加到90秒
- 其他HTTP请求（如代码生成API）通常5-15秒完成，远低于90秒
- 即使某个请求意外变慢，90秒超时也能避免无限等待

---

**最后更新：** 2025-11-23  
**文档版本：** 1.0
