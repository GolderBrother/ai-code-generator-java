package com.yupi.yuaicodemother.service;

import com.yupi.yuaicodemother.model.dto.mcp.McpServerAddRequest;
import com.yupi.yuaicodemother.model.dto.mcp.McpServerUpdateRequest;
import com.yupi.yuaicodemother.model.vo.McpServerVO;
import com.yupi.yuaicodemother.model.vo.McpTemplateVO;

import java.util.List;
import java.util.Map;

/**
 * MCP Server 服务接口
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
public interface McpServerService {

    /**
     * 获取当前用户的 MCP Server 列表
     */
    List<McpServerVO> listServers(Long userId);

    /**
     * 获取单个 MCP Server 详情
     */
    McpServerVO getServerDetail(Long id);

    /**
     * 添加 MCP Server
     */
    Long addServer(McpServerAddRequest request, Long userId);

    /**
     * 更新 MCP Server
     */
    Boolean updateServer(Long id, McpServerUpdateRequest request);

    /**
     * 删除 MCP Server
     */
    Boolean deleteServer(Long id);

    /**
     * 连接 MCP Server
     */
    Boolean connectServer(Long id);

    /**
     * 断开 MCP Server
     */
    Boolean disconnectServer(Long id);

    /**
     * 测试 MCP Server 连接
     */
    Boolean testServerConnection(Long id);

    /**
     * 获取所有 MCP Server 的连接状态
     */
    Map<Long, String> getAllServerStatus(Long userId);

    /**
     * 获取预置的 MCP Server 模板列表
     */
    List<McpTemplateVO> listTemplates();

    /**
     * 从模板创建 MCP Server
     */
    Long createFromTemplate(String templateKey, McpServerAddRequest request, Long userId);

    /**
     * 重新发现工具
     */
    Integer discoverTools(Long serverId);
}
