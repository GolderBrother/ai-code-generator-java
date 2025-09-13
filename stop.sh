#!/bin/bash

echo "🛑 停止 Yu AI Code Mother 项目..."

# 检查 Docker 是否运行
if ! docker info > /dev/null 2>&1; then
    echo "❌ Docker 未运行，无需停止"
    exit 0
fi

# 停止所有容器并清理资源
echo "🧹 停止并清理容器..."
docker compose down -v

echo ""
echo "✅ 服务已停止！"
echo ""
echo "📝 重新启动服务："
echo "   ./start.sh"
echo ""
echo "🗑️  彻底清理（包括镜像和网络）："
echo "   docker compose down -v --rmi all --remove-orphans"