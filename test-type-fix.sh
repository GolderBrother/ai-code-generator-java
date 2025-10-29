#!/bin/bash

echo "======================================"
echo "代码类型统一修复测试脚本"
echo "======================================"
echo ""

# 检查参数
if [ -z "$1" ]; then
    echo "❌ 请提供应用ID"
    echo "用法: ./test-type-fix.sh <应用ID>"
    exit 1
fi

APP_ID=$1

echo "📋 测试应用ID: $APP_ID"
echo ""

# 1. 检查应用信息
echo "1️⃣ 检查应用信息..."
echo "-----------------------------------"
APP_INFO=$(curl -s "http://localhost:8101/api/app/get/vo?id=$APP_ID")
echo "$APP_INFO" | jq '{id: .data.id, appName: .data.appName, codeGenType: .data.codeGenType}'
CODE_GEN_TYPE=$(echo "$APP_INFO" | jq -r '.data.codeGenType')
echo ""
echo "✅ 应用类型: $CODE_GEN_TYPE"
echo ""

# 2. 测试文件列表API
echo "2️⃣ 测试文件列表API..."
echo "-----------------------------------"
FILES_RESPONSE=$(curl -s "http://localhost:8101/api/app/files/$APP_ID")
echo "$FILES_RESPONSE" | jq '.'
FILE_COUNT=$(echo "$FILES_RESPONSE" | jq '.data | length')
echo ""
echo "✅ 文件数量: $FILE_COUNT"
echo ""

# 3. 检查项目目录
echo "3️⃣ 检查项目目录..."
echo "-----------------------------------"
PROJECT_DIR="tmp/code_output/vue_project_$APP_ID"
if [ -d "$PROJECT_DIR" ]; then
    echo "✅ 项目目录存在: $PROJECT_DIR"
    echo ""
    echo "📁 目录结构:"
    tree -L 2 "$PROJECT_DIR" 2>/dev/null || ls -lah "$PROJECT_DIR"
    echo ""
    echo "📊 文件统计:"
    echo "  - Vue 文件: $(find "$PROJECT_DIR" -name "*.vue" | wc -l | tr -d ' ')"
    echo "  - TS 文件: $(find "$PROJECT_DIR" -name "*.ts" | wc -l | tr -d ' ')"
    echo "  - JS 文件: $(find "$PROJECT_DIR" -name "*.js" | wc -l | tr -d ' ')"
else
    echo "❌ 项目目录不存在: $PROJECT_DIR"
fi
echo ""

# 4. 检查后端日志
echo "4️⃣ 检查后端日志..."
echo "-----------------------------------"
echo "最近的 getProjectFiles 日志:"
tail -100 app.log 2>/dev/null | grep -A 5 "getProjectFiles" | tail -20 || echo "⚠️ 未找到日志文件"
echo ""

# 5. 总结
echo "======================================"
echo "📊 测试总结"
echo "======================================"
if [ "$CODE_GEN_TYPE" = "vue_project" ] && [ "$FILE_COUNT" -gt 0 ]; then
    echo "✅ 测试通过！"
    echo "  - 应用类型正确: $CODE_GEN_TYPE"
    echo "  - 文件列表正常: $FILE_COUNT 个文件"
elif [ "$CODE_GEN_TYPE" != "vue_project" ]; then
    echo "⚠️ 应用类型不是 vue_project: $CODE_GEN_TYPE"
    echo "   请使用 Vue 项目类型的应用进行测试"
elif [ "$FILE_COUNT" -eq 0 ]; then
    echo "❌ 文件列表为空！"
    echo "   可能的原因："
    echo "   1. 项目目录不存在"
    echo "   2. 后端类型判断错误"
    echo "   3. 文件读取失败"
    echo ""
    echo "   请检查后端日志获取详细信息"
else
    echo "⚠️ 测试结果不确定"
fi
echo ""
