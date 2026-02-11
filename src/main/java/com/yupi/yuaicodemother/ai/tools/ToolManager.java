package com.yupi.yuaicodemother.ai.tools;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 工具管理器
 * 统一管理所有工具（包括内置工具、MCP 工具和 Skill 工具），提供根据名称获取工具的功能
 */
@Slf4j
@Component
public class ToolManager {

    /**
     * 工具名称到工具实例的映射
     */
    private final Map<String, BaseTool> toolMap = new ConcurrentHashMap<>();

    /**
     * 自动注入所有内置工具
     */
    @Resource
    private BaseTool[] tools;

    @Autowired(required = false)
    private McpToolDynamicLoader mcpToolDynamicLoader;

    @Autowired(required = false)
    private SkillDynamicLoader skillDynamicLoader;

    /**
     * 初始化工具映射
     */
    @PostConstruct
    public void initTools() {
        // 注册内置工具
        for (BaseTool tool : tools) {
            toolMap.put(tool.getToolName(), tool);
            log.info("注册内置工具: {} -> {}", tool.getToolName(), tool.getDisplayName());
        }
        log.info("工具管理器初始化完成，共注册 {} 个内置工具", toolMap.size());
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
     * 获取已注册的工具集合（包括内置工具和 MCP 工具）
     *
     * @return 工具实例集合
     */
    public BaseTool[] getAllTools() {
        return toolMap.values().toArray(new BaseTool[0]);
    }

    /**
     * 为指定用户动态加载工具（包括 MCP 工具和 Skill 工具）
     * 
     * @param userId 用户 ID
     * @return 包含内置工具、用户 MCP 工具和 Skill 工具的完整工具集合
     */
    public BaseTool[] loadToolsForUser(Long userId) {
        List<BaseTool> allTools = new ArrayList<>(toolMap.values());

        // 加载 MCP 工具
        if (mcpToolDynamicLoader != null) {
            try {
                McpToolWrapper[] mcpTools = mcpToolDynamicLoader.loadEnabledMcpTools(userId);
                for (McpToolWrapper mcpTool : mcpTools) {
                    allTools.add(mcpTool);
                    toolMap.put(mcpTool.getToolName(), mcpTool);
                    log.info("为用户 {} 加载 MCP 工具: {}", userId, mcpTool.getToolName());
                }
            } catch (Exception e) {
                log.warn("为用户 {} 加载 MCP 工具失败", userId, e);
            }
        }

        // ⭐ 加载 Skill 工具
        if (skillDynamicLoader != null) {
            try {
                SkillToolWrapper[] skillTools = skillDynamicLoader.loadEnabledSkills(userId);
                for (SkillToolWrapper skillTool : skillTools) {
                    allTools.add(skillTool);
                    toolMap.put(skillTool.getToolName(), skillTool);
                    log.info("为用户 {} 加载 Skill 工具: {}", userId, skillTool.getToolName());
                }
            } catch (Exception e) {
                log.warn("为用户 {} 加载 Skill 工具失败", userId, e);
            }
        }

        return allTools.toArray(new BaseTool[0]);
    }

    /**
     * 注册新的工具（用于动态添加工具）
     *
     * @param toolName 工具名称
     * @param tool     工具实例
     */
    public void registerTool(String toolName, BaseTool tool) {
        toolMap.put(toolName, tool);
        log.info("注册工具: {} -> {}", toolName, tool.getDisplayName());
    }

    /**
     * 移除指定工具
     *
     * @param toolName 工具名称
     */
    public void removeTool(String toolName) {
        BaseTool removed = toolMap.remove(toolName);
        if (removed != null) {
            log.info("移除工具: {}", toolName);
        }
    }

    /**
     * 清空所有 MCP 工具（保留内置工具）
     */
    public void clearMcpTools() {
        toolMap.entrySet().removeIf(entry -> entry.getValue() instanceof McpToolWrapper);
        if (mcpToolDynamicLoader != null) {
            mcpToolDynamicLoader.clearCache();
        }
        log.info("已清空所有 MCP 工具");
    }

    /**
     * 清空所有 Skill 工具（保留内置工具）
     */
    public void clearSkillTools() {
        toolMap.entrySet().removeIf(entry -> entry.getValue() instanceof SkillToolWrapper);
        if (skillDynamicLoader != null) {
            skillDynamicLoader.clearCache();
        }
        log.info("已清空所有 Skill 工具");
    }
}
