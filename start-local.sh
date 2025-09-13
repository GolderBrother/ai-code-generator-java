#!/bin/bash

echo "🚀 启动 Yu AI Code Mother 项目（本地模式）..."

# 设置正确的Java版本 (Java 21)
export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"

# 检查 Java 是否安装
if ! command -v java &> /dev/null; then
    echo "❌ Java 未安装，请先安装 Java 21：brew install openjdk@21"
    exit 1
fi

# 检查 Maven 是否安装
if ! command -v mvn &> /dev/null; then
    echo "❌ Maven 未安装，请先安装 Maven"
    exit 1
fi

# 检查 MySQL 是否运行
if ! command -v mysql &> /dev/null; then
    echo "❌ MySQL 客户端未安装，请先安装 MySQL"
    exit 1
fi

# 检查 Redis 是否运行
if ! command -v redis-cli &> /dev/null; then
    echo "❌ Redis 未安装，请先安装 Redis"
    exit 1
fi

# 检查 MySQL 连接
if ! mysql -u root -p123456 -e "SELECT 1;" &> /dev/null; then
    echo "❌ MySQL 连接失败，请确保 MySQL 正在运行并且密码为 123456"
    exit 1
fi

# 检查 Redis 连接
if ! redis-cli -h localhost -p 6379 ping &> /dev/null; then
    echo "❌ Redis 连接失败，请确保 Redis 正在运行在 localhost:6379"
    exit 1
fi

# 检查数据库是否存在，不存在则创建
mysql -u root -p123456 -e "CREATE DATABASE IF NOT EXISTS yu_ai_code_mother;" 2>/dev/null

# 初始化数据库表
echo "🗄️ 初始化数据库表..."
mysql -u root -p123456 yu_ai_code_mother < sql/create_table.sql 2>/dev/null || echo "基础表已存在，跳过创建..."
mysql -u root -p123456 yu_ai_code_mother < sql/add_points_tables.sql 2>/dev/null || echo "积分表已存在，跳过创建..."
mysql -u root -p123456 yu_ai_code_mother < sql/init_data.sql 2>/dev/null || echo "初始化数据已存在，跳过..."

# 检查管理员账号是否存在，不存在则创建
echo "👤 检查管理员账号..."
admin_exists=$(mysql -u root -p123456 -D yu_ai_code_mother -N -e "SELECT COUNT(*) FROM user WHERE userAccount = 'admin';" 2>/dev/null)

if [ "$admin_exists" -eq 0 ]; then
    echo "➕ 创建管理员账号..."
    # 使用正确的MD5加密密码：md5("admin123" + "yupi") = 962a7c5b451eb703523f1d643f8e5cbb
    mysql -u root -p123456 -D yu_ai_code_mother -e "INSERT INTO user (userAccount, userPassword, userName, userAvatar, userRole, createTime, updateTime) VALUES ('admin', '962a7c5b451eb703523f1d643f8e5cbb', '管理员', 'https://pic.yupi.icu/1/1705658199139-avatar.png', 'admin', NOW(), NOW());" 2>/dev/null
    echo "✅ 管理员账号创建完成：admin / admin123"
else
    echo "✅ 管理员账号已存在：admin / admin123"
fi

# 启动后端服务 (Java Spring Boot)
echo "🔧 启动后端服务..."

# 编译项目
echo "📦 编译Java项目..."
./mvnw clean compile -q

# 启动Spring Boot后端（开发模式）
echo "🚀 启动后端服务（端口8123）..."
./mvnw spring-boot:run &
BACKEND_PID=$!

# 等待后端启动
echo "⏳ 等待后端服务启动..."
sleep 15

# 启动前端服务
echo "🎨 启动前端服务..."
cd yu-ai-code-mother-frontend

# 安装依赖（如果未安装）
if [ ! -d "node_modules" ]; then
    echo "📦 安装前端依赖..."
    npm install
fi

# 启动前端（开发模式）
echo "🚀 启动前端服务（端口5173）..."
npm run dev &
FRONTEND_PID=$!
cd ..

# 等待服务启动
echo "⏳ 等待服务启动..."
sleep 10

# 检查服务状态
echo "📊 服务启动状态："
echo "   后端: http://localhost:8123/api"
echo "   前端: http://localhost:5173"
echo "   API文档: http://localhost:8123/api/doc.html"
echo ""
echo "👤 登录账号：admin / admin123"
echo ""
echo "🛑 停止服务："
echo "   按 Ctrl+C 停止所有服务"
echo ""

# 保存进程ID到文件
echo $BACKEND_PID > .backend.pid
echo $FRONTEND_PID > .frontend.pid

# 等待用户中断
trap 'echo ""; echo "🛑 停止服务..."; kill $BACKEND_PID $FRONTEND_PID 2>/dev/null; rm -f .backend.pid .frontend.pid; exit 0' INT

wait