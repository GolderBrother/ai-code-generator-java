#!/bin/bash

# 图片转代码功能测试脚本
# 使用方法: ./test-image-to-code.sh

echo "======================================"
echo "   图片转代码功能测试"
echo "======================================"
echo ""

# 颜色定义
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 基础URL
BASE_URL="http://localhost:8080/api"

echo -e "${YELLOW}📋 测试准备${NC}"
echo "请确保:"
echo "  1. 后端服务已启动 (端口8080)"
echo "  2. 已登录系统并获取Cookie"
echo "  3. 准备好一张网页设计图"
echo ""

# 获取Cookie
COOKIE_FILE="cookies.txt"
if [ -f "$COOKIE_FILE" ]; then
    echo -e "${GREEN}✓ 找到Cookie文件: $COOKIE_FILE${NC}"
else
    echo -e "${RED}✗ 未找到Cookie文件,请先登录${NC}"
    echo "  运行: curl -c cookies.txt ..."
    exit 1
fi

echo ""
echo -e "${YELLOW}🧪 开始测试${NC}"
echo ""

# 测试1: 检查后端服务
echo "1️⃣  检查后端服务..."
HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/health" || echo "000")
if [ "$HTTP_CODE" = "200" ]; then
    echo -e "${GREEN}✓ 后端服务正常${NC}"
else
    echo -e "${RED}✗ 后端服务异常 (HTTP $HTTP_CODE)${NC}"
    exit 1
fi

# 测试2: 上传测试图片
echo ""
echo "2️⃣  上传测试图片..."
echo -e "${YELLOW}请输入图片路径: ${NC}"
read IMAGE_PATH

if [ ! -f "$IMAGE_PATH" ]; then
    echo -e "${RED}✗ 图片文件不存在: $IMAGE_PATH${NC}"
    exit 1
fi

# 先创建一个临时应用以获取appId
echo "   创建临时应用..."
CREATE_RESULT=$(curl -s -b "$COOKIE_FILE" \
    -H "Content-Type: application/json" \
    -d '{"initPrompt":"临时应用","codeGenType":"html"}' \
    "$BASE_URL/app/add")

TEMP_APP_ID=$(echo "$CREATE_RESULT" | grep -o '"data":[0-9]*' | grep -o '[0-9]*')

if [ -z "$TEMP_APP_ID" ]; then
    echo -e "${RED}✗ 创建临时应用失败${NC}"
    echo "   响应: $CREATE_RESULT"
    exit 1
fi

echo -e "${GREEN}✓ 临时应用ID: $TEMP_APP_ID${NC}"

# 上传图片
echo "   上传图片到服务器..."
UPLOAD_RESULT=$(curl -s -b "$COOKIE_FILE" \
    -F "file=@$IMAGE_PATH" \
    -F "appId=$TEMP_APP_ID" \
    "$BASE_URL/app/upload/image")

IMAGE_ID=$(echo "$UPLOAD_RESULT" | grep -o '"id":"[0-9]*"' | grep -o '[0-9]*')

if [ -z "$IMAGE_ID" ]; then
    echo -e "${RED}✗ 图片上传失败${NC}"
    echo "   响应: $UPLOAD_RESULT"
    exit 1
fi

echo -e "${GREEN}✓ 图片上传成功, ID: $IMAGE_ID${NC}"

# 删除临时应用
curl -s -b "$COOKIE_FILE" \
    -H "Content-Type: application/json" \
    -d "{\"id\":$TEMP_APP_ID}" \
    "$BASE_URL/app/delete" > /dev/null

# 测试3: 创建图片转代码应用
echo ""
echo "3️⃣  创建图片转代码应用..."

CREATE_APP_RESULT=$(curl -s -b "$COOKIE_FILE" \
    -H "Content-Type: application/json" \
    -d "{\"initPrompt\":\"根据图片生成页面\",\"imageIds\":[$IMAGE_ID]}" \
    "$BASE_URL/app/add")

APP_ID=$(echo "$CREATE_APP_RESULT" | grep -o '"data":[0-9]*' | grep -o '[0-9]*')

if [ -z "$APP_ID" ]; then
    echo -e "${RED}✗ 创建应用失败${NC}"
    echo "   响应: $CREATE_APP_RESULT"
    exit 1
fi

echo -e "${GREEN}✓ 应用创建成功, ID: $APP_ID${NC}"

# 测试4: 获取应用详情,验证类型
echo ""
echo "4️⃣  验证应用类型..."

APP_INFO=$(curl -s -b "$COOKIE_FILE" "$BASE_URL/app/get/vo?id=$APP_ID")
CODE_GEN_TYPE=$(echo "$APP_INFO" | grep -o '"codeGenType":"[^"]*"' | cut -d'"' -f4)
IMAGE_IDS=$(echo "$APP_INFO" | grep -o '"imageIds":\[[0-9,]*\]' | grep -o '\[[0-9,]*\]')

echo "   应用类型: $CODE_GEN_TYPE"
echo "   图片IDs: $IMAGE_IDS"

if [ "$CODE_GEN_TYPE" = "vue_project" ]; then
    echo -e "${GREEN}✓ 应用类型正确 (vue_project)${NC}"
else
    echo -e "${RED}✗ 应用类型错误 (期望: vue_project, 实际: $CODE_GEN_TYPE)${NC}"
    echo -e "${RED}修复未生效,请检查后端代码${NC}"
fi

if [[ "$IMAGE_IDS" == *"$IMAGE_ID"* ]]; then
    echo -e "${GREEN}✓ 图片IDs已正确返回${NC}"
else
    echo -e "${RED}✗ 图片IDs未返回${NC}"
fi

# 测试5: 生成代码
echo ""
echo "5️⃣  开始生成代码(流式)..."
echo -e "${YELLOW}   (按Ctrl+C停止监听)${NC}"
echo ""

curl -b "$COOKIE_FILE" \
    -N \
    "$BASE_URL/app/chat/gen/code?appId=$APP_ID&message=请根据图片生成页面&imageIds=$IMAGE_ID" \
    2>/dev/null | while read line; do
        if [[ "$line" == data:* ]]; then
            # 提取data后的JSON
            json_data="${line#data:}"
            # 尝试提取d字段的内容
            content=$(echo "$json_data" | grep -o '"d":"[^"]*"' | cut -d'"' -f4)
            if [ ! -z "$content" ]; then
                echo -n "$content"
            fi
        fi
    done

echo ""
echo ""
echo -e "${GREEN}======================================"
echo "   测试完成!"
echo "======================================${NC}"
echo ""
echo "📊 测试总结:"
echo "  - 应用ID: $APP_ID"
echo "  - 应用类型: $CODE_GEN_TYPE"
echo "  - 图片ID: $IMAGE_ID"
echo ""
echo "🌐 访问地址:"
echo "  - 对话页面: http://localhost:5173/app/$APP_ID"
echo "  - 应用详情: http://localhost:8080/api/app/get/vo?id=$APP_ID"
echo ""
echo "💡 下一步:"
echo "  1. 在浏览器中打开对话页面查看生成效果"
echo "  2. 检查生成的代码是否还原了图片设计"
echo "  3. 尝试部署应用进行预览"
echo ""
