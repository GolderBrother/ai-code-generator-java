package com.yupi.yuaicodemother.ai.tools;

import com.yupi.yuaicodemother.ai.mcp.bridge.McpToolBridge;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 工具管理器
 * 统一管理所有工具，包括内置工具和 MCP 外部工具
 * 提供根据名称获取工具的功能
 */
@Slf4j
@Component
public class ToolManager {

    /**
     * 工具名称到工具实例的映射
     */
    private final Map<String, BaseTool> toolMap = new HashMap<>();

    /**
     * 自动注入所有内置工具
     */
    @Resource
    private BaseTool[] tools;

    /**
     * MCP 工具桥接器（可选，仅当启用 MCP 时注入）
     */
    @Autowired(required = false)
    private McpToolBridge mcpToolBridge;

    /**
     * 初始化工具映射
     */
    @PostConstruct
    public void initTools() {
        // 1. 注册内置工具
        for (BaseTool tool : tools) {
            toolMap.put(tool.getToolName(), tool);
            log.info("注册内置工具: {} -> {}", tool.getToolName(), tool.getDisplayName());
        }
        log.info("内置工具注册完成，共 {} 个", toolMap.size());

        // 2. 注册 MCP 工具（如果启用）
        if (mcpToolBridge != null) {
            registerMcpTools();
        } else {
            log.info("MCP 功能未启用，跳过 MCP 工具注册");
        }
        
        log.info("工具管理器初始化完成，共注册 {} 个工具", toolMap.size());
    }

    /**
     * 注册 MCP 工具
     */
    private void registerMcpTools() {
        try {
            List<BaseTool> mcpTools = mcpToolBridge.discoverAllTools();
            
            for (BaseTool mcpTool : mcpTools) {
                String toolName = mcpTool.getToolName();
                
                // 检查是否与内置工具冲突
                if (toolMap.containsKey(toolName)) {
                    log.warn("MCP 工具 {} 与内置工具冲突，跳过注册", toolName);
                    continue;
                }
                
                toolMap.put(toolName, mcpTool);
                log.info("注册 MCP 工具: {} -> {}", toolName, mcpTool.getDisplayName());
            }
            
            log.info("MCP 工具注册完成，共注册 {} 个", mcpTools.size());
            
        } catch (Exception e) {
            log.error("注册 MCP 工具失败", e);
        }
    }

    /**
     * 刷新 MCP 工具
     * 重新发现并注册 MCP 服务器提供的工具
     */
    public void refreshMcpTools() {
        if (mcpToolBridge == null) {
            log.warn("MCP 功能未启用，无法刷新 MCP 工具");
            return;
        }

        // 移除现有的 MCP 工具
        List<String> mcpToolNames = toolMap.keySet().stream()
                .filter(name -> name.startsWith("mcp_"))
                .toList();
        
        for (String toolName : mcpToolNames) {
            toolMap.remove(toolName);
        }
        
        log.info("已移除 {} 个旧的 MCP 工具", mcpToolNames.size());
        
        // 重新发现并注册
        mcpToolBridge.refreshTools();
        registerMcpTools();
    }

    /**
     * 根据工具名称获取工具实例
     *
     * @param toolName 工具英文名称
     * @return 工具实例
     */
    public BaseTool getTool(String toolName) {
        return toolMap.get(toolName);
    }

    /**
     * 获取已注册的工具集合（仅内置工具）
     *
     * @return 内置工具实例集合
     */
    public BaseTool[] getAllTools() {
        return tools;
    }

    /**
     * 获取所有已注册的工具（包括内置工具和 MCP 工具）
     *
     * @return 所有工具列表
     */
    public List<BaseTool> getAllRegisteredTools() {
        return new ArrayList<>(toolMap.values());
    }

    /**
     * 获取所有 MCP 工具
     *
     * @return MCP 工具列表
     */
    public List<BaseTool> getMcpTools() {
        return toolMap.values().stream()
                .filter(tool -> tool.getToolName().startsWith("mcp_"))
                .toList();
    }

    /**
     * 检查是否有可用的 MCP 工具
     *
     * @return 是否有 MCP 工具
     */
    public boolean hasMcpTools() {
        return mcpToolBridge != null && mcpToolBridge.getToolCount() > 0;
    }

    /**
     * 获取工具总数
     *
     * @return 工具总数
     */
    public int getToolCount() {
        return toolMap.size();
    }
}
