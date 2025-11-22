# 阿里云百炼 API 配置和故障排查指南

## 📋 概述

本文档介绍如何配置和排查阿里云百炼多模态大模型 API 的常见问题。

## 🔧 配置说明

### 1. 获取 API Key

1. 访问 [阿里云百炼控制台](https://bailian.console.aliyun.com/)
2. 登录阿里云账号
3. 进入"API-KEY管理"页面
4. 创建或查看已有的 API Key

### 2. 配置项目

在 `application.yml` 或 `application-dev.yml` 中配置：

```yaml
# 阿里云百炼配置
langchain4j:
  dashscope:
    api-key: ${DASHSCOPE_API_KEY:your-api-key-here}
    chat-model:
      model-name: qwen-plus  # 文本对话模型
    streaming-chat-model:
      model-name: qwen-plus  # 文本对话模型（流式）
```

### 3. 环境变量配置

**方式 1：IDEA 运行配置**

1. 打开 Run -> Edit Configurations
2. 在 Environment variables 中添加：
   ```
   DASHSCOPE_API_KEY=sk-xxxxxxxxxxxxxxxxxx
   ```

**方式 2：系统环境变量**

```bash
# macOS/Linux
export DASHSCOPE_API_KEY=sk-xxxxxxxxxxxxxxxxxx

# Windows
set DASHSCOPE_API_KEY=sk-xxxxxxxxxxxxxxxxxx
```

**方式 3：直接在配置文件中**（不推荐，会暴露密钥）

```yaml
langchain4j:
  dashscope:
    api-key: sk-xxxxxxxxxxxxxxxxxx
```

## ⚠️ 常见错误及解决方案

### 错误 1: 账户欠费（Arrearage）

**错误信息：**
```
InvalidRequestException: {"error":{"code":"Arrearage","message":"Access denied, please make sure your account is in good standing."}}
```

**原因：**
- 阿里云账户余额不足或欠费
- API 调用额度已用完

**解决方案：**

1. **检查账户余额**
   - 登录 [阿里云控制台](https://home.console.aliyun.com/)
   - 查看右上角账户余额
   - 进入"费用中心" -> "账户总览"

2. **充值账户**
   - 点击"充值"按钮
   - 选择充值金额（建议至少 100 元）
   - 完成支付

3. **检查 API 额度**
   - 进入 [百炼控制台](https://bailian.console.aliyun.com/)
   - 查看"用量统计"
   - 检查是否超出免费额度

4. **等待生效**
   - 充值后等待 1-2 分钟
   - 重新调用 API 测试

### 错误 2: API Key 无效

**错误信息：**
```
InvalidRequestException: {"error":{"code":"InvalidApiKey","message":"Invalid API-key provided"}}
```

**解决方案：**

1. 检查 API Key 是否正确
2. 确认环境变量已设置
3. 重新生成 API Key
4. 重启应用服务

### 错误 3: 模型调用超时

**错误信息：**
```
timeout | timed out
```

**解决方案：**

1. **检查网络连接**
   ```bash
   ping dashscope.aliyuncs.com
   ```

2. **增加超时时间**（在配置文件中）
   ```yaml
   langchain4j:
     dashscope:
       timeout: 120  # 增加到 120 秒
   ```

3. **重试机制**
   - 前端会自动提示用户重试
   - 可以手动点击重新发送

### 错误 4: 图片 URL 访问失败

**错误信息：**
```
ImageProcessingException: 图片URL必须是完整的HTTP/HTTPS地址
```

**解决方案：**

1. **检查图片 URL 格式**
   - 必须是完整的 HTTP/HTTPS URL
   - 示例：`https://example.com/image.jpg`

2. **检查服务器配置**
   - 确保 `app.base-url` 配置正确
   ```yaml
   app:
     base-url: http://localhost:8123  # 开发环境
     # base-url: https://your-domain.com  # 生产环境
   ```

3. **检查图片可访问性**
   - 在浏览器中直接访问图片 URL
   - 确保图片服务器允许跨域访问

## 💰 费用说明

### 按量计费

阿里云百炼采用按量计费模式：

| 模型 | 输入价格 | 输出价格 | 图片价格 |
|------|---------|---------|---------|
| qwen-plus | ¥0.004/1k tokens | ¥0.012/1k tokens | - |
| qwen-vl-max-2025-08-13 | ¥0.02/1k tokens | ¥0.02/1k tokens | ¥0.002/张 |

### 免费额度

新用户可能有免费试用额度，具体以阿里云官网为准。

### 成本优化建议

1. **合理使用图片数量**
   - 单次最多上传 5 张图片（系统限制）
   - 避免上传超大图片（建议 < 5MB）

2. **优化提示词**
   - 减少不必要的上下文
   - 使用更精确的描述

3. **监控用量**
   - 定期查看 API 调用统计
   - 设置费用告警

## 🔍 调试技巧

### 1. 查看后端日志

```bash
# 查看实时日志
tail -f logs/app.log

# 搜索错误日志
grep "ERROR" logs/app.log

# 搜索图片相关日志
grep "analyzeImages" logs/app.log
```

### 2. 测试 API 连接

创建测试脚本 `test-dashscope-api.sh`：

```bash
#!/bin/bash

API_KEY="your-api-key-here"

curl -X POST 'https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation' \
  -H "Authorization: Bearer $API_KEY" \
  -H 'Content-Type: application/json' \
  -d '{
    "model": "qwen-plus",
    "input": {
      "messages": [
        {
          "role": "user",
          "content": "你好"
        }
      ]
    }
  }'
```

运行测试：
```bash
chmod +x test-dashscope-api.sh
./test-dashscope-api.sh
```

### 3. 前端调试

打开浏览器开发者工具（F12）：

1. **查看网络请求**
   - Network 标签
   - 筛选 XHR/Fetch 请求
   - 查看请求和响应详情

2. **查看控制台日志**
   - Console 标签
   - 查看错误信息和堆栈跟踪

3. **查看 SSE 流**
   - Network 标签 -> EventStream
   - 实时查看 AI 生成内容

## ✅ 验证清单

部署前请检查：

- [ ] API Key 已正确配置
- [ ] 阿里云账户余额充足（建议 > 50 元）
- [ ] 网络可以访问 `dashscope.aliyuncs.com`
- [ ] 图片服务器配置正确
- [ ] 后端日志正常，无报错
- [ ] 前端可以正常上传和预览图片
- [ ] 测试文本对话功能正常
- [ ] 测试图片分析功能正常

## 📞 获取帮助

如果问题仍未解决：

1. **查看阿里云官方文档**
   - [百炼平台文档](https://help.aliyun.com/zh/model-studio/)
   - [API 参考文档](https://help.aliyun.com/zh/model-studio/developer-reference/api-reference)

2. **提交工单**
   - 登录阿里云控制台
   - 进入"工单"系统
   - 描述问题并提交

3. **联系开发者**
   - 查看项目 README
   - 提交 GitHub Issue

## 🔄 更新记录

- 2025-11-05: 添加账户欠费错误处理和友好提示
- 2025-11-05: 完善图片分析功能的异常处理
- 2025-11-05: 创建配置和故障排查文档
