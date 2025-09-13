#!/bin/bash

echo "🛑 停止 Yu AI Code Mother 项目（本地模式）..."

# 停止后端服务
if [ -f ".backend.pid" ]; then
    BACKEND_PID=$(cat .backend.pid)
    if kill -0 $BACKEND_PID 2>/dev/null; then
        echo "⏹️  停止后端服务..."
        kill $BACKEND_PID
    fi
    rm -f .backend.pid
fi

# 停止前端服务
if [ -f ".frontend.pid" ]; then
    FRONTEND_PID=$(cat .frontend.pid)
    if kill -0 $FRONTEND_PID 2>/dev/null; then
        echo "⏹️  停止前端服务..."
        kill $FRONTEND_PID
    fi
    rm -f .frontend.pid
fi

# 检查是否还有相关进程运行
BACKEND_PROCESSES=$(ps aux | grep "nest start\|node" | grep -v grep | awk '{print $2}')
if [ -n "$BACKEND_PROCESSES" ]; then
    echo "🧹 清理残留的后端进程..."
    echo $BACKEND_PROCESSES | xargs kill -9 2>/dev/null
fi

FRONTEND_PROCESSES=$(ps aux | grep "vite\|npm" | grep -v grep | awk '{print $2}')
if [ -n "$FRONTEND_PROCESSES" ]; then
    echo "🧹 清理残留的前端进程..."
    echo $FRONTEND_PROCESSES | xargs kill -9 2>/dev/null
fi

echo "✅ 所有服务已停止！"