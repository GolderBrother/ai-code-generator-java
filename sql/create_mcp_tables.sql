# MCP 功能数据库表
# @author <a href="https://github.com/GolderBrother">James</a>

-- 使用数据库
use yu_ai_code_mother;

-- MCP Server 配置表
create table if not exists mcp_server_config
(
    id                  bigint auto_increment comment 'id' primary key,
    userId              bigint                                 not null comment '用户ID',
    name                varchar(100)                           not null comment '服务器名称',
    description         varchar(500)                           null comment '服务器描述',
    enabled             tinyint      default 1                 not null comment '是否启用 0-禁用 1-启用',
    transportType       varchar(30)                            not null comment '传输方式 STDIO/SSE/STREAMABLE_HTTP',
    configJson          text                                   not null comment '配置JSON（包含命令、URL、Headers等）',
    connectionTimeout   int          default 30000             not null comment '连接超时时间（毫秒）',
    requestTimeout      int          default 60000             not null comment '请求超时时间（毫秒）',
    isTemplate          tinyint      default 0                 not null comment '是否为模板 0-否 1-是',
    templateKey         varchar(100)                           null comment '模板标识（预置模板使用）',
    createTime          datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime          datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete            tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_userId_name (userId, name),
    INDEX idx_userId (userId),
    INDEX idx_enabled (enabled),
    INDEX idx_transportType (transportType),
    INDEX idx_isTemplate (isTemplate)
) comment 'MCP Server 配置表' collate = utf8mb4_unicode_ci;

-- MCP 工具启用表
create table if not exists mcp_tool_enable
(
    id                  bigint auto_increment comment 'id' primary key,
    userId              bigint                                 not null comment '用户ID',
    serverId            bigint                                 not null comment 'MCP Server ID',
    serverName          varchar(100)                           not null comment 'MCP Server 名称',
    toolName            varchar(200)                           not null comment '工具名称',
    toolDescription     varchar(1000)                          null comment '工具描述',
    inputSchemaJson     text                                   null comment '输入参数 Schema JSON',
    enabled             tinyint      default 1                 not null comment '是否启用 0-禁用 1-启用',
    createTime          datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime          datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete            tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_userId_serverId_toolName (userId, serverId, toolName),
    INDEX idx_userId (userId),
    INDEX idx_serverId (serverId),
    INDEX idx_enabled (enabled)
) comment 'MCP 工具启用表' collate = utf8mb4_unicode_ci;

-- 插入预置模板数据
INSERT INTO mcp_server_config (userId, name, description, enabled, transportType, configJson, isTemplate, templateKey) VALUES
(0, '文件系统 MCP', '提供文件系统操作能力，支持读取、写入、列出目录等操作', 1, 'STDIO',
'{"stdio":{"command":"npx","args":["-y","@modelcontextprotocol/server-filesystem","/path/to/allowed/directory"],"env":{},"workingDirectory":null}}',
1, 'filesystem'),
(0, 'GitHub MCP', '提供 GitHub 仓库操作能力，支持搜索仓库、读取文件、创建 Issue 等', 1, 'STDIO',
'{"stdio":{"command":"npx","args":["-y","@modelcontextprotocol/server-github"],"env":{"GITHUB_PERSONAL_ACCESS_TOKEN":"your_token_here"},"workingDirectory":null}}',
1, 'github'),
(0, 'Brave 搜索 MCP', '提供 Brave 搜索引擎能力，支持网页搜索、本地搜索等', 1, 'STDIO',
'{"stdio":{"command":"npx","args":["-y","@modelcontextprotocol/server-brave-search"],"env":{"BRAVE_API_KEY":"your_api_key_here"},"workingDirectory":null}}',
1, 'brave-search'),
(0, 'SQLite MCP', '提供 SQLite 数据库操作能力，支持 SQL 查询、表管理等', 1, 'STDIO',
'{"stdio":{"command":"npx","args":["-y","@modelcontextprotocol/server-sqlite","--db-path","/path/to/database.db"],"env":{},"workingDirectory":null}}',
1, 'sqlite'),
(0, 'Puppeteer MCP', '提供浏览器自动化能力，支持网页截图、PDF 生成、网页操作等', 1, 'STDIO',
'{"stdio":{"command":"npx","args":["-y","@modelcontextprotocol/server-puppeteer"],"env":{},"workingDirectory":null}}',
1, 'puppeteer'),
(0, 'Memory MCP', '提供知识图谱存储能力，支持实体和关系的创建、查询', 1, 'STDIO',
'{"stdio":{"command":"npx","args":["-y","@modelcontextprotocol/server-memory"],"env":{},"workingDirectory":null}}',
1, 'memory');
