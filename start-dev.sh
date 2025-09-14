#!/bin/bash

# Spring Boot 开发环境启动脚本
echo "🚀 启动 Spring Boot 开发环境..."

# 设置Java环境变量
export JAVA_HOME=/Users/zhangyaohuang/Library/Java/JavaVirtualMachines/ms-21.0.7/Contents/Home

# 检查Java版本
echo "Java版本:"
java -version

# 设置开发环境
export SPRING_PROFILES_ACTIVE=dev

# 检查并杀掉占用8123端口的进程
PORT=8123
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

# 启动开发服务器（禁用DevTools避免类加载器冲突）
echo "启动开发服务器..."
./mvnw spring-boot:run \
  -Dspring-boot.run.profiles=dev \
  -Dspring-boot.run.jvmArguments="-Dspring.devtools.restart.enabled=false -Dspring.devtools.livereload.enabled=false"

echo ""
echo "✅ 开发服务器已启动！"
echo "🌐 访问地址: http://localhost:8123/api"
echo "📚 API文档: http://localhost:8123/api/doc.html"
echo "🏥 健康检查: http://localhost:8123/api/actuator/health"
echo ""
echo "💡 提示：修改代码后需要手动重启（按 Ctrl+C 停止，然后重新运行此脚本）"