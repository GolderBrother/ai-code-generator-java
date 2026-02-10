package com.yupi.yuaicodemother.ai.mcp.config;

import com.yupi.yuaicodemother.ai.mcp.client.McpClientManager;
import com.yupi.yuaicodemother.ai.mcp.bridge.McpToolBridge;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MCP 客户端配置类
 * 负责初始化 MCP 相关的 Bean
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(McpClientProperties.class)
@ConditionalOnProperty(prefix = "mcp", name = "enabled", havingValue = "true")
public class McpClientConfig {

    /**
     * 创建 MCP 客户端管理器
     *
     * @param properties MCP 配置属性
     * @return MCP 客户端管理器实例
     */
    @Bean
    public McpClientManager mcpClientManager(McpClientProperties properties) {
        log.info("初始化 MCP 客户端管理器，配置了 {} 个服务器", properties.getServers().size());
        return new McpClientManager(properties);
    }

    /**
     * 创建 MCP 工具桥接器
     *
     * @param clientManager MCP 客户端管理器
     * @return MCP 工具桥接器实例
     */
    @Bean
    public McpToolBridge mcpToolBridge(McpClientManager clientManager) {
        log.info("初始化 MCP 工具桥接器");
        return new McpToolBridge(clientManager);
    }
}
