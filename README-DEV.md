# 开发环境快速指南

## 🚀 启动开发服务器

```bash
./start-backend.sh
```

就这么简单！一个命令启动整个开发环境。

### ▶️ 启动前端（Vue + Vite）

```bash
./start-frontend.sh
```

前端会在 `http://localhost:8000` 启动，已通过 `vite.config.ts` 代理后端接口到 `http://localhost:8123`。

## 🌐 访问地址

- **应用首页**: http://localhost:8123/api
- **API文档**: http://localhost:8123/api/doc.html
- **健康检查**: http://localhost:8123/api/actuator/health
 - **前端站点**: http://localhost:8000

## 🧪 测试开发环境

```bash
./test-dev.sh
```

## 📝 开发流程

1. **启动服务**: `./start-backend.sh`
2. **启动前端**: `./start-frontend.sh`
2. **修改代码**: 编辑Java文件
3. **重启服务**: 按 `Ctrl+C` 停止，然后重新运行 `./start-backend.sh`
4. **测试功能**: 使用 `./test-dev.sh` 或直接访问API

## ⚠️ 注意事项

- 修改代码后需要手动重启服务（按 `Ctrl+C` 停止，然后重新运行启动脚本）
- 确保MySQL和Redis服务正在运行
- 首次启动可能需要较长时间
 - 前端依赖首次可能会自动安装（需要 pnpm/npm/yarn）

## 🔧 故障排除

如果遇到问题，请查看 `DEVELOPMENT.md` 获取详细说明。
