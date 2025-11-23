# 日志配置说明

## 概述

本项目使用 Logback 作为日志框架，已配置完善的日志输出策略。

## 日志文件位置

所有日志文件都保存在项目根目录的 `logs/` 文件夹中：

```
logs/
├── application.log          # 所有日志（按日期和大小滚动）
├── error.log               # 仅错误日志
├── ai-service.log          # AI 服务调用日志（LangChain4j、AI 相关）
└── business.log            # 业务逻辑日志（Controller、Service、Manager）
```

## 日志级别配置

### 开发环境（local/dev）
- **根日志级别**: DEBUG
- **业务包**: DEBUG（详细的业务调用信息）
- **AI 服务**: DEBUG（记录所有 AI 请求和响应）
- **第三方库**: INFO/WARN（减少噪音）

### 生产环境（prod）
- **根日志级别**: INFO
- **业务包**: DEBUG（保留关键业务信息）
- **AI 服务**: DEBUG（完整的 AI 调用链路）
- **第三方库**: INFO/WARN

## LangChain4j 日志配置

在 `application.yml` 中，所有 AI 模型都已启用请求/响应日志：

```yaml
langchain4j:
  open-ai:
    chat-model:
      log-requests: true   # 记录请求
      log-responses: true  # 记录响应
```

这些日志会输出到：
- **控制台**: 实时查看
- **ai-service.log**: AI 服务专用日志文件
- **application.log**: 完整日志归档

## 日志滚动策略

所有日志文件都采用以下滚动策略：

- **按大小滚动**: 单个文件最大 100MB
- **按时间滚动**: 每天创建新文件
- **历史保留**: 保留最近 30 天
- **总容量限制**: 
  - application.log: 10GB
  - error.log: 5GB
  - ai-service.log: 10GB
  - business.log: 10GB

## 日志格式

```
yyyy-MM-dd HH:mm:ss.SSS [线程名] 日志级别 类名 - 日志内容
```

示例：
```
2025-11-22 14:30:15.123 [http-nio-8123-exec-1] DEBUG c.y.y.service.impl.AppServiceImpl - 开始生成代码: appId=123
```

## 异步日志

为提高性能，所有文件日志都采用异步写入方式：
- **队列大小**: 512
- **丢弃策略**: 不丢弃任何日志（discardingThreshold=0）

## 如何查看日志

### 1. 实时查看所有日志
```bash
tail -f logs/application.log
```

### 2. 实时查看错误日志
```bash
tail -f logs/error.log
```

### 3. 实时查看 AI 调用日志
```bash
tail -f logs/ai-service.log
```

### 4. 查看业务日志
```bash
tail -f logs/business.log
```

### 5. 搜索特定内容
```bash
# 搜索包含 "错误" 的日志
grep "错误" logs/application.log

# 搜索特定时间段的日志
grep "2025-11-22 14:" logs/application.log
```

## 日志包分类

### AI 服务日志（ai-service.log）
- `dev.langchain4j.*` - LangChain4j 框架
- `com.yupi.yuaicodemother.ai.*` - AI 服务实现
- `com.yupi.yuaicodemother.langgraph4j.*` - LangGraph 工作流

### 业务日志（business.log）
- `com.yupi.yuaicodemother.controller.*` - 控制器层
- `com.yupi.yuaicodemother.service.*` - 服务层
- `com.yupi.yuaicodemother.manager.*` - 管理器层

## 重启后生效

修改日志配置后，需要重启应用才能生效：

```bash
# 停止后端
./stop-backend.sh

# 启动后端
./start-backend.sh
```

## 日志清理

日志会自动滚动和清理，但如果需要手动清理：

```bash
# 清理所有日志文件
rm -rf logs/*

# 清理 30 天前的日志
find logs/ -name "*.log.*" -mtime +30 -delete
```

## 生产环境建议

1. **日志监控**: 使用 ELK/Loki 等日志收集系统
2. **告警配置**: 对 ERROR 级别日志设置告警
3. **定期归档**: 将历史日志归档到对象存储
4. **磁盘监控**: 确保日志目录有足够空间

## 故障排查

### 问题：看不到 AI 调用日志
**检查项**:
1. 确认 `application.yml` 中 `log-requests: true` 和 `log-responses: true`
2. 检查 `logback-spring.xml` 中 `dev.langchain4j` 的日志级别是否为 DEBUG
3. 查看 `logs/ai-service.log` 文件

### 问题：日志文件过大
**解决方案**:
1. 调整 `maxFileSize` 减小单个文件大小
2. 减少 `maxHistory` 保留天数
3. 降低某些包的日志级别（如 DEBUG -> INFO）

### 问题：日志丢失
**检查项**:
1. 确认 `discardingThreshold=0`（不丢弃日志）
2. 检查磁盘空间是否充足
3. 查看是否有文件权限问题
