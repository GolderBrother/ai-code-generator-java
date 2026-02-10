package com.yupi.yuaicodemother.ai.mcp.bridge;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.yupi.yuaicodemother.ai.mcp.client.McpClientManager;
import com.yupi.yuaicodemother.ai.tools.BaseTool;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MCP 工具桥接器
 * 将 MCP Server 提供的工具转换为系统内部的 BaseTool 格式
 * 实现 MCP 工具与 LangChain4j 工具系统的集成
 */
@Slf4j
public class McpToolBridge {

    private final McpClientManager clientManager;

    /**
     * 缓存的工具包装器
     * key: serverName.toolName
     */
    private final Map<String, McpToolWrapper> wrapperCache = new HashMap<>();

    public McpToolBridge(McpClientManager clientManager) {
        this.clientManager = clientManager;
    }

    /**
     * 发现并转换所有 MCP Server 的工具
     *
     * @return 转换后的 BaseTool 列表
     */
    public List<BaseTool> discoverAllTools() {
        List<BaseTool> tools = new ArrayList<>();
        
        Map<String, List<McpSchema.Tool>> allTools = clientManager.getAllTools();
        
        for (Map.Entry<String, List<McpSchema.Tool>> entry : allTools.entrySet()) {
            String serverName = entry.getKey();
            List<McpSchema.Tool> mcpTools = entry.getValue();
            
            for (McpSchema.Tool mcpTool : mcpTools) {
                McpToolWrapper wrapper = createWrapper(serverName, mcpTool);
                tools.add(wrapper);
                
                String cacheKey = serverName + "." + mcpTool.name();
                wrapperCache.put(cacheKey, wrapper);
            }
        }
        
        log.info("MCP 工具桥接器发现并转换了 {} 个工具", tools.size());
        return tools;
    }

    /**
     * 发现指定服务器的工具
     *
     * @param serverName 服务器名称
     * @return 转换后的 BaseTool 列表
     */
    public List<BaseTool> discoverTools(String serverName) {
        List<BaseTool> tools = new ArrayList<>();
        
        List<McpSchema.Tool> mcpTools = clientManager.getTools(serverName);
        
        for (McpSchema.Tool mcpTool : mcpTools) {
            McpToolWrapper wrapper = createWrapper(serverName, mcpTool);
            tools.add(wrapper);
            
            String cacheKey = serverName + "." + mcpTool.name();
            wrapperCache.put(cacheKey, wrapper);
        }
        
        return tools;
    }

    /**
     * 调用 MCP 工具
     *
     * @param serverName 服务器名称
     * @param toolName   工具名称
     * @param arguments  工具参数
     * @return 工具执行结果（JSON 字符串）
     */
    public String invokeTool(String serverName, String toolName, Map<String, Object> arguments) {
        try {
            McpSchema.CallToolResult result = clientManager.callTool(serverName, toolName, arguments);
            
            // 将结果转换为 JSON 字符串
            return formatToolResult(result);
            
        } catch (Exception e) {
            log.error("调用 MCP 工具 {}.{} 失败", serverName, toolName, e);
            return JSONUtil.toJsonStr(Map.of(
                    "success", false,
                    "error", e.getMessage()
            ));
        }
    }

    /**
     * 获取缓存的工具包装器
     *
     * @param serverName 服务器名称
     * @param toolName   工具名称
     * @return 工具包装器，如果不存在返回 null
     */
    public McpToolWrapper getWrapper(String serverName, String toolName) {
        return wrapperCache.get(serverName + "." + toolName);
    }

    /**
     * 创建工具包装器
     *
     * @param serverName 服务器名称
     * @param mcpTool    MCP 工具定义
     * @return 工具包装器
     */
    private McpToolWrapper createWrapper(String serverName, McpSchema.Tool mcpTool) {
        return new McpToolWrapper(this, serverName, mcpTool);
    }

    /**
     * 格式化工具执行结果
     *
     * @param result MCP 工具调用结果
     * @return 格式化的 JSON 字符串
     */
    private String formatToolResult(McpSchema.CallToolResult result) {
        Map<String, Object> formattedResult = new HashMap<>();
        formattedResult.put("success", !result.isError());
        
        // 处理内容列表
        List<Map<String, Object>> contents = new ArrayList<>();
        for (McpSchema.Content content : result.content()) {
            Map<String, Object> contentMap = new HashMap<>();
            
            if (content instanceof McpSchema.TextContent textContent) {
                contentMap.put("type", "text");
                contentMap.put("text", textContent.text());
            } else if (content instanceof McpSchema.ImageContent imageContent) {
                contentMap.put("type", "image");
                contentMap.put("data", imageContent.data());
                contentMap.put("mimeType", imageContent.mimeType());
            } else if (content instanceof McpSchema.ResourceContent resourceContent) {
                contentMap.put("type", "resource");
                contentMap.put("uri", resourceContent.resource().uri());
                contentMap.put("text", resourceContent.resource().text());
            }
            
            contents.add(contentMap);
        }
        
        formattedResult.put("content", contents);
        
        // 简化输出：如果只有一个文本内容，直接返回文本
        if (contents.size() == 1 && "text".equals(contents.get(0).get("type"))) {
            return (String) contents.get(0).get("text");
        }
        
        return JSONUtil.toJsonStr(formattedResult);
    }

    /**
     * 刷新所有服务器的工具缓存
     */
    public void refreshTools() {
        wrapperCache.clear();
        
        for (String serverName : clientManager.getConnectedServers()) {
            clientManager.discoverTools(serverName);
        }
        
        discoverAllTools();
    }

    /**
     * 获取所有已注册的 MCP 工具数量
     *
     * @return 工具数量
     */
    public int getToolCount() {
        return wrapperCache.size();
    }
}
