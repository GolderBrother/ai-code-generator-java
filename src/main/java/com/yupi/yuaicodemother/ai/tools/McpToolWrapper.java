package com.yupi.yuaicodemother.ai.tools;

import com.yupi.yuaicodemother.ai.model.message.StreamMessageTypeEnum;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;

/**
 * MCP 工具包装器
 * 将已启用的 MCP 工具包装为 BaseTool 以供 LangChain4j 调用
 */
@Slf4j
@Data
@EqualsAndHashCode(callSuper = false)
public class McpToolWrapper extends BaseTool {

    /**
     * 工具名称（英文）
     */
    private String toolName;

    /**
     * 工具显示名称（中文）
     */
    private String displayName;

    /**
     * 工具描述
     */
    private String toolDescription;

    /**
     * 工具输入 Schema（JSON 格式）
     */
    private String inputSchemaJson;

    /**
     * MCP Server ID
     */
    private Long serverId;

    /**
     * MCP Server 名称
     */
    private String serverName;

    /**
     * MCP 工具调用处理器（由 MCP 服务提供）
     */
    private IMcpToolExecutor mcpToolExecutor;

    public McpToolWrapper(String toolName, String displayName, String toolDescription, 
                         String inputSchemaJson, Long serverId, String serverName,
                         IMcpToolExecutor mcpToolExecutor) {
        this.toolName = toolName;
        this.displayName = displayName;
        this.toolDescription = toolDescription;
        this.inputSchemaJson = inputSchemaJson;
        this.serverId = serverId;
        this.serverName = serverName;
        this.mcpToolExecutor = mcpToolExecutor;
    }

    @Override
    public String getToolName() {
        return toolName;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public StreamMessageTypeEnum getMessageType() {
        return StreamMessageTypeEnum.TOOL_EXECUTED;
    }

    @Override
    public String generateToolExecutedResult(cn.hutool.json.JSONObject arguments) {
        return String.format("MCP 工具 '%s' 执行完成", displayName);
    }

    /**
     * 执行 MCP 工具
     * 由 LangChain4j 调用
     */
    public String execute(ToolExecutionRequest request) {
        try {
            log.info("执行 MCP 工具: {} (Server: {})", toolName, serverName);
            
            if (mcpToolExecutor == null) {
                return "Error: MCP tool executor not initialized";
            }

            // 调用 MCP 执行器
            return mcpToolExecutor.executeToolByName(
                    serverId, 
                    toolName, 
                    request.arguments()
            );
        } catch (Exception e) {
            log.error("MCP 工具执行失败: {} (Server: {})", toolName, serverName, e);
            return "Error: " + e.getMessage();
        }
    }
}
