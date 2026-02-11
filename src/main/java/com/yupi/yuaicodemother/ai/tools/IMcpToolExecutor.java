package com.yupi.yuaicodemother.ai.tools;

/**
 * MCP 工具执行接口
 * 负责将工具调用转发到 MCP 服务执行
 */
public interface IMcpToolExecutor {

    /**
     * 根据工具名称执行 MCP 工具
     *
     * @param serverId   MCP Server ID
     * @param toolName   工具名称
     * @param arguments  工具参数（JSON 格式）
     * @return 工具执行结果
     * @throws Exception 执行失败时抛出异常
     */
    String executeToolByName(Long serverId, String toolName, String arguments) throws Exception;

    /**
     * 验证工具是否可用
     *
     * @param serverId MCP Server ID
     * @param toolName 工具名称
     * @return true 如果工具可用，false 否则
     */
    boolean isToolAvailable(Long serverId, String toolName);
}
