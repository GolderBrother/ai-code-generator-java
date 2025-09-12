# 多阶段构建
FROM maven:3.9.9-eclipse-temurin-21 AS build

# 设置工作目录
WORKDIR /app

# 复制pom.xml和源代码
COPY pom.xml .
COPY src ./src

# 构建应用
RUN mvn clean package -DskipTests

# 运行阶段
FROM eclipse-temurin:21-jre

# 设置工作目录
WORKDIR /app

# 从构建阶段复制jar文件
COPY --from=build /app/target/yu-ai-code-mother-0.0.1-SNAPSHOT.jar app.jar

# 暴露端口
EXPOSE 8123

# 设置启动命令
CMD ["java", "-jar", "app.jar"]
