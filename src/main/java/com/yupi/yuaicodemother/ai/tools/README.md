# AI 工具体系（tools/）说明

本目录用于定义后端可供 AI 以“工具调用”方式执行的能力（读写文件、修改文件、读取目录等）。工具基于 Spring 容器管理和 LangChain4j 的工具注解暴露给大模型使用。

## 核心组件

- `BaseTool`
  - 抽象基类，统一定义：
    - `getToolName()`：工具英文名（唯一键，供 AI 指定调用）
    - `getDisplayName()`：工具中文展示名
    - `generateToolRequestResponse()`：当 AI 选择某工具时，给用户的可阅读回显
    - `generateToolExecutedResult(JSONObject arguments)`：工具执行完成后将结构化参数转为可保存/展示的文本

- `ToolManager`
  - 启动时通过 `@PostConstruct` 扫描并注册所有实现 `BaseTool` 的 Bean 到 `toolMap`
  - 提供 `getTool(name)` / `getAllTools()` 便于统一获取工具实例

- 具体工具（示例）
  - `FileReadTool`：读取文件内容
  - `FileWriteTool`：写入/覆盖文件
  - `FileModifyTool`：按“旧内容→新内容”替换文件文本
  - `FileDeleteTool`：删除文件（含重要文件保护）
  - `FileDirReadTool`：读取项目目录结构（带忽略规则）

以上工具均使用 LangChain4j 注解暴露：
- `@Tool("描述")`：声明一个可被模型调用的方法
- `@P("参数说明")`：为每个参数提供描述，供模型理解
- `@ToolMemoryId Long appId`：从对话记忆中注入应用 ID，参与路径定位与隔离

## 路径与沙箱规则

- 所有工具都支持传入相对路径；当为相对路径时，会按以下规则定位到项目根：
  - 根路径：`AppConstant.CODE_OUTPUT_ROOT_DIR / ("vue_project_" + appId)`
  - 最终路径：`<项目根> / <relativePath>`
- 这样可实现每个应用（appId）独立的代码工作目录，避免互相干扰。
- `FileDeleteTool` 对关键文件（如 `package.json`、`vite.config.ts`、`index.html` 等）有保护，不允许误删。

## 执行与回显

- 每个工具方法内部完成具体的文件系统操作，并捕获异常：
  - 成功时返回人类可读的结果提示（例如“文件写入成功: src/main.ts”）
  - 失败时返回错误信息（带原因）
- 执行完成后，会调用 `generateToolExecutedResult(arguments)` 生成结构化的回显文本（可保存到数据库或展示给用户）。
  - 例如 `FileWriteTool` 会把写入内容以代码块形式附上，便于审阅。

## 如何新增一个工具

1. 新建类：继承 `BaseTool`，并加上 `@Component`
2. 在类中定义一个或多个 `@Tool` 方法，形如：
   ```java
   @Tool("你的工具说明")
   public String doSomething(@P("参数 A 说明") String a, @ToolMemoryId Long appId) { /* ... */ }
   ```
3. 实现以下方法：
   - `getToolName()`：英文唯一名，例如 `"createFolder"`
   - `getDisplayName()`：中文名，例如 `"创建目录"`
   - `generateToolExecutedResult(JSONObject arguments)`：把本次调用的参数拼装成可记录的文本
4. 不需要在任何地方手动注册，`ToolManager` 会在启动时自动扫描并注册。

## 约定与最佳实践

- 始终优先使用相对路径，让工具自动定位到该 appId 的项目根目录
- 对写入/修改类操作要确保父目录存在（`Files.createDirectories`）
- 对删除操作要做额外安全校验，避免删除工程关键文件
- 返回给模型/用户的文本要尽量清晰简洁，便于审计与追踪

## 示例：写入文件

- 调用方法（由模型发起）：
  ```java
  writeFile(relativeFilePath="src/App.vue", content="<template>...</template>", appId=<记忆注入>)
  ```
- 成功回执（简化示例）：
  ```
  文件写入成功: src/App.vue
  ```
- 数据库存档（由 `generateToolExecutedResult` 生成的文本，便于之后回放/审阅）：
  ```
  [工具调用] 写入文件 src/App.vue
  ```

如需进一步扩展（例如 Git 操作、依赖安装、脚手架初始化等），可按上述规范新增对应工具类并实现必要的安全策略。
