#!/bin/bash

# 启动 MCP 微服务脚本
# 该脚本启动 yu-ai-code-ai 模块（端口 8125）
# 在启动根应用（端口 8123）之前运行此脚本

set -e

# 颜色输出
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

echo -e "${BLUE}================================================${NC}"
echo -e "${BLUE}启动 MCP 微服务 (yu-ai-code-ai)${NC}"
echo -e "${BLUE}服务将运行在 http://localhost:8125${NC}"
echo -e "${BLUE}================================================${NC}"
echo ""

# 检查 Maven 包装器
if [ ! -f "./mvnw" ]; then
    echo -e "${RED}错误：找不到 mvnw，请在项目根目录运行此脚本${NC}"
    exit 1
fi

# 显示启动信息
echo -e "${YELLOW}提示：${NC}"
echo "1. 微服务将在后台运行"
echo "2. 服务启动需要 30-60 秒"
echo "3. 启动完成后，根应用可以连接到 http://localhost:8125/api/mcp/*"
echo "4. 查看日志: tail -f nohup.out"
echo ""

# 启动微服务（后台运行）
echo -e "${BLUE}正在启动 MCP 微服务...${NC}"
nohup ./mvnw -q -pl yu-ai-code-mother-microservice/yu-ai-code-ai spring-boot:run > mcp-service.log 2>&1 &

MCP_PID=$!
echo -e "${GREEN}✓ MCP 微服务进程已启动 (PID: $MCP_PID)${NC}"
echo ""

# 等待服务启动
echo -e "${YELLOW}等待服务启动...${NC}"
MAX_ATTEMPTS=60
ATTEMPT=0

while [ $ATTEMPT -lt $MAX_ATTEMPTS ]; do
    if curl -s http://localhost:8125/api/mcp/servers > /dev/null 2>&1; then
        echo -e "${GREEN}✓ MCP 服务已启动并可访问${NC}"
        echo ""
        echo -e "${GREEN}================================================${NC}"
        echo -e "${GREEN}MCP 微服务启动成功！${NC}"
        echo -e "${GREEN}================================================${NC}"
        echo ""
        echo -e "服务地址: ${BLUE}http://localhost:8125${NC}"
        echo -e "API 基础路径: ${BLUE}http://localhost:8125/api/mcp${NC}"
        echo ""
        echo -e "可用端点示例:"
        echo -e "  • GET  http://localhost:8125/api/mcp/servers"
        echo -e "  • GET  http://localhost:8125/api/mcp/tools/enabled"
        echo -e "  • GET  http://localhost:8125/api/mcp/servers/templates"
        echo ""
        echo -e "${YELLOW}下一步：启动根应用${NC}"
        echo -e "  1. 打开新终端"
        echo -e "  2. 运行: ${BLUE}./mvnw -q -pl yu-ai-code-mother/yu-ai-code-app spring-boot:run${NC}"
        echo -e "  或直接运行: ${BLUE}./start-backend.sh${NC}"
        echo ""
        exit 0
    fi
    
    ATTEMPT=$((ATTEMPT + 1))
    echo -n "."
    sleep 1
done

echo ""
echo -e "${RED}✗ 服务启动超时${NC}"
echo -e "${YELLOW}请检查日志文件：${NC}${BLUE}mcp-service.log${NC}"
echo ""
echo "故障排查:"
echo "1. 查看详细日志: tail -50 mcp-service.log"
echo "2. 确保 Java 21 已安装"
echo "3. 确保端口 8125 未被占用: lsof -i :8125"
echo ""
exit 1
