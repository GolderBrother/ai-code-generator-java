package com.yupi.yuaicodemother.ai.mcp.model;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * MCP 服务器配置模型
 * 定义连接到外部 MCP Server 所需的配置信息
 */
@Data
public class McpServerConfig {

    /**
     * 数据库 ID（用户配置时使用）
     */
    private Long id;

    /**
     * 用户 ID（用户配置时使用）
     */
    private Long userId;

    /**
     * 服务器唯一名称标识
     */
    private String name;

    /**
     * 服务器描述
     */
    private String description;

    /**
     * 传输方式: STDIO, SSE, STREAMABLE_HTTP
     */
    private TransportType transport = TransportType.STDIO;

    /**
     * STDIO 模式配置
     */
    private StdioConfig stdio;

    /**
     * SSE/HTTP 模式配置
     */
    private HttpConfig http;

    /**
     * 是否启用此服务器
     */
    private boolean enabled = true;

    /**
     * 连接超时时间（毫秒）
     */
    private long connectionTimeout = 30000;

    /**
     * 请求超时时间（毫秒）
     */
    private long requestTimeout = 60000;

    /**
     * 传输类型枚举
     */
    public enum TransportType {
        /**
         * 标准输入输出方式（启动子进程）
         */
        STDIO,
        /**
         * Server-Sent Events 方式
         */
        SSE,
        /**
         * Streamable HTTP 方式（MCP 2025 新规范）
         */
        STREAMABLE_HTTP
    }

    /**
     * STDIO 传输配置
     */
    @Data
    public static class StdioConfig {
        /**
         * 执行命令（如 npx, python, java 等）
         */
        private String command;

        /**
         * 命令参数列表
         */
        private List<String> args;

        /**
         * 环境变量
         */
        private Map<String, String> env;

        /**
         * 工作目录
         */
        private String workingDirectory;
    }

    /**
     * HTTP/SSE 传输配置
     */
    @Data
    public static class HttpConfig {
        /**
         * 服务器 URL
         * - SSE: SSE 端点 URL
         * - Streamable HTTP: POST 端点 URL
         */
        private String url;

        /**
         * 请求头（用于认证等）
         */
        private Map<String, String> headers;

        /**
         * API Key（如果需要，会自动添加到 Authorization header）
         */
        private String apiKey;

        /**
         * SSE 消息端点（可选，默认与 url 相同）
         */
        private String messageEndpoint;
    }
}
