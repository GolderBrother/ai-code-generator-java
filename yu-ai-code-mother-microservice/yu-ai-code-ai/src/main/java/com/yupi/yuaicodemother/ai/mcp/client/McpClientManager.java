package com.yupi.yuaicodemother.ai.mcp.client;

import com.yupi.yuaicodemother.ai.mcp.config.McpClientProperties;
import com.yupi.yuaicodemother.ai.mcp.model.McpServerConfig;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MCP 客户端管理器
 * 负责管理与外部 MCP Server 的连接生命周期
 * 支持 STDIO、SSE、Streamable HTTP 三种传输方式
 * 支持按用户维度管理连接
 */
@Slf4j
public class McpClientManager {

    private final McpClientProperties properties;
    
    /**
     * 全局客户端映射：服务器名称 -> MCP 客户端实例
     * 用于配置文件中的全局 MCP Server
     */
    private final Map<String, McpSyncClient> globalClientMap = new ConcurrentHashMap<>();
    
    /**
     * 用户级客户端映射：用户ID -> (服务器ID -> MCP 客户端实例)
     * 用于用户自定义的 MCP Server
     */
    private final Map<Long, Map<Long, McpSyncClient>> userClientMap = new ConcurrentHashMap<>();
    
    /**
     * 全局工具缓存：服务器名称 -> 可用工具列表
     */
    private final Map<String, List<McpSchema.Tool>> globalToolCache = new ConcurrentHashMap<>();
    
    /**
     * 用户级工具缓存：用户ID -> (服务器ID -> 可用工具列表)
     */
    private final Map<Long, Map<Long, List<McpSchema.Tool>>> userToolCache = new ConcurrentHashMap<>();

    /**
     * 全局连接状态：服务器名称 -> 连接状态
     */
    private final Map<String, ConnectionStatus> globalStatusMap = new ConcurrentHashMap<>();
    
    /**
     * 用户级连接状态：用户ID -> (服务器ID -> 连接状态)
     */
    private final Map<Long, Map<Long, ConnectionStatus>> userStatusMap = new ConcurrentHashMap<>();
    
    /**
     * 用户级连接错误：用户ID -> (服务器ID -> 错误信息)
     */
    private final Map<Long, Map<Long, String>> userErrorMap = new ConcurrentHashMap<>();

    public McpClientManager(McpClientProperties properties) {
        this.properties = properties;
    }

    /**
     * 初始化全局配置的 MCP 服务器连接
     */
    @PostConstruct
    public void init() {
        if (!properties.isEnabled()) {
            log.info("MCP 功能未启用，跳过初始化");
            return;
        }

        log.info("开始初始化全局 MCP 客户端连接...");
        
        for (McpServerConfig serverConfig : properties.getServers()) {
            if (!serverConfig.isEnabled()) {
                log.info("服务器 {} 已禁用，跳过", serverConfig.getName());
                continue;
            }
            
            try {
                connectGlobalServer(serverConfig);
            } catch (Exception e) {
                log.error("连接到全局 MCP 服务器 {} 失败: {}", serverConfig.getName(), e.getMessage());
                globalStatusMap.put(serverConfig.getName(), ConnectionStatus.FAILED);
            }
        }
        
        log.info("全局 MCP 客户端初始化完成，成功连接 {} 个服务器", 
                globalStatusMap.values().stream().filter(s -> s == ConnectionStatus.CONNECTED).count());
    }

    /**
     * 连接全局 MCP 服务器
     */
    private void connectGlobalServer(McpServerConfig config) {
        String serverName = config.getName();
        log.info("正在连接到全局 MCP 服务器: {} ({})", serverName, config.getTransport());
        
        globalStatusMap.put(serverName, ConnectionStatus.CONNECTING);
        
        try {
            McpSyncClient client = createClient(config);
            
            McpSchema.InitializeResult initResult = client.initialize();
            log.info("全局服务器 {} 初始化成功: {} v{}", 
                    serverName, 
                    initResult.serverInfo().name(),
                    initResult.serverInfo().version());
            
            globalClientMap.put(serverName, client);
            globalStatusMap.put(serverName, ConnectionStatus.CONNECTED);
            
            discoverGlobalTools(serverName);
            
        } catch (Exception e) {
            log.error("连接全局服务器 {} 失败", serverName, e);
            globalStatusMap.put(serverName, ConnectionStatus.FAILED);
            throw new RuntimeException("Failed to connect to global MCP server: " + serverName, e);
        }
    }

    /**
     * 连接用户级 MCP 服务器
     *
     * @param userId 用户ID
     * @param config 服务器配置
     * @return 是否连接成功
     */
    public boolean connectUserServer(Long userId, McpServerConfig config) {
        Long serverId = config.getId();
        log.info("正在为用户 {} 连接 MCP 服务器: {} (id={}, transport={})", 
                userId, config.getName(), serverId, config.getTransport());
        
        // 初始化用户映射
        userClientMap.computeIfAbsent(userId, k -> new ConcurrentHashMap<>());
        userStatusMap.computeIfAbsent(userId, k -> new ConcurrentHashMap<>());
        userToolCache.computeIfAbsent(userId, k -> new ConcurrentHashMap<>());
        userErrorMap.computeIfAbsent(userId, k -> new ConcurrentHashMap<>());
        
        userStatusMap.get(userId).put(serverId, ConnectionStatus.CONNECTING);
        userErrorMap.get(userId).remove(serverId);
        
        try {
            McpSyncClient client = createClient(config);
            
            McpSchema.InitializeResult initResult = client.initialize();
            log.info("用户 {} 的服务器 {} 初始化成功: {} v{}", 
                    userId, config.getName(),
                    initResult.serverInfo().name(),
                    initResult.serverInfo().version());
            
            userClientMap.get(userId).put(serverId, client);
            userStatusMap.get(userId).put(serverId, ConnectionStatus.CONNECTED);
            
            discoverUserTools(userId, serverId);
            
            return true;
            
        } catch (Exception e) {
            log.error("用户 {} 连接服务器 {} 失败", userId, config.getName(), e);
            userStatusMap.get(userId).put(serverId, ConnectionStatus.FAILED);
            userErrorMap.get(userId).put(serverId, e.getMessage());
            return false;
        }
    }

    /**
     * 创建 MCP 客户端实例
     */
    private McpSyncClient createClient(McpServerConfig config) {
        return switch (config.getTransport()) {
            case STDIO -> createStdioClient(config);
            case SSE -> createSseClient(config);
            case STREAMABLE_HTTP -> createStreamableHttpClient(config);
        };
    }

    /**
     * 创建 STDIO 传输方式的客户端
     */
    private McpSyncClient createStdioClient(McpServerConfig config) {
        McpServerConfig.StdioConfig stdioConfig = config.getStdio();
        if (stdioConfig == null || stdioConfig.getCommand() == null) {
            throw new IllegalArgumentException("STDIO 配置缺失 command");
        }

        List<String> args = stdioConfig.getArgs() != null ? 
                stdioConfig.getArgs() : Collections.emptyList();
        
        Map<String, String> env = stdioConfig.getEnv() != null ?
                stdioConfig.getEnv() : Collections.emptyMap();

        ServerParameters serverParams = ServerParameters.builder(stdioConfig.getCommand())
                .args(args.toArray(new String[0]))
                .env(env)
                .build();

        StdioClientTransport transport = new StdioClientTransport(serverParams);
        
        return McpClient.sync(transport)
                .requestTimeout(Duration.ofMillis(config.getRequestTimeout()))
                .build();
    }

    /**
     * 创建 SSE 传输方式的客户端
     */
    private McpSyncClient createSseClient(McpServerConfig config) {
        McpServerConfig.HttpConfig httpConfig = config.getHttp();
        if (httpConfig == null || httpConfig.getUrl() == null) {
            throw new IllegalArgumentException("SSE 配置缺失 url");
        }

        HttpClientSseClientTransport.Builder builder = HttpClientSseClientTransport.builder(httpConfig.getUrl());
        
        // 添加请求头
        if (httpConfig.getHeaders() != null && !httpConfig.getHeaders().isEmpty()) {
            builder.customizeRequest(requestBuilder -> {
                httpConfig.getHeaders().forEach(requestBuilder::header);
            });
        }
        
        // 添加 API Key 认证
        if (httpConfig.getApiKey() != null && !httpConfig.getApiKey().isEmpty()) {
            builder.customizeRequest(requestBuilder -> {
                requestBuilder.header("Authorization", "Bearer " + httpConfig.getApiKey());
            });
        }

        HttpClientSseClientTransport transport = builder.build();
        
        return McpClient.sync(transport)
                .requestTimeout(Duration.ofMillis(config.getRequestTimeout()))
                .build();
    }

    /**
     * 创建 Streamable HTTP 传输方式的客户端
     */
    private McpSyncClient createStreamableHttpClient(McpServerConfig config) {
        McpServerConfig.HttpConfig httpConfig = config.getHttp();
        if (httpConfig == null || httpConfig.getUrl() == null) {
            throw new IllegalArgumentException("Streamable HTTP 配置缺失 url");
        }

        HttpClientStreamableHttpTransport.Builder builder = HttpClientStreamableHttpTransport.builder(httpConfig.getUrl());
        
        // 添加请求头
        if (httpConfig.getHeaders() != null && !httpConfig.getHeaders().isEmpty()) {
            builder.customizeRequest(requestBuilder -> {
                httpConfig.getHeaders().forEach(requestBuilder::header);
            });
        }
        
        // 添加 API Key 认证
        if (httpConfig.getApiKey() != null && !httpConfig.getApiKey().isEmpty()) {
            builder.customizeRequest(requestBuilder -> {
                requestBuilder.header("Authorization", "Bearer " + httpConfig.getApiKey());
            });
        }

        HttpClientStreamableHttpTransport transport = builder.build();
        
        return McpClient.sync(transport)
                .requestTimeout(Duration.ofMillis(config.getRequestTimeout()))
                .build();
    }

    /**
     * 发现全局服务器的工具
     */
    public void discoverGlobalTools(String serverName) {
        McpSyncClient client = globalClientMap.get(serverName);
        if (client == null) {
            log.warn("全局服务器 {} 未连接，无法发现工具", serverName);
            return;
        }

        try {
            McpSchema.ListToolsResult result = client.listTools();
            List<McpSchema.Tool> tools = result.tools();
            
            globalToolCache.put(serverName, tools);
            log.info("全局服务器 {} 发现 {} 个工具: {}", 
                    serverName, 
                    tools.size(),
                    tools.stream().map(McpSchema.Tool::name).toList());
            
        } catch (Exception e) {
            log.error("发现全局服务器 {} 工具失败", serverName, e);
        }
    }

    /**
     * 发现用户服务器的工具
     */
    public void discoverUserTools(Long userId, Long serverId) {
        Map<Long, McpSyncClient> userClients = userClientMap.get(userId);
        if (userClients == null) {
            log.warn("用户 {} 没有客户端映射", userId);
            return;
        }
        
        McpSyncClient client = userClients.get(serverId);
        if (client == null) {
            log.warn("用户 {} 的服务器 {} 未连接，无法发现工具", userId, serverId);
            return;
        }

        try {
            McpSchema.ListToolsResult result = client.listTools();
            List<McpSchema.Tool> tools = result.tools();
            
            userToolCache.computeIfAbsent(userId, k -> new ConcurrentHashMap<>())
                    .put(serverId, tools);
            log.info("用户 {} 的服务器 {} 发现 {} 个工具", userId, serverId, tools.size());
            
        } catch (Exception e) {
            log.error("发现用户 {} 服务器 {} 工具失败", userId, serverId, e);
        }
    }

    /**
     * 调用全局服务器上的工具
     */
    public McpSchema.CallToolResult callGlobalTool(String serverName, String toolName, Map<String, Object> arguments) {
        McpSyncClient client = globalClientMap.get(serverName);
        if (client == null) {
            throw new IllegalStateException("全局服务器 " + serverName + " 未连接");
        }

        log.debug("调用全局工具: {}.{} 参数: {}", serverName, toolName, arguments);
        
        try {
            return client.callTool(new McpSchema.CallToolRequest(toolName, arguments));
        } catch (Exception e) {
            log.error("调用全局工具 {}.{} 失败", serverName, toolName, e);
            throw new RuntimeException("Tool call failed: " + serverName + "." + toolName, e);
        }
    }

    /**
     * 调用用户服务器上的工具
     */
    public McpSchema.CallToolResult callUserTool(Long userId, Long serverId, String toolName, Map<String, Object> arguments) {
        Map<Long, McpSyncClient> userClients = userClientMap.get(userId);
        if (userClients == null) {
            throw new IllegalStateException("用户 " + userId + " 没有连接的服务器");
        }
        
        McpSyncClient client = userClients.get(serverId);
        if (client == null) {
            throw new IllegalStateException("用户 " + userId + " 的服务器 " + serverId + " 未连接");
        }

        log.debug("调用用户 {} 服务器 {} 工具: {} 参数: {}", userId, serverId, toolName, arguments);
        
        try {
            return client.callTool(new McpSchema.CallToolRequest(toolName, arguments));
        } catch (Exception e) {
            log.error("调用用户 {} 服务器 {} 工具 {} 失败", userId, serverId, toolName, e);
            throw new RuntimeException("User tool call failed", e);
        }
    }

    /**
     * 获取全局服务器的工具列表
     */
    public List<McpSchema.Tool> getGlobalTools(String serverName) {
        return globalToolCache.getOrDefault(serverName, Collections.emptyList());
    }

    /**
     * 获取用户服务器的工具列表
     */
    public List<McpSchema.Tool> getUserTools(Long userId, Long serverId) {
        Map<Long, List<McpSchema.Tool>> userTools = userToolCache.get(userId);
        if (userTools == null) {
            return Collections.emptyList();
        }
        return userTools.getOrDefault(serverId, Collections.emptyList());
    }

    /**
     * 获取所有全局服务器的工具
     */
    public Map<String, List<McpSchema.Tool>> getAllGlobalTools() {
        return new HashMap<>(globalToolCache);
    }

    /**
     * 获取用户所有服务器的工具
     */
    public Map<Long, List<McpSchema.Tool>> getAllUserTools(Long userId) {
        Map<Long, List<McpSchema.Tool>> userTools = userToolCache.get(userId);
        return userTools != null ? new HashMap<>(userTools) : Collections.emptyMap();
    }

    /**
     * 获取全局服务器连接状态
     */
    public ConnectionStatus getGlobalServerStatus(String serverName) {
        return globalStatusMap.getOrDefault(serverName, ConnectionStatus.DISCONNECTED);
    }

    /**
     * 获取用户服务器连接状态
     */
    public ConnectionStatus getUserServerStatus(Long userId, Long serverId) {
        Map<Long, ConnectionStatus> userStatuses = userStatusMap.get(userId);
        if (userStatuses == null) {
            return ConnectionStatus.DISCONNECTED;
        }
        return userStatuses.getOrDefault(serverId, ConnectionStatus.DISCONNECTED);
    }

    /**
     * 获取用户服务器连接错误信息
     */
    public String getUserServerError(Long userId, Long serverId) {
        Map<Long, String> userErrors = userErrorMap.get(userId);
        if (userErrors == null) {
            return null;
        }
        return userErrors.get(serverId);
    }

    /**
     * 获取用户所有服务器的连接状态
     */
    public Map<Long, ConnectionStatus> getAllUserServerStatuses(Long userId) {
        Map<Long, ConnectionStatus> userStatuses = userStatusMap.get(userId);
        return userStatuses != null ? new HashMap<>(userStatuses) : Collections.emptyMap();
    }

    /**
     * 断开用户服务器连接
     */
    public void disconnectUserServer(Long userId, Long serverId) {
        Map<Long, McpSyncClient> userClients = userClientMap.get(userId);
        if (userClients != null) {
            McpSyncClient client = userClients.remove(serverId);
            if (client != null) {
                try {
                    client.close();
                    log.info("已断开用户 {} 服务器 {} 连接", userId, serverId);
                } catch (Exception e) {
                    log.warn("断开用户 {} 服务器 {} 连接时发生错误", userId, serverId, e);
                }
            }
        }
        
        // 清理缓存
        Map<Long, List<McpSchema.Tool>> userTools = userToolCache.get(userId);
        if (userTools != null) {
            userTools.remove(serverId);
        }
        
        Map<Long, ConnectionStatus> userStatuses = userStatusMap.get(userId);
        if (userStatuses != null) {
            userStatuses.put(serverId, ConnectionStatus.DISCONNECTED);
        }
        
        Map<Long, String> userErrors = userErrorMap.get(userId);
        if (userErrors != null) {
            userErrors.remove(serverId);
        }
    }

    /**
     * 断开用户所有服务器连接
     */
    public void disconnectAllUserServers(Long userId) {
        Map<Long, McpSyncClient> userClients = userClientMap.get(userId);
        if (userClients != null) {
            for (Long serverId : new ArrayList<>(userClients.keySet())) {
                disconnectUserServer(userId, serverId);
            }
        }
    }

    /**
     * 测试服务器连接
     */
    public boolean testConnection(McpServerConfig config) {
        try {
            McpSyncClient client = createClient(config);
            McpSchema.InitializeResult initResult = client.initialize();
            client.close();
            log.info("测试连接成功: {} v{}", 
                    initResult.serverInfo().name(),
                    initResult.serverInfo().version());
            return true;
        } catch (Exception e) {
            log.error("测试连接失败: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 关闭所有连接
     */
    @PreDestroy
    public void shutdown() {
        log.info("正在关闭所有 MCP 客户端连接...");
        
        // 关闭全局连接
        for (String serverName : new ArrayList<>(globalClientMap.keySet())) {
            McpSyncClient client = globalClientMap.remove(serverName);
            if (client != null) {
                try {
                    client.close();
                } catch (Exception e) {
                    log.warn("关闭全局服务器 {} 连接时发生错误", serverName, e);
                }
            }
        }
        
        // 关闭用户连接
        for (Long userId : new ArrayList<>(userClientMap.keySet())) {
            disconnectAllUserServers(userId);
        }
        
        log.info("所有 MCP 客户端连接已关闭");
    }

    /**
     * 连接状态枚举
     */
    public enum ConnectionStatus {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        FAILED
    }
}
