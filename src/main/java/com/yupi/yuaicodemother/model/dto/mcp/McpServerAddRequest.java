package com.yupi.yuaicodemother.model.dto.mcp;

import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 添加 MCP Server 请求
 */
@Data
public class McpServerAddRequest implements Serializable {

    /**
     * 服务器名称
     */
    private String name;

    /**
     * 服务器描述
     */
    private String description;

    /**
     * 传输方式 STDIO/SSE/STREAMABLE_HTTP
     */
    private String transportType;

    /**
     * STDIO 配置
     */
    private StdioConfigDTO stdio;

    /**
     * HTTP/SSE 配置
     */
    private HttpConfigDTO http;

    /**
     * 连接超时时间（毫秒）
     */
    private Integer connectionTimeout;

    /**
     * 请求超时时间（毫秒）
     */
    private Integer requestTimeout;

    /**
     * 模板标识（从模板创建时传递）
     */
    private String templateKey;

    /**
     * STDIO 配置
     */
    @Data
    public static class StdioConfigDTO implements Serializable {
        /**
         * 执行命令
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

        private static final long serialVersionUID = 1L;
    }

    /**
     * HTTP/SSE 配置
     */
    @Data
    public static class HttpConfigDTO implements Serializable {
        /**
         * 服务器 URL
         */
        private String url;

        /**
         * 请求头
         */
        private Map<String, String> headers;

        /**
         * API Key
         */
        private String apiKey;

        private static final long serialVersionUID = 1L;
    }

    private static final long serialVersionUID = 1L;
}
