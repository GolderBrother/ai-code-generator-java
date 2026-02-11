package com.yupi.yuaicodemother.ai.tools;

import com.yupi.yuaicodemother.service.McpToolService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MCP 工具动态加载器
 * 负责从数据库加载已启用的 MCP 工具，并转换为 LangChain4j 可调用的工具
 */
@Slf4j
@Component
public class McpToolDynamicLoader {

    @Resource
    private McpToolService mcpToolService;

    @Autowired(required = false)
    private IMcpToolExecutor mcpToolExecutor;

    /**
     * 缓存已加载的 MCP 工具包装器
     * Key: toolName, Value: McpToolWrapper
     */
    private final Map<String, McpToolWrapper> mcpToolCache = new ConcurrentHashMap<>();

    /**
     * 加载用户的已启用 MCP 工具
     *
     * @param userId 用户 ID
     * @return MCP 工具包装器数组
     */
    public McpToolWrapper[] loadEnabledMcpTools(Long userId) {
        try {
            log.info("为用户 {} 加载已启用的 MCP 工具", userId);

            // 从服务获取用户已启用的 MCP 工具
            List<McpToolWrapper> toolWrappers = new ArrayList<>();
            
            if (mcpToolService != null) {
                List<Map<String, Object>> enabledTools = mcpToolService.getEnabledToolsByUserId(userId);
                
                for (Map<String, Object> toolInfo : enabledTools) {
                    try {
                        String toolName = (String) toolInfo.get("toolName");
                        String displayName = (String) toolInfo.get("displayName");
                        // 兼容两种 key：description 和 toolDescription
                        String description = (String) toolInfo.get("description");
                        if (description == null) {
                            description = (String) toolInfo.get("toolDescription");
                        }
                        String inputSchema = (String) toolInfo.get("inputSchemaJson");
                        Long serverId = ((Number) toolInfo.get("serverId")).longValue();
                        String serverName = (String) toolInfo.get("serverName");

                        if (toolName == null || toolName.isEmpty()) {
                            log.warn("工具名称为空，跳过");
                            continue;
                        }

                        // 创建工具包装器
                        McpToolWrapper wrapper = new McpToolWrapper(
                                toolName,
                                displayName != null ? displayName : toolName,
                                description != null ? description : "",
                                inputSchema != null ? inputSchema : "{}",
                                serverId,
                                serverName != null ? serverName : "Unknown",
                                mcpToolExecutor
                        );

                        toolWrappers.add(wrapper);
                        mcpToolCache.put(toolName, wrapper);
                        log.info("已加载 MCP 工具: {} (Server: {})", toolName, serverName);
                    } catch (Exception e) {
                        log.error("加载 MCP 工具失败，工具信息: {}", toolInfo, e);
                    }
                }
            }

            log.info("为用户 {} 加载了 {} 个 MCP 工具", userId, toolWrappers.size());
            return toolWrappers.toArray(new McpToolWrapper[0]);
        } catch (Exception e) {
            log.error("加载用户 {} 的 MCP 工具失败", userId, e);
            return new McpToolWrapper[0];
        }
    }

    /**
     * 清空工具缓存
     */
    public void clearCache() {
        mcpToolCache.clear();
        log.info("MCP 工具缓存已清空");
    }

    /**
     * 获取已缓存的工具
     *
     * @param toolName 工具名称
     * @return 工具包装器，如果不存在则返回 null
     */
    public McpToolWrapper getCachedTool(String toolName) {
        return mcpToolCache.get(toolName);
    }
}
