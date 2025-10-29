# 开发环境配置指南

## 🚀 快速启动开发环境

### 方法一：使用启动脚本（推荐）
```bash
./start-backend.sh
```

### 方法二：使用Maven命令
```bash
# 设置Java环境
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home

# 启动开发服务器
./mvnw spring-boot:run \
  -Dspring-boot.run.profiles=dev \
  -Dspring-boot.run.jvmArguments="-Dspring.devtools.restart.enabled=false -Dspring.devtools.livereload.enabled=false"
```

### 方法三：使用IDE
1. 在IDE中打开项目
2. 找到主类：`com.yupi.yuaicodemother.YuAiCodeMotherApplication`
3. 设置VM参数：`-Dspring.profiles.active=dev -Dspring.devtools.restart.enabled=false -Dspring.devtools.livereload.enabled=false`
4. 运行主类

## 🔥 热更新功能

**注意**：由于LangChain4j库与Spring Boot DevTools存在类加载器冲突，当前开发环境已禁用DevTools热更新功能。

### 当前状态
- ❌ **自动重启**：已禁用（避免类加载器冲突）
- ❌ **静态资源热更新**：已禁用
- ✅ **手动重启**：修改代码后需要手动重启服务

### 解决方案
1. **使用启动脚本**：`./start-backend.sh`
2. **手动重启**：修改代码后按 `Ctrl+C` 停止服务，然后重新运行启动脚本
3. **IDE自动重启**：在IDE中配置自动重启功能

### 未来优化
- 等待LangChain4j库更新解决类加载器冲突问题
- 或考虑使用其他热更新方案（如JRebel）

## 📁 项目结构

```
src/
├── main/
│   ├── java/
│   │   └── com/yupi/yuaicodemother/
│   │       ├── YuAiCodeMotherApplication.java  # 主启动类
│   │       ├── controller/                     # 控制器层
│   │       ├── service/                        # 服务层
│   │       ├── mapper/                         # 数据访问层
│   │       ├── model/                          # 数据模型
│   │       └── config/                         # 配置类
│   └── resources/
│       ├── application.yml                     # 主配置文件
│       ├── application-dev.yml                 # 开发环境配置
│       └── mapper/                             # MyBatis映射文件
└── test/                                       # 测试代码
```

## 🌐 访问地址

- **应用首页**: http://localhost:8123/api
- **API文档**: http://localhost:8123/api/doc.html
- **健康检查**: http://localhost:8123/api/actuator/health
- **监控指标**: http://localhost:8123/api/actuator/prometheus

## 🛠️ 开发工具配置

### IntelliJ IDEA
1. 安装插件：Spring Boot、Lombok
2. 启用注解处理：Settings → Build → Compiler → Annotation Processors → Enable annotation processing
3. 配置热更新：Settings → Build → Compiler → Build project automatically

### VS Code
1. 安装插件：Extension Pack for Java、Spring Boot Extension Pack
2. 配置Java环境：设置JAVA_HOME环境变量

## 🔧 常用开发命令

```bash
# 编译项目
./mvnw compile

# 运行测试
./mvnw test

# 打包项目
./mvnw package

# 清理项目
./mvnw clean

# 安装依赖
./mvnw install
```

## 📝 开发注意事项

1. **数据库连接**：确保MySQL和Redis服务正在运行
2. **端口占用**：确保8123端口未被占用
3. **环境变量**：确保JAVA_HOME正确设置
4. **热更新**：首次启动可能需要较长时间，后续修改会快速重启

## 🐛 常见问题

### 问题1：端口被占用
```bash
# 查看端口占用
lsof -i :8123

# 杀死占用进程
kill -9 <PID>
```

### 问题2：Java版本不匹配
```bash
# 检查Java版本
java -version

# 设置正确的JAVA_HOME
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
```

### 问题3：热更新不生效
- 检查IDE是否启用了自动编译
- 确认DevTools依赖已正确添加
- 重启IDE和开发服务器

## 📚 相关文档

- [Spring Boot DevTools官方文档](https://docs.spring.io/spring-boot/docs/current/reference/html/using.html#using.devtools)
- [MyBatis-Flex官方文档](https://mybatis-flex.com/)
- [LangChain4j官方文档](https://github.com/langchain4j/langchain4j)
