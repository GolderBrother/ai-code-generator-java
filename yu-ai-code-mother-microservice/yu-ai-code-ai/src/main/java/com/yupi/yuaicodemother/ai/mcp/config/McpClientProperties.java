package com.yupi.yuaicodemother.ai.mcp.config;

import com.yupi.yuaicodemother.ai.mcp.model.McpServerConfig;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * MCP 客户端配置属性
 * 从 application.yml 读取 MCP 服务器配置
 * 
 * 配置示例:
 * <pre>
 * mcp:
 *   enabled: true
 *   servers:
 *     - name: filesystem
 *       description: 文件系统操作服务器
 *       transport: STDIO
 *       stdio:
 *         command: npx
 *         args:
 *           - -y
 *           - "@modelcontextprotocol/server-filesystem"
 *           - "/path/to/allowed/dir"
 *     - name: database
 *       description: 数据库操作服务器
 *       transport: SSE
 *       http:
 *         url: http://localhost:3000/sse
 *         headers:
 *           Authorization: Bearer xxx
 * </pre>
 */
@Data
@Component
@ConfigurationProperties(prefix = "mcp")
public class McpClientProperties {

    /**
     * 是否启用 MCP 功能
     */
    private boolean enabled = false;

    /**
     * MCP 服务器配置列表
     */
    private List<McpServerConfig> servers = new ArrayList<>();

    /**
     * 全局连接超时时间（毫秒）
     */
    private long globalConnectionTimeout = 30000;

    /**
     * 全局请求超时时间（毫秒）
     */
    private long globalRequestTimeout = 60000;

    /**
     * 连接重试次数
     */
    private int retryAttempts = 3;

    /**
     * 重试间隔时间（毫秒）
     */
    private long retryDelay = 1000;

    /**
     * 是否自动重连
     */
    private boolean autoReconnect = true;

    /**
     * 工具发现间隔时间（毫秒），0 表示不自动刷新
     */
    private long toolDiscoveryInterval = 0;
}
