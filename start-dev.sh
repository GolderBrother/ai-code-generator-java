#!/bin/bash

# Spring Boot 开发环境启动脚本
echo "🚀 启动 Spring Boot 开发环境..."

# 设置Java环境变量
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home

# 检查Java版本
echo "Java版本:"
java -version

# 设置开发环境
export SPRING_PROFILES_ACTIVE=dev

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