#!/bin/bash

# 前端（Vite + Vue 3）开发环境启动脚本
echo "🚀 启动前端开发环境..."

# 进入前端项目目录
FRONTEND_DIR="yu-ai-code-mother-frontend"
if [ ! -d "$FRONTEND_DIR" ]; then
  echo "❌ 未找到前端目录：$FRONTEND_DIR"
  exit 1
fi

cd "$FRONTEND_DIR" || exit 1

# 检查 Node 版本
echo "Node 版本:"
if command -v node >/dev/null 2>&1; then
  node -v
else
  echo "❌ 未检测到 Node，请先安装 Node.js (推荐 18+/20+)"
  exit 1
fi

# 选择包管理器（优先 pnpm -> npm -> yarn）
if command -v pnpm >/dev/null 2>&1; then
  PM="pnpm"
elif command -v npm >/dev/null 2>&1; then
  PM="npm"
elif command -v yarn >/dev/null 2>&1; then
  PM="yarn"
else
  echo "❌ 未检测到包管理器（pnpm/npm/yarn），请安装其一后重试"
  exit 1
fi
echo "使用包管理器：$PM"

# Vite 默认端口
PORT=5173
echo "检查端口 $PORT 是否被占用..."
PID=$(lsof -ti:$PORT)
if [ ! -z "$PID" ]; then
  echo "发现端口 $PORT 被进程 $PID 占用，正在终止..."
  kill -9 $PID
  sleep 2
  echo "进程已终止"
else
  echo "端口 $PORT 未被占用"
fi

# 安装依赖（仅在缺失时）
if [ ! -d "node_modules" ]; then
  echo "📦 安装依赖..."
  if [ "$PM" = "pnpm" ]; then
    pnpm install --prefer-offline --frozen-lockfile || pnpm install
  elif [ "$PM" = "npm" ]; then
    if [ -f "../package-lock.json" ] || [ -f "package-lock.json" ]; then
      npm ci || npm install
    else
      npm install
    fi
  else
    yarn install --frozen-lockfile || yarn install
  fi
else
  echo "✅ 依赖已安装，跳过"
fi

# 启动开发服务器
echo "启动前端开发服务器（Vite）..."
if [ "$PM" = "pnpm" ]; then
  pnpm run dev
elif [ "$PM" = "npm" ]; then
  npm run dev
else
  yarn dev
fi

echo ""
echo "✅ 前端开发服务器已启动！"
echo "🌐 访问地址: http://localhost:$PORT"
echo "🔁 已代理后端接口: /api -> http://localhost:8123"
echo ""
echo "💡 提示：修改前端代码将自动热更新，如遇端口占用可重试此脚本"


