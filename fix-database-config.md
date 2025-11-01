# 数据库连接问题修复指南

## 问题描述

启动时报错：
```
Access denied for user 'root'@'localhost' (using password: YES)
```

## 原因分析

`application.yml` 中的数据库密码配置不正确。当前配置：
```yaml
spring:
  datasource:
    password: 12345678  # 生产环境密码
  profiles:
    active: local       # 但激活的是 local 环境
```

## 解决方案

### 方案1：修改密码为本地密码（推荐）

编辑 `src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/yu_ai_code_mother
    username: root
    password: 123456  # 改为你的本地 MySQL 密码
```

### 方案2：使用环境变量

在启动脚本中设置环境变量：

```bash
export MYSQL_PASSWORD=你的密码
mvn spring-boot:run -Dspring.datasource.password=${MYSQL_PASSWORD}
```

### 方案3：创建本地配置文件

创建 `src/main/resources/application-local.yml`：

```yaml
spring:
  datasource:
    password: 你的本地密码
  data:
    redis:
      password: # 本地 Redis 无密码留空
```

然后在 `application.yml` 中设置：
```yaml
spring:
  profiles:
    active: local
```

## 快速修复步骤

### 1. 检查你的 MySQL 密码

```bash
# 尝试连接 MySQL
mysql -u root -p
# 输入密码后如果能连接成功，说明密码正确
```

### 2. 修改配置文件

```bash
# 编辑配置文件
vim src/main/resources/application.yml

# 或使用 sed 命令快速替换（将 YOUR_PASSWORD 替换为实际密码）
sed -i '' 's/password: 12345678/password: YOUR_PASSWORD/' src/main/resources/application.yml
```

### 3. 重新启动

```bash
./start-backend.sh
```

## 常见密码

根据你的环境，MySQL 密码可能是：
- `123456` - 常见本地开发密码
- `root` - 某些安装的默认密码
- `12345678` - 生产环境密码
- 空密码 - 某些本地安装无密码

## 验证数据库连接

```bash
# 测试连接
mysql -u root -p -h localhost -P 3306

# 查看数据库
SHOW DATABASES;

# 确认数据库存在
USE yu_ai_code_mother;
SHOW TABLES;
```

## 如果忘记密码

### macOS (Homebrew 安装)

```bash
# 停止 MySQL
brew services stop mysql

# 安全模式启动
mysqld_safe --skip-grant-tables &

# 连接并重置密码
mysql -u root
ALTER USER 'root'@'localhost' IDENTIFIED BY '新密码';
FLUSH PRIVILEGES;
exit;

# 重启 MySQL
killall mysqld
brew services start mysql
```

### 其他系统

参考 MySQL 官方文档重置密码。

## 编译成功确认

✅ **代码编译已成功**

```bash
[INFO] BUILD SUCCESS
[INFO] Total time:  3.629 s
```

现在只需要修复数据库连接配置即可正常启动。

## 完整启动检查清单

- [ ] MySQL 服务已启动
- [ ] Redis 服务已启动  
- [ ] 数据库 `yu_ai_code_mother` 已创建
- [ ] 数据库密码配置正确
- [ ] 执行了建表 SQL（`sql/create_table.sql`）
- [ ] 执行了积分表 SQL（`sql/add_points_system_tables.sql`）

## 推荐配置（本地开发）

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/yu_ai_code_mother?useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: 123456  # 修改为你的密码
  data:
    redis:
      host: localhost
      port: 6379
      database: 0
      password:  # 本地 Redis 通常无密码
```

## 下一步

修复密码后，重新运行：

```bash
./start-backend.sh
```

应该能看到：
```
✅ 开发服务器已启动！
🌐 访问地址: http://localhost:8123/api
```
