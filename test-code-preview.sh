#!/bin/bash

# 代码预览功能测试脚本

echo "================================"
echo "代码预览功能测试"
echo "================================"
echo ""

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 检查参数
if [ -z "$1" ]; then
    echo -e "${RED}错误: 请提供应用ID${NC}"
    echo "用法: ./test-code-preview.sh <appId>"
    echo "示例: ./test-code-preview.sh 123"
    exit 1
fi

APP_ID=$1
BASE_URL="http://localhost:8101"

echo -e "${YELLOW}测试应用ID: ${APP_ID}${NC}"
echo ""

# 1. 检查应用信息
echo "1️⃣  检查应用信息..."
APP_INFO=$(curl -s "${BASE_URL}/api/app/get/vo?id=${APP_ID}")
echo "$APP_INFO" | jq '.'

CODE_GEN_TYPE=$(echo "$APP_INFO" | jq -r '.data.codeGenType')
echo -e "${GREEN}代码生成类型: ${CODE_GEN_TYPE}${NC}"
echo ""

# 2. 检查项目文件列表
echo "2️⃣  检查项目文件列表..."
FILES_RESPONSE=$(curl -s "${BASE_URL}/api/app/files/${APP_ID}")
echo "$FILES_RESPONSE" | jq '.'

FILE_COUNT=$(echo "$FILES_RESPONSE" | jq '.data | length')
echo -e "${GREEN}文件数量: ${FILE_COUNT}${NC}"

if [ "$FILE_COUNT" -gt 0 ]; then
    echo -e "${GREEN}✅ 文件列表获取成功${NC}"
    echo ""
    echo "文件列表:"
    echo "$FILES_RESPONSE" | jq -r '.data[] | "  - \(.name) (\(.language), \(.content | length) 字符)"'
else
    echo -e "${RED}❌ 文件列表为空${NC}"
fi
echo ""

# 3. 检查项目目录
echo "3️⃣  检查后端项目目录..."
PROJECT_DIR="./code_output/vue_project_${APP_ID}"

if [ -d "$PROJECT_DIR" ]; then
    echo -e "${GREEN}✅ 项目目录存在: ${PROJECT_DIR}${NC}"
    echo ""
    echo "目录结构:"
    tree -L 2 -I 'node_modules|dist' "$PROJECT_DIR" 2>/dev/null || find "$PROJECT_DIR" -maxdepth 2 -type f | head -20
else
    echo -e "${RED}❌ 项目目录不存在: ${PROJECT_DIR}${NC}"
fi
echo ""

# 4. 检查预览URL
echo "4️⃣  检查预览URL..."
if [ "$CODE_GEN_TYPE" = "VUE_PROJECT" ]; then
    PREVIEW_URL="${BASE_URL}/static/vue_project_${APP_ID}/index.html"
elif [ "$CODE_GEN_TYPE" = "HTML" ]; then
    PREVIEW_URL="${BASE_URL}/static/html_${APP_ID}.html"
else
    PREVIEW_URL="${BASE_URL}/static/multi_file_${APP_ID}/index.html"
fi

echo "预览URL: ${PREVIEW_URL}"
HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" "$PREVIEW_URL")

if [ "$HTTP_CODE" = "200" ]; then
    echo -e "${GREEN}✅ 预览页面可访问 (HTTP ${HTTP_CODE})${NC}"
else
    echo -e "${RED}❌ 预览页面不可访问 (HTTP ${HTTP_CODE})${NC}"
fi
echo ""

# 5. 总结
echo "================================"
echo "测试总结"
echo "================================"

if [ "$FILE_COUNT" -gt 0 ] && [ -d "$PROJECT_DIR" ] && [ "$HTTP_CODE" = "200" ]; then
    echo -e "${GREEN}✅ 所有检查通过！代码预览应该可以正常工作${NC}"
    echo ""
    echo "如果前端仍显示 mock 数据，请："
    echo "1. 打开浏览器开发者工具 (F12)"
    echo "2. 查看控制台日志，搜索关键词："
    echo "   - 🔍 [loadProjectFiles]"
    echo "   - 🔍 [displayFiles]"
    echo "   - ⚠️ 使用 mock 数据"
    echo "3. 检查网络请求，确认 /api/app/files/${APP_ID} 返回正确数据"
    echo "4. 刷新页面重新加载"
else
    echo -e "${RED}❌ 发现问题，请检查：${NC}"
    [ "$FILE_COUNT" -eq 0 ] && echo "  - 文件列表为空，检查后端生成逻辑"
    [ ! -d "$PROJECT_DIR" ] && echo "  - 项目目录不存在，检查文件生成路径"
    [ "$HTTP_CODE" != "200" ] && echo "  - 预览页面不可访问，检查静态文件服务"
fi
echo ""
