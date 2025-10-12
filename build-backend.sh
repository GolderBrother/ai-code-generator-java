#!/bin/bash

echo "开始清理和打包..."
./mvnw clean package -DskipTests

if [ $? -eq 0 ]; then
    echo "打包成功！JAR 包位置: target/yu-ai-code-mother-0.0.1-SNAPSHOT.jar"
else
    echo "打包失败，请检查错误信息"
    exit 1
fi
