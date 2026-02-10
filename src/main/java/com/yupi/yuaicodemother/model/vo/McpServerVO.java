package com.yupi.yuaicodemother.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * MCP Server 视图对象
 */
@Data
public class McpServerVO implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 服务器名称
     */
    private String name;

    /**
     * 服务器描述
     */
    private String description;

    /**
     * 是否启用
     */
    private Boolean enabled;

    /**
     * 传输方式 STDIO/SSE/STREAMABLE_HTTP
     */
    private String transportType;

    /**
     * STDIO 配置
     */
    private StdioConfigVO stdio;

    /**
     * HTTP/SSE 配置
     */
    private HttpConfigVO http;

    /**
     * 连接超时时间（毫秒）
     */
    private Integer connectionTimeout;

    /**
     * 请求超时时间（毫秒）
     */
    private Integer requestTimeout;

    /**
     * 连接状态：CONNECTED/CONNECTING/DISCONNECTED/FAILED
     */
    private String connectionStatus;

    /**
     * 连接错误信息
     */
    private String connectionError;

    /**
     * 工具数量
     */
    private Integer toolCount;

    /**
     * 已启用工具数量
     */
    private Integer enabledToolCount;

    /**
     * 是否为模板
     */
    private Boolean isTemplate;

    /**
     * 模板标识
     */
    private String templateKey;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * STDIO 配置 VO
     */
    @Data
    public static class StdioConfigVO implements Serializable {
        private String command;
        private List<String> args;
        private Map<String, String> env;
        private String workingDirectory;
        private static final long serialVersionUID = 1L;
    }

    /**
     * HTTP/SSE 配置 VO
     */
    @Data
    public static class HttpConfigVO implements Serializable {
        private String url;
        private Map<String, String> headers;
        // 不返回 apiKey，安全考虑
        private Boolean hasApiKey;
        private static final long serialVersionUID = 1L;
    }

    private static final long serialVersionUID = 1L;
}
