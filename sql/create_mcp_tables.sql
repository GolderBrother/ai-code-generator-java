# MCP 功能数据库表
# @author <a href="https://github.com/GolderBrother">James</a>

-- 使用数据库
use yu_ai_code_mother;

-- MCP Server 配置表
create table if not exists mcp_server_config
(
    id                  bigint auto_increment comment 'id' primary key,
    user_id             bigint                                 not null comment '用户ID',
    name                varchar(100)                           not null comment '服务器名称',
    description         varchar(500)                           null comment '服务器描述',
    enabled             tinyint      default 1                 not null comment '是否启用 0-禁用 1-启用',
    transport_type      varchar(30)                            not null comment '传输方式 STDIO/SSE/STREAMABLE_HTTP',
    config_json         text                                   not null comment '配置JSON（包含命令、URL、Headers等）',
    connection_timeout  int          default 30000             not null comment '连接超时时间（毫秒）',
    request_timeout     int          default 60000             not null comment '请求超时时间（毫秒）',
    is_template         tinyint      default 0                 not null comment '是否为模板 0-否 1-是',
    template_key        varchar(100)                           null comment '模板标识（预置模板使用）',
    create_time         datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    update_time         datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_delete           tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_user_id_name (user_id, name, is_delete),
    INDEX idx_user_id (user_id),
    INDEX idx_enabled (enabled),
    INDEX idx_transport_type (transport_type),
    INDEX idx_is_template (is_template)
) comment 'MCP Server 配置表' collate = utf8mb4_unicode_ci;

-- MCP 工具启用表
create table if not exists mcp_tool_enable
(
    id                  bigint auto_increment comment 'id' primary key,
    user_id             bigint                                 not null comment '用户ID',
    server_id           bigint                                 not null comment 'MCP Server ID',
    server_name         varchar(100)                           not null comment 'MCP Server 名称',
    tool_name           varchar(200)                           not null comment '工具名称',
    tool_description    varchar(1000)                          null comment '工具描述',
    input_schema_json   text                                   null comment '输入参数 Schema JSON',
    enabled             tinyint      default 1                 not null comment '是否启用 0-禁用 1-启用',
    create_time         datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    update_time         datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_delete           tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_user_id_server_id_tool_name (user_id, server_id, tool_name),
    INDEX idx_user_id (user_id),
    INDEX idx_server_id (server_id),
    INDEX idx_enabled (enabled)
) comment 'MCP 工具启用表' collate = utf8mb4_unicode_ci;
