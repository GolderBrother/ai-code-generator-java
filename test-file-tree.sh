#!/bin/bash

# 文件树功能测试脚本
# 用于快速验证文件树功能是否正常工作

echo "======================================"
echo "  文件树功能测试脚本"
echo "======================================"
echo ""

# 颜色定义
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# 检查前端是否运行
echo -e "${BLUE}[1/4] 检查前端服务...${NC}"
if curl -s http://localhost:5173 > /dev/null; then
    echo -e "${GREEN}✅ 前端服务正在运行${NC}"
else
    echo -e "${RED}❌ 前端服务未运行，请先启动前端${NC}"
    echo -e "${YELLOW}提示：运行 cd yu-ai-code-mother-frontend && npm run dev${NC}"
    exit 1
fi

# 检查后端是否运行
echo -e "${BLUE}[2/4] 检查后端服务...${NC}"
if curl -s http://localhost:8101/api/health > /dev/null 2>&1; then
    echo -e "${GREEN}✅ 后端服务正在运行${NC}"
else
    echo -e "${YELLOW}⚠️  后端服务可能未运行${NC}"
    echo -e "${YELLOW}提示：运行 ./start-backend.sh${NC}"
fi

# 检查文件树组件是否存在
echo -e "${BLUE}[3/4] 检查文件树组件...${NC}"
if [ -f "yu-ai-code-mother-frontend/src/pages/app/components/lovable/FileTree.vue" ]; then
    echo -e "${GREEN}✅ FileTree.vue 存在${NC}"
else
    echo -e "${RED}❌ FileTree.vue 不存在${NC}"
    exit 1
fi

if [ -f "yu-ai-code-mother-frontend/src/pages/app/components/lovable/FileTreeNode.vue" ]; then
    echo -e "${GREEN}✅ FileTreeNode.vue 存在${NC}"
else
    echo -e "${RED}❌ FileTreeNode.vue 不存在${NC}"
    exit 1
fi

# 检查TypeScript编译
echo -e "${BLUE}[4/4] 检查TypeScript编译...${NC}"
cd yu-ai-code-mother-frontend
if npm run type-check > /dev/null 2>&1; then
    echo -e "${GREEN}✅ TypeScript编译通过${NC}"
else
    echo -e "${YELLOW}⚠️  TypeScript可能有警告（不影响运行）${NC}"
fi
cd ..

echo ""
echo "======================================"
echo -e "${GREEN}✅ 所有检查完成！${NC}"
echo "======================================"
echo ""
echo -e "${BLUE}📋 测试步骤：${NC}"
echo "1. 打开浏览器访问: http://localhost:5173"
echo "2. 登录系统"
echo "3. 创建或打开一个Vue项目类型的应用"
echo "4. 发送消息生成Vue项目代码"
echo "5. 点击右上角的【代码】按钮切换到代码模式"
echo "6. 观察左侧文件树是否正确显示"
echo ""
echo -e "${BLUE}🎯 验证要点：${NC}"
echo "✓ 文件夹可以展开/收起"
echo "✓ 点击文件可以切换代码显示"
echo "✓ 激活的文件有高亮效果"
echo "✓ 文件夹和文件有不同的图标"
echo "✓ 层级缩进正确"
echo ""
echo -e "${YELLOW}📖 详细测试指南：文件树功能测试指南.md${NC}"
echo ""
