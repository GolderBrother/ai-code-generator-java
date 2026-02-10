package com.yupi.yuaicodemother.ai.mcp.bridge;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.yupi.yuaicodemother.ai.tools.BaseTool;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

/**
 * MCP 工具包装器
 * 将单个 MCP 工具包装为系统内部的 BaseTool 格式
 * 使 MCP 工具能够与现有的 ToolManager 无缝集成
 */
@Slf4j
public class McpToolWrapper extends BaseTool {

    private final McpToolBridge bridge;
    
    @Getter
    private final String serverName;
    
    private final McpSchema.Tool mcpTool;

    /**
     * 构造函数
     *
     * @param bridge     MCP 工具桥接器
     * @param serverName MCP 服务器名称
     * @param mcpTool    MCP 工具定义
     */
    public McpToolWrapper(McpToolBridge bridge, String serverName, McpSchema.Tool mcpTool) {
        this.bridge = bridge;
        this.serverName = serverName;
        this.mcpTool = mcpTool;
    }

    @Override
    public String getToolName() {
        // 使用 serverName.toolName 格式，确保唯一性
        return "mcp_" + serverName + "_" + mcpTool.name();
    }

    @Override
    public String getDisplayName() {
        // 显示名称：[MCP] 服务器名/工具名
        return "[MCP] " + serverName + "/" + mcpTool.name();
    }

    /**
     * 获取原始 MCP 工具名称
     *
     * @return MCP 工具名称
     */
    public String getMcpToolName() {
        return mcpTool.name();
    }

    /**
     * 获取工具描述
     *
     * @return 工具描述
     */
    public String getDescription() {
        return mcpTool.description() != null ? mcpTool.description() : "";
    }

    /**
     * 获取工具参数 Schema（JSON 格式）
     *
     * @return 参数 Schema
     */
    public String getInputSchema() {
        if (mcpTool.inputSchema() != null) {
            return JSONUtil.toJsonStr(mcpTool.inputSchema());
        }
        return "{}";
    }

    @Override
    public String generateToolRequestResponse() {
        return String.format("\n\n[选择工具] %s\n说明: %s\n\n", 
                getDisplayName(), 
                getDescription());
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        try {
            // 将 JSONObject 转换为 Map
            Map<String, Object> argsMap = new HashMap<>();
            for (String key : arguments.keySet()) {
                argsMap.put(key, arguments.get(key));
            }
            
            // 调用 MCP 工具
            String result = bridge.invokeTool(serverName, mcpTool.name(), argsMap);
            
            return String.format("\n\n[工具执行结果] %s\n%s\n\n", 
                    getDisplayName(), 
                    result);
                    
        } catch (Exception e) {
            log.error("执行 MCP 工具 {} 失败", getToolName(), e);
            return String.format("\n\n[工具执行失败] %s\n错误: %s\n\n", 
                    getDisplayName(), 
                    e.getMessage());
        }
    }

    /**
     * 直接执行工具并返回结果
     *
     * @param arguments 工具参数
     * @return 执行结果
     */
    public String execute(Map<String, Object> arguments) {
        return bridge.invokeTool(serverName, mcpTool.name(), arguments);
    }

    /**
     * 生成用于 LangChain4j 的工具描述（符合 @Tool 注解格式）
     *
     * @return 工具描述字符串
     */
    public String toLangChain4jDescription() {
        StringBuilder sb = new StringBuilder();
        sb.append(getDescription());
        
        // 添加参数说明
        if (mcpTool.inputSchema() != null) {
            sb.append("\n\n参数 Schema: ").append(getInputSchema());
        }
        
        return sb.toString();
    }

    @Override
    public String toString() {
        return "McpToolWrapper{" +
                "server='" + serverName + '\'' +
                ", tool='" + mcpTool.name() + '\'' +
                ", description='" + getDescription() + '\'' +
                '}';
    }
}
