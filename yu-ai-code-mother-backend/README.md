# AI 零代码应用生成平台 - NestJS 后端

## 🚀 项目状态

### 📊 迁移进度总览

**总体完成度**: ~50%

#### ✅ 已完成的核心模块 (从代码结构检查)
1. **用户管理模块 (User)** - `/modules/user/`
2. **认证模块 (Auth)** - `/modules/auth/` 
3. **AI服务模块 (AI)** - `/modules/ai/`
4. **聊天历史模块 (ChatHistory)** - `/modules/chat-history/`
5. **积分系统模块 (Points)** - `/modules/points/`
6. **部署服务模块 (Deploy)** - `/modules/deploy/`
7. **版本管理模块 (Version)** - `/modules/version/`
8. **健康检查模块 (Health)** - `/modules/health/`

#### ❌ 缺失的核心模块
1. **静态资源模块 (StaticResource)** - 文件服务
2. **工作流SSE模块 (WorkflowSse)** - 流程控制
3. **限流控制 (RateLimit)** - 接口限流
4. **缓存管理 (Cache)** - 数据缓存
5. **异常处理 (Exception)** - 错误处理
6. **工具类 (Utils)** - 通用工具
7. **配置管理 (Config)** - 系统配置
8. **常量定义 (Constant)** - 常量管理

#### ⚠️ 需要进一步验证的模块
1. **应用管理模块 (App)** - 需要检查是否完整实现
2. **AI工作流 (LangGraph)** - 需要验证是否完整迁移

### 📈 详细统计
- **核心模块完成**: 8/10 (80%)
- **支撑模块完成**: 2/10 (20%) 

## 🔧 下一步开发计划

### 阶段1：基础设施完善
1. [ ] 实现静态资源模块 (文件上传下载)
2. [ ] 实现工作流SSE模块 (实时通信)
3. [ ] 配置完整的限流控制
4. [ ] 实现缓存管理系统
5. [ ] 完善异常处理机制

### 阶段2：核心功能优化  
1. [ ] 验证应用管理模块完整性
2. [ ] 完善AI工作流 (LangGraph集成)
3. [ ] 实现工具类模块
4. [ ] 配置管理系统优化

### 阶段3：测试与部署
1. [ ] 编写单元测试
2. [ ] 集成测试
3. [ ] 性能优化
4. [ ] 生产环境部署

## 🏗️ 项目结构
```
src/
├── modules/           # 业务模块
│   ├── ai/           # AI服务模块
│   ├── app/          # 应用管理模块 (待验证)
│   ├── auth/         # 认证模块
│   ├── chat-history/ # 聊天历史模块
│   ├── deploy/       # 部署服务模块
│   ├── health/       # 健康检查模块
│   ├── points/       # 积分系统模块
│   ├── user/         # 用户管理模块
│   └── version/      # 版本管理模块
├── config/           # 配置管理 (待完善)
└── database/         # 数据库相关
```

## 🚀 快速开始

### 📋 环境配置

```bash
# 1. 复制环境配置文件
cp .env.example .env.development

# 2. 编辑配置文件，设置数据库和AI服务密钥
# 主要配置项：
# - DEEPSEEK_API_KEY: DeepSeek API密钥（推荐，与Java项目一致）
# - DB_PASSWORD: 数据库密码（默认: 123456）
# - REDIS配置（默认使用本地Redis）

# 3. 安装依赖
npm install
```

### 🎯 启动方式

#### 开发环境启动
```bash
# 开发模式（推荐）- 支持热重载
npm run dev

# 调试模式 - 支持调试
npm run dev:debug

# 原开发模式（保留兼容）
npm run start:dev
```

#### 生产环境启动
```bash
# 构建并启动生产服务器
npm run start

# 仅构建项目
npm run build

# 启动已构建的生产服务器
npm run start:prod
```

#### Docker 容器化启动
```bash
# 构建Docker镜像
npm run docker:build

# 运行Docker容器
npm run docker:run

# 使用Docker Compose启动完整环境（数据库+Redis+应用）
npm run docker:compose
```

#### 测试和质量检查
```bash
# 运行所有测试
npm test

# 运行E2E端到端测试
npm run test:e2e

# 代码格式化
npm run format

# 代码检查和修复
npm run lint

# 类型检查
npm run typecheck
```

### 📊 环境变量配置

主要环境变量说明（完整配置见 `.env.example`）：

```bash
# ========== 数据库配置 ==========
DB_HOST=localhost
DB_PORT=3306
DB_USERNAME=root
DB_PASSWORD=123456
DB_DATABASE=yu_ai_code_mother

# ========== Redis配置 ==========
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_PASSWORD=

# ========== AI服务配置 ==========
# 主要使用DeepSeek（与Java项目一致）
AI_MODEL_PROVIDER=deepseek
DEEPSEEK_API_KEY=your_deepseek_api_key
DEEPSEEK_BASE_URL=https://api.deepseek.com
DEEPSEEK_MODEL=deepseek-chat

# ========== 服务器配置 ==========
PORT=8123
NODE_ENV=development
API_PREFIX=/api
```

### 🎯 推荐启动流程

```bash
# 1. 安装依赖
npm install

# 2. 配置环境（使用DeepSeek，与Java项目一致）
cp .env.example .env.development
# 编辑 .env.development，设置 DEEPSEEK_API_KEY 和 DB_PASSWORD

# 3. 启动开发服务器（推荐方式）
npm run dev

# 4. 访问API文档
# http://localhost:8123/api/docs
```

### 🔧 故障排除

1. **端口冲突**：如果8123端口被占用，修改 `PORT` 环境变量
2. **数据库连接失败**：检查MySQL服务是否启动，密码是否正确
3. **Redis连接失败**：检查Redis服务是否启动
4. **AI服务错误**：检查API密钥是否正确，网络是否通畅

### 📦 生产部署

```bash
# 1. 构建生产版本
npm run build

# 2. 设置生产环境变量
cp .env.example .env.production
# 编辑 .env.production 配置生产环境参数

# 3. 启动生产服务器
npm run start:prod

# 或使用PM2启动
npm install -g pm2
pm2 start dist/main.js --name "yu-ai-backend"
```

## 📝 技术栈
- **框架**: NestJS 10.x
- **语言**: TypeScript 5.x
- **数据库**: MySQL + TypeORM
- **缓存**: Redis + ioredis
- **AI框架**: LangChain.js
- **认证**: Session + Redis

## 🔗 相关文档
- [迁移技术方案](./迁移技术方案.md)
- [API接口文档](http://localhost:3000/api/docs) (开发时可用)

---

*最后更新: 2025-09-12*