package com.yupi.yuaicodemother.model.dto.mcp;

import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 更新 MCP Server 请求
 */
@Data
public class McpServerUpdateRequest implements Serializable {

    /**
     * 服务器ID
     */
    private Long id;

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
    private McpServerAddRequest.StdioConfigDTO stdio;

    /**
     * HTTP/SSE 配置
     */
    private McpServerAddRequest.HttpConfigDTO http;

    /**
     * 连接超时时间（毫秒）
     */
    private Integer connectionTimeout;

    /**
     * 请求超时时间（毫秒）
     */
    private Integer requestTimeout;

    private static final long serialVersionUID = 1L;
}
