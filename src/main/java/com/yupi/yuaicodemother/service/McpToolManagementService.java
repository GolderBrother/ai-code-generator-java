package com.yupi.yuaicodemother.service;

import com.yupi.yuaicodemother.model.dto.mcp.McpToolEnableRequest;
import com.yupi.yuaicodemother.model.vo.McpToolVO;

import java.util.List;

/**
 * MCP 工具管理服务接口
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
public interface McpToolManagementService {

    /**
     * 获取所有可用的 MCP 工具
     */
    List<McpToolVO> listAllTools();

    /**
     * 获取指定服务器的 MCP 工具
     */
    List<McpToolVO> listServerTools(Long serverId);

    /**
     * 获取用户已启用的工具列表
     */
    List<McpToolVO> listEnabledTools(Long userId);

    /**
     * 启用指定的工具
     */
    Boolean enableTools(McpToolEnableRequest request);

    /**
     * 禁用指定的工具
     */
    Boolean disableTools(McpToolEnableRequest request);

    /**
     * 重新发现工具
     */
    Integer discoverTools(Long serverId);
}
