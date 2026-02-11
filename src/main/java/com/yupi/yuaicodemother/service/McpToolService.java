package com.yupi.yuaicodemother.service;

import java.util.List;
import java.util.Map;

/**
 * MCP 工具服务接口
 */
public interface McpToolService {

    /**
     * 获取用户已启用的 MCP 工具列表
     *
     * @param userId 用户 ID
     * @return 工具信息列表，每个工具包含：
     *         - toolName: 工具名称
     *         - displayName: 工具显示名称
     *         - description: 工具描述
     *         - inputSchemaJson: 输入 Schema（JSON 格式）
     *         - serverId: MCP Server ID
     *         - serverName: MCP Server 名称
     */
    List<Map<String, Object>> getEnabledToolsByUserId(Long userId);

    /**
     * 获取所有已启用的工具
     *
     * @return 工具信息列表
     */
    List<Map<String, Object>> getAllEnabledTools();
}
