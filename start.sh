#!/bin/bash

echo "🚀 启动 Yu AI Code Mother 项目..."

# 检查 Docker 是否运行
if ! docker info > /dev/null 2>&1; then
    echo "❌ Docker 未运行，请先启动 Docker"
    exit 1
fi

# 检查 docker compose 是否可用
if ! docker compose version &> /dev/null; then
    echo "❌ docker compose 不可用，请升级 Docker 到最新版本"
    exit 1
fi

# 停止并删除已存在的容器
echo "🧹 清理已存在的容器..."
docker compose down -v

# 构建并启动基础服务（MySQL 和 Redis）
echo "🔨 构建并启动基础服务..."
docker compose up --build -d mysql redis

# 等待基础服务启动
echo "⏳ 等待基础服务启动..."
sleep 20

# 初始化数据库
echo "🗄️ 初始化数据库..."
docker exec -i yu-ai-mysql mysql -u root -p123456 yu_ai_code_mother < sql/create_table.sql 2>/dev/null || echo "基础表已存在，跳过创建..."
docker exec -i yu-ai-mysql mysql -u root -p123456 yu_ai_code_mother < sql/add_points_tables.sql 2>/dev/null || echo "积分表已存在，跳过创建..."
docker exec -i yu-ai-mysql mysql -u root -p123456 yu_ai_code_mother < sql/init_data.sql 2>/dev/null || echo "初始化数据已存在，跳过..."

# 启动应用服务（后端和前端）
echo "🚀 启动应用服务..."
docker compose up -d backend frontend

# 等待应用服务启动
echo "⏳ 等待应用服务启动..."
sleep 15

# 检查服务状态
echo "📊 检查服务状态..."
docker compose ps

echo ""
echo "✅ 服务启动完成！"
echo ""
echo "🌐 访问地址："
echo "   前端: http://localhost:3000"
echo "   后端: http://localhost:8123/api"
echo "   API文档: http://localhost:8123/api/doc.html"
echo ""
echo "📝 查看日志："
echo "   docker compose logs -f [service_name]"
echo ""
echo "🛑 停止服务："
echo "   docker compose down"