# Yu AI Code Mother - Docker 部署指南

## 📋 项目简介

Yu AI Code Mother 是一个基于 AI 的代码生成平台，包含：
- **前端**: Vue 3 + TypeScript + Ant Design Vue
- **后端**: Spring Boot 3 + MyBatis-Flex + Redis
- **数据库**: MySQL 8.0
- **缓存**: Redis 7

## 🚀 快速启动

### 前置要求

- Docker 20.0+
- Docker Compose 2.0+
- 至少 4GB 可用内存

### 一键启动

```bash
# 给启动脚本执行权限
chmod +x start.sh

# 启动所有服务
./start.sh
```

### 手动启动

```bash
# 停止并清理已存在的容器
docker-compose down -v

# 构建并启动所有服务
docker-compose up --build -d

# 查看服务状态
docker-compose ps

# 查看日志
docker-compose logs -f
```

## 🌐 访问地址

启动成功后，可以通过以下地址访问：

- **前端应用**: http://localhost:3000
- **后端API**: http://localhost:8123/api
- **API文档**: http://localhost:8123/api/doc.html
- **健康检查**: http://localhost:8123/api/actuator/health

## 📊 服务架构

```
┌─────────────────┐    ┌─────────────────┐
│   Frontend      │    │   Backend       │
│   (Vue + Nginx) │────│   (Spring Boot) │
│   Port: 3000    │    │   Port: 8123    │
└─────────────────┘    └─────────────────┘
         │                       │
         └───────────────────────┼─────────────────┐
                                 │                 │
                    ┌─────────────────┐  ┌─────────────────┐
                    │     MySQL       │  │     Redis       │
                    │   Port: 3306    │  │   Port: 6379    │
                    └─────────────────┘  └─────────────────┘
```

## 🛠 常用命令

### 查看服务状态
```bash
docker-compose ps
```

### 查看日志
```bash
# 查看所有服务日志
docker-compose logs -f

# 查看特定服务日志
docker-compose logs -f backend
docker-compose logs -f frontend
docker-compose logs -f mysql
docker-compose logs -f redis
```

### 重启服务
```bash
# 重启所有服务
docker-compose restart

# 重启特定服务
docker-compose restart backend
```

### 停止服务
```bash
# 停止所有服务
docker-compose down

# 停止并删除数据卷
docker-compose down -v
```

### 进入容器
```bash
# 进入后端容器
docker-compose exec backend bash

# 进入前端容器
docker-compose exec frontend sh

# 进入 MySQL 容器
docker-compose exec mysql mysql -u root -p
```

## 🔧 配置说明

### 环境变量

主要环境变量在 `docker-compose.yml` 中配置：

- **MySQL**:
  - `MYSQL_ROOT_PASSWORD`: root 用户密码 (123456)
  - `MYSQL_DATABASE`: 数据库名称 (yu_ai_code_mother)

- **Backend**:
  - `SPRING_PROFILES_ACTIVE`: 激活的配置文件 (docker)
  - `SPRING_DATASOURCE_URL`: 数据库连接地址
  - `SPRING_REDIS_HOST`: Redis 主机地址

### 端口映射

- **3000**: 前端应用
- **8123**: 后端 API
- **3306**: MySQL 数据库
- **6379**: Redis 缓存

### 数据持久化

- `mysql_data`: MySQL 数据目录
- `redis_data`: Redis 数据目录
- `./logs`: 应用日志目录

## 🐛 故障排除

### 1. 端口冲突
如果端口被占用，修改 `docker-compose.yml` 中的端口映射：
```yaml
ports:
  - "3001:3000"  # 前端改为 3001
  - "8124:8123"  # 后端改为 8124
```

### 2. 内存不足
确保 Docker 有足够的内存分配（建议 4GB+）

### 3. 服务启动失败
查看具体服务的日志：
```bash
docker-compose logs backend
```

### 4. 数据库连接失败
检查 MySQL 服务是否正常启动：
```bash
docker-compose exec mysql mysqladmin ping -h localhost
```

### 5. 前端无法访问后端
检查网络连接和代理配置：
```bash
docker-compose exec frontend curl http://backend:8123/api/actuator/health
```

## 📝 开发说明

### 本地开发

如果需要本地开发，可以只启动数据库和缓存：

```bash
# 只启动 MySQL 和 Redis
docker-compose up mysql redis -d

# 本地启动后端
./mvnw spring-boot:run

# 本地启动前端
cd yu-ai-code-mother-frontend
pnpm dev
```

### 重新构建镜像

```bash
# 重新构建所有镜像
docker-compose build --no-cache

# 重新构建特定服务镜像
docker-compose build --no-cache backend
```

## 📞 技术支持

如果遇到问题，请检查：
1. Docker 和 Docker Compose 版本
2. 系统资源使用情况
3. 端口占用情况
4. 服务日志信息

---

🎉 **祝您使用愉快！**