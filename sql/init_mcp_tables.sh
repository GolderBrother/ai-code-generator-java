#!/bin/bash

# 初始化 MCP 数据库表脚本
# 该脚本执行所有必要的 SQL 文件来初始化 MCP 相关的数据库表

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "========================================="
echo "开始初始化 MCP 数据库表..."
echo "========================================="

# MySQL 连接信息（根据需要修改）
MYSQL_HOST="${MYSQL_HOST:-localhost}"
MYSQL_PORT="${MYSQL_PORT:-3306}"
MYSQL_USER="${MYSQL_USER:-root}"
MYSQL_PASS="${MYSQL_PASS:-123456}"
MYSQL_DB="yu_ai_code_mother"

echo "连接信息："
echo "  Host: $MYSQL_HOST"
echo "  Port: $MYSQL_PORT"
echo "  User: $MYSQL_USER"
echo "  Database: $MYSQL_DB"
echo ""

# 执行建表脚本
echo "1️⃣  执行 MCP 表建表脚本..."
mysql -h "$MYSQL_HOST" -P "$MYSQL_PORT" -u "$MYSQL_USER" -p"$MYSQL_PASS" < "$SCRIPT_DIR/create_mcp_tables.sql"
echo "✅ MCP 表建表完成"
echo ""

echo "========================================="
echo "✅ MCP 数据库表初始化完成！"
echo "========================================="
echo ""
echo "已创建的表："
echo "  - mcp_server_config: MCP Server 配置表"
echo "  - mcp_tool_enable: MCP 工具启用表"
echo ""
