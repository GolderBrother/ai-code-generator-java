#!/bin/bash

# 完整栈启动脚本：MySQL + Redis + MCP 微服务 + 根应用
# 使用 docker-compose 启动基础设施，然后启动两个应用服务

set -e

# 颜色输出
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m'

echo -e "${BLUE}================================================${NC}"
echo -e "${BLUE}启动完整应用栈${NC}"
echo -e "${BLUE}================================================${NC}"
echo ""

# 第一步：启动基础设施（MySQL + Redis）
echo -e "${YELLOW}步骤 1/3：启动基础设施（MySQL + Redis）...${NC}"
if docker-compose -f docker-compose.yml up -d; then
    echo -e "${GREEN}✓ 基础设施启动成功${NC}"
    echo -e "${YELLOW}等待数据库和 Redis 就绪...${NC}"
    sleep 10
else
    echo -e "${RED}✗ 基础设施启动失败${NC}"
    exit 1
fi
echo ""

# 第二步：启动 MCP 微服务
echo -e "${YELLOW}步骤 2/3：启动 MCP 微服务（端口 8125）...${NC}"
echo -e "构建微服务..."
if ./mvnw -q -pl yu-ai-code-mother-microservice/yu-ai-code-app clean package -DskipTests > /tmp/mcp-build.log 2>&1; then
    echo -e "${GREEN}✓ 微服务构建成功${NC}"
else
    echo -e "${RED}✗ 微服务构建失败，查看日志: tail /tmp/mcp-build.log${NC}"
    exit 1
fi

echo -e "启动微服务进程..."
nohup ./mvnw -q -pl yu-ai-code-mother-microservice/yu-ai-code-app spring-boot:run > /tmp/mcp-service.log 2>&1 &
MCP_PID=$!
echo -e "${GREEN}✓ MCP 微服务进程已启动 (PID: $MCP_PID)${NC}"
echo ""

# 等待 MCP 服务就绪
echo -e "${YELLOW}等待 MCP 服务启动（最多 60 秒）...${NC}"
MAX_ATTEMPTS=60
ATTEMPT=0
while [ $ATTEMPT -lt $MAX_ATTEMPTS ]; do
    if curl -s http://localhost:8125/api/mcp/servers > /dev/null 2>&1; then
        echo -e "${GREEN}✓ MCP 服务已就绪${NC}"
        break
    fi
    ATTEMPT=$((ATTEMPT + 1))
    echo -n "."
    sleep 1
done

if [ $ATTEMPT -eq $MAX_ATTEMPTS ]; then
    echo ""
    echo -e "${RED}✗ MCP 服务启动超时${NC}"
    echo -e "${YELLOW}日志: tail /tmp/mcp-service.log${NC}"
    exit 1
fi
echo ""

# 第三步：启动根应用
echo -e "${YELLOW}步骤 3/3：启动根应用（端口 8123）...${NC}"
echo -e "构建根应用..."
if ./mvnw -q clean package -DskipTests > /tmp/root-build.log 2>&1; then
    echo -e "${GREEN}✓ 根应用构建成功${NC}"
else
    echo -e "${RED}✗ 根应用构建失败，查看日志: tail /tmp/root-build.log${NC}"
    exit 1
fi

echo -e "启动根应用进程..."
nohup ./mvnw -q spring-boot:run > /tmp/root-app.log 2>&1 &
ROOT_PID=$!
echo -e "${GREEN}✓ 根应用进程已启动 (PID: $ROOT_PID)${NC}"
echo ""

# 等待根应用就绪
echo -e "${YELLOW}等待根应用启动（最多 60 秒）...${NC}"
MAX_ATTEMPTS=60
ATTEMPT=0
while [ $ATTEMPT -lt $MAX_ATTEMPTS ]; do
    if curl -s http://localhost:8123 > /dev/null 2>&1; then
        echo -e "${GREEN}✓ 根应用已就绪${NC}"
        break
    fi
    ATTEMPT=$((ATTEMPT + 1))
    echo -n "."
    sleep 1
done

if [ $ATTEMPT -eq $MAX_ATTEMPTS ]; then
    echo ""
    echo -e "${RED}✗ 根应用启动超时${NC}"
    echo -e "${YELLOW}日志: tail /tmp/root-app.log${NC}"
    exit 1
fi
echo ""

echo -e "${GREEN}================================================${NC}"
echo -e "${GREEN}✓ 完整应用栈启动成功！${NC}"
echo -e "${GREEN}================================================${NC}"
echo ""
echo "📊 运行状态："
echo -e "  MySQL:                ${BLUE}localhost:3306${NC}"
echo -e "  Redis:                ${BLUE}localhost:6379${NC}"
echo -e "  MCP 微服务:            ${BLUE}http://localhost:8125${NC}"
echo -e "  根应用:               ${BLUE}http://localhost:8123${NC}"
echo ""
echo "🔗 API 端点："
echo -e "  MCP 服务器列表:       ${BLUE}http://localhost:8123/api/mcp/servers${NC}"
echo -e "  已启用的工具:         ${BLUE}http://localhost:8123/api/mcp/tools/enabled${NC}"
echo -e "  MCP 模板:             ${BLUE}http://localhost:8123/api/mcp/servers/templates${NC}"
echo ""
echo "📋 日志查看："
echo -e "  MySQL/Redis:          ${BLUE}docker-compose logs -f${NC}"
echo -e "  MCP 微服务:            ${BLUE}tail -f /tmp/mcp-service.log${NC}"
echo -e "  根应用:               ${BLUE}tail -f /tmp/root-app.log${NC}"
echo ""
echo "⛔ 停止所有服务："
echo -e "  ${BLUE}docker-compose down${NC}"
echo -e "  ${BLUE}kill $MCP_PID $ROOT_PID${NC}"
echo ""
