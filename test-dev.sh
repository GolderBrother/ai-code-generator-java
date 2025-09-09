#!/bin/bash

# 开发环境测试脚本
echo "🧪 测试开发环境..."

# 测试API端点
echo "1. 测试用户登录状态API..."
response=$(curl -s http://localhost:8123/api/user/get/login)
echo "响应: $response"

if [[ $response == *"未登录"* ]]; then
    echo "✅ API正常响应（未登录状态）"
else
    echo "❌ API响应异常"
fi

echo ""
echo "2. 测试健康检查API..."
health_response=$(curl -s http://localhost:8123/api/actuator/health)
echo "健康检查响应: $health_response"

echo ""
echo "3. 测试API文档..."
echo "API文档地址: http://localhost:8123/api/doc.html"
echo "请手动访问上述地址查看API文档"

echo ""
echo "4. 检查服务状态..."
if curl -s http://localhost:8123/api/user/get/login > /dev/null; then
    echo "✅ 开发服务器运行正常"
    echo "🌐 访问地址: http://localhost:8123/api"
    echo "📚 API文档: http://localhost:8123/api/doc.html"
else
    echo "❌ 开发服务器未运行或异常"
    echo "请先启动开发服务器：./start-dev-fixed.sh"
fi
