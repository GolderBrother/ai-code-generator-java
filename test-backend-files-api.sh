#!/bin/bash

# 测试后端文件列表 API

echo "================================"
echo "后端文件列表 API 测试"
echo "================================"
echo ""

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 检查参数
if [ -z "$1" ]; then
    echo -e "${RED}错误: 请提供应用ID${NC}"
    echo "用法: ./test-backend-files-api.sh <appId>"
    echo "示例: ./test-backend-files-api.sh 340016373885501440"
    exit 1
fi

APP_ID=$1
BASE_URL="http://localhost:8101"

echo -e "${YELLOW}测试应用ID: ${APP_ID}${NC}"
echo ""

# 1. 检查应用信息
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "1️⃣  检查应用信息"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
APP_INFO=$(curl -s "${BASE_URL}/api/app/get/vo?id=${APP_ID}")
echo "$APP_INFO" | jq '.'

CODE_GEN_TYPE=$(echo "$APP_INFO" | jq -r '.data.codeGenType')
echo ""
echo -e "${BLUE}代码生成类型: ${CODE_GEN_TYPE}${NC}"

if [ "$CODE_GEN_TYPE" != "VUE_PROJECT" ]; then
    echo -e "${RED}❌ 应用类型不是 VUE_PROJECT，无法获取文件列表${NC}"
    exit 1
fi
echo ""

# 2. 检查项目目录
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "2️⃣  检查后端项目目录"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
PROJECT_DIR="./code_output/vue_project_${APP_ID}"

if [ -d "$PROJECT_DIR" ]; then
    echo -e "${GREEN}✅ 项目目录存在: ${PROJECT_DIR}${NC}"
    echo ""
    echo "目录大小:"
    du -sh "$PROJECT_DIR"
    echo ""
    echo "根目录内容:"
    ls -lah "$PROJECT_DIR" | head -20
    echo ""
    echo "目录结构 (前2层):"
    tree -L 2 -I 'node_modules|dist' "$PROJECT_DIR" 2>/dev/null || find "$PROJECT_DIR" -maxdepth 2 -type f | head -20
else
    echo -e "${RED}❌ 项目目录不存在: ${PROJECT_DIR}${NC}"
    echo ""
    echo "code_output 目录内容:"
    ls -lah ./code_output/ 2>/dev/null || echo "code_output 目录不存在"
    exit 1
fi
echo ""

# 3. 检查关键文件
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "3️⃣  检查关键文件"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

check_file() {
    local file_path="$1"
    if [ -f "$file_path" ]; then
        echo -e "${GREEN}✅ $file_path${NC}"
        echo "   大小: $(wc -c < "$file_path") 字节"
    else
        echo -e "${RED}❌ $file_path (不存在)${NC}"
    fi
}

check_file "$PROJECT_DIR/package.json"
check_file "$PROJECT_DIR/src/App.vue"
check_file "$PROJECT_DIR/src/main.ts"
check_file "$PROJECT_DIR/index.html"
echo ""

# 4. 统计文件数量
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "4️⃣  统计文件数量"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

TOTAL_FILES=$(find "$PROJECT_DIR" -type f | wc -l)
VUE_FILES=$(find "$PROJECT_DIR" -name "*.vue" -type f | wc -l)
TS_FILES=$(find "$PROJECT_DIR" -name "*.ts" -type f | wc -l)
JS_FILES=$(find "$PROJECT_DIR" -name "*.js" -type f | wc -l)

echo "总文件数: $TOTAL_FILES"
echo "Vue 文件: $VUE_FILES"
echo "TS 文件: $TS_FILES"
echo "JS 文件: $JS_FILES"
echo ""

# 5. 测试 API 接口
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "5️⃣  测试文件列表 API"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

API_URL="${BASE_URL}/api/app/files/${APP_ID}"
echo "API URL: ${API_URL}"
echo ""

# 需要登录 cookie，从浏览器复制
echo -e "${YELLOW}注意: 此 API 需要登录认证${NC}"
echo "请从浏览器开发者工具复制 Cookie，或使用以下命令:"
echo ""
echo -e "${BLUE}curl -s '${API_URL}' -H 'Cookie: YOUR_COOKIE_HERE' | jq '.'${NC}"
echo ""

# 尝试不带认证调用（会失败，但可以看到错误信息）
echo "尝试不带认证调用（预期会失败）:"
RESPONSE=$(curl -s "${API_URL}")
echo "$RESPONSE" | jq '.'
echo ""

# 6. 检查后端日志
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "6️⃣  检查后端日志"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "查找最近的 getProjectFiles 日志:"
echo ""

if [ -f "app.log" ]; then
    grep "getProjectFiles" app.log | tail -20
elif [ -f "logs/app.log" ]; then
    grep "getProjectFiles" logs/app.log | tail -20
else
    echo -e "${YELLOW}未找到日志文件${NC}"
    echo "请手动查看后端日志，搜索关键词: getProjectFiles"
fi
echo ""

# 7. 总结
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "📊 测试总结"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

if [ "$CODE_GEN_TYPE" = "VUE_PROJECT" ] && [ -d "$PROJECT_DIR" ] && [ $TOTAL_FILES -gt 0 ]; then
    echo -e "${GREEN}✅ 基础检查通过${NC}"
    echo ""
    echo "下一步操作:"
    echo "1. 确保已登录（从浏览器复制 Cookie）"
    echo "2. 使用带认证的 curl 命令测试 API:"
    echo ""
    echo -e "${BLUE}curl -s '${API_URL}' \\"
    echo "  -H 'Cookie: JSESSIONID=xxx' \\"
    echo "  | jq '.data | length'${NC}"
    echo ""
    echo "3. 查看后端日志，确认文件读取过程:"
    echo ""
    echo -e "${BLUE}tail -f app.log | grep getProjectFiles${NC}"
    echo ""
    echo "4. 如果 API 返回空数组，检查后端日志中的警告信息"
else
    echo -e "${RED}❌ 检查失败${NC}"
    echo ""
    [ "$CODE_GEN_TYPE" != "VUE_PROJECT" ] && echo "  - 应用类型不正确"
    [ ! -d "$PROJECT_DIR" ] && echo "  - 项目目录不存在"
    [ $TOTAL_FILES -eq 0 ] && echo "  - 项目目录为空"
fi
echo ""
