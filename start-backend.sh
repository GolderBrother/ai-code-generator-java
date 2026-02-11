#!/bin/bash

# Spring Boot 开发环境启动脚本
echo "🚀 启动 Spring Boot 开发环境..."

# 设置Java环境变量（自动检测）
if [ -x "/usr/libexec/java_home" ]; then
  # 优先选择 Java 21，如不存在则选择系统默认
  export JAVA_HOME=$(/usr/libexec/java_home -v 21 2>/dev/null || /usr/libexec/java_home 2>/dev/null)
fi

# 如果仍未设置，尝试基于当前 java 路径推断
if [ -z "$JAVA_HOME" ] && command -v java >/dev/null 2>&1; then
  JAVA_BIN=$(command -v java)
  # Homebrew 默认安装路径示例：/opt/homebrew/opt/openjdk/bin/java
  case "$JAVA_BIN" in
    */bin/java)
      export JAVA_HOME="${JAVA_BIN%/bin/java}"
      ;;
  esac
fi

if [ -z "$JAVA_HOME" ]; then
  echo "❌ 未能自动检测到 JAVA_HOME，请安装并配置 JDK（推荐 21），或手动设置 JAVA_HOME 后重试。"
  exit 1
fi

# 检查Java版本
echo "Java版本:"
java -version

# 设置开发环境
export SPRING_PROFILES_ACTIVE=dev

# 检查并杀掉占用8123端口的进程
PORT=8123
echo "检查端口 $PORT 是否被占用..."
PID=$(lsof -ti:$PORT)
if [ ! -z "$PID" ]; then
    echo "发现端口 $PORT 被进程 $PID 占用，正在终止..."
    kill -9 $PID
    sleep 2
    echo "进程已终止"
else
    echo "端口 $PORT 未被占用"
fi

# 检查并启动依赖（MySQL 3306 / Redis 6379）
echo "检查依赖服务（MySQL:3306 / Redis:6379）..."

wait_for_port() {
  local host=$1
  local port=$2
  local name=$3
  local retries=${4:-30}
  local delay=${5:-1}
  for i in $(seq 1 $retries); do
    if nc -z "$host" "$port" >/dev/null 2>&1; then
      echo "✅ $name 已就绪 ($host:$port)"
      return 0
    fi
    echo "等待 $name 启动...($i/$retries)"
    sleep "$delay"
  done
  return 1
}

ensure_docker_service() {
  local srv=$1
  # 优先使用 docker compose，其次 docker-compose
  if command -v docker >/dev/null 2>&1; then
    if docker compose version >/dev/null 2>&1; then
      docker compose up -d "$srv"
    elif command -v docker-compose >/dev/null 2>&1; then
      docker-compose up -d "$srv"
    else
      echo "⚠️ 未检测到 docker compose / docker-compose，无法自动启动 $srv"
    fi
  else
    echo "⚠️ 未安装 Docker，跳过自动启动 $srv"
  fi
}

prompt_install_compose_and_exit() {
  echo "❌ 未检测到 docker compose / docker-compose。"
  echo "是否需要安装 Docker（包含 compose）后再重试？[y/N] "
  read -r ans
  if [ "$ans" = "y" ] || [ "$ans" = "Y" ]; then
    echo "\n请按以下步骤安装（macOS 推荐 Docker Desktop）："
    if command -v brew >/dev/null 2>&1; then
      echo "1) 安装 Docker Desktop: brew install --cask docker"
      echo "2) 启动 Docker Desktop: open -a Docker"
      echo "3) 等待 Docker 就绪后重试: ./start-backend.sh"
    else
      echo "1) 前往下载 Docker Desktop 并安装: https://www.docker.com/products/docker-desktop/"
      echo "2) 启动 Docker Desktop，待其就绪后重试: ./start-backend.sh"
    fi
  fi
  exit 1
}

# 使用 Homebrew 安装/启动本地 MySQL 与 Redis（无需 Docker）
ensure_brew_service() {
  local formula=$1
  local service_name=${2:-$1}
  if ! command -v brew >/dev/null 2>&1; then
    echo "⚠️ 未安装 Homebrew，无法自动安装 $service_name。安装方法: https://brew.sh/"
    return 1
  fi
  if ! brew list --formula | grep -q "^${formula}$"; then
    echo "📦 正在通过 Homebrew 安装 ${service_name} (${formula})..."
    brew install "$formula" || return 1
  fi
  echo "▶️ 正在启动 ${service_name} 服务..."
  brew services start "$formula" || return 1
  return 0
}

# MySQL
if ! nc -z localhost 3306 >/dev/null 2>&1; then
  echo "MySQL 未启动。优先尝试使用 Docker；如无，则尝试 Homebrew 本地服务。"
  if command -v docker >/dev/null 2>&1 && { docker compose version >/dev/null 2>&1 || command -v docker-compose >/dev/null 2>&1; }; then
    ensure_docker_service mysql
  else
    echo "未使用 Docker，尝试通过 Homebrew 启动本地 MySQL..."
    # 优先 mysql@8，不存在则 mysql
    if ! ensure_brew_service mysql@8; then
      ensure_brew_service mysql || prompt_install_compose_and_exit
    fi
  fi
  wait_for_port localhost 3306 MySQL 60 1 || echo "⚠️ MySQL 连接仍不可用（localhost:3306），启动可能失败"
else
  echo "✅ MySQL 已在本机运行 (localhost:3306)"
fi

# 配置/初始化本地 MySQL（设置 root 密码=123456、创建库并导入初始化脚本）
configure_mysql() {
  local db_name="yu_ai_code_mother"
  local root_pwd="123456"
  local mysql_cli="mysql"
  if ! command -v "$mysql_cli" >/dev/null 2>&1; then
    if [ -x "/opt/homebrew/bin/mysql" ]; then
      mysql_cli="/opt/homebrew/bin/mysql"
    fi
  fi
  if ! command -v "$mysql_cli" >/dev/null 2>&1; then
    echo "⚠️ 未找到 mysql 客户端，跳过 MySQL 初始化"
    return 0
  fi

  # 1) 若无密码可登录，则设置 root 密码为 123456
  if "$mysql_cli" -u root -e "SELECT 1" >/dev/null 2>&1; then
    echo "🔐 为 root 设置密码（123456）..."
    "$mysql_cli" -u root -e "ALTER USER 'root'@'localhost' IDENTIFIED BY '${root_pwd}'; FLUSH PRIVILEGES;" >/dev/null 2>&1 || true
  fi

  # 2) 使用配置的密码尝试连接
  if ! "$mysql_cli" -u root -p"${root_pwd}" -e "SELECT 1" >/dev/null 2>&1; then
    echo "❌ 使用 root/123456 无法连接 MySQL，请手动执行：mysql -u root (或设置 root 密码为 123456)"
    return 1
  fi

  # 3) 创建数据库（若不存在）
  echo "🗂️ 确保存在数据库 ${db_name} ..."
  "$mysql_cli" -u root -p"${root_pwd}" -e "CREATE DATABASE IF NOT EXISTS ${db_name} DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;" >/dev/null 2>&1 || true

  # 4) 导入初始化 SQL（可选）
  if [ -f "./sql/create_table.sql" ]; then
    echo "📥 导入初始化脚本 sql/create_table.sql ..."
    "$mysql_cli" -u root -p"${root_pwd}" "${db_name}" < "./sql/create_table.sql" >/dev/null 2>&1 || true
  fi
  # 5) 导入增量表结构（积分相关）（可选）
  if [ -f "./sql/add_points_tables.sql" ]; then
    echo "📥 导入增量脚本 sql/add_points_tables.sql ..."
    "$mysql_cli" -u root -p"${root_pwd}" "${db_name}" < "./sql/add_points_tables.sql" >/dev/null 2>&1 || true
  fi
  # 6) 导入 MCP 功能表（必需）
  if [ -f "./sql/create_mcp_tables.sql" ]; then
    echo "📥 导入 MCP 功能表脚本 sql/create_mcp_tables.sql ..."
    "$mysql_cli" -u root -p"${root_pwd}" "${db_name}" < "./sql/create_mcp_tables.sql" >/dev/null 2>&1 || true
  fi
}

configure_mysql

# Redis
if ! nc -z localhost 6379 >/dev/null 2>&1; then
  echo "Redis 未启动。优先尝试使用 Docker；如无，则尝试 Homebrew 本地服务。"
  if command -v docker >/dev/null 2>&1 && { docker compose version >/dev/null 2>&1 || command -v docker-compose >/dev/null 2>&1; }; then
    ensure_docker_service redis
  else
    echo "未使用 Docker，尝试通过 Homebrew 启动本地 Redis..."
    ensure_brew_service redis || prompt_install_compose_and_exit
  fi
  wait_for_port localhost 6379 Redis 30 1 || echo "⚠️ Redis 连接仍不可用（localhost:6379），启动可能失败"
else
  echo "✅ Redis 已在本机运行 (localhost:6379)"
fi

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