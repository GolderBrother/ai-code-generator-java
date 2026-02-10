package com.yupi.yuaicodemother.model.dto.mcp;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 启用/禁用 MCP 工具请求
 */
@Data
public class McpToolEnableRequest implements Serializable {

    /**
     * 要操作的工具列表
     */
    private List<ToolItem> tools;

    /**
     * 工具项
     */
    @Data
    public static class ToolItem implements Serializable {
        /**
         * MCP Server ID
         */
        private Long serverId;

        /**
         * 工具名称
         */
        private String toolName;

        private static final long serialVersionUID = 1L;
    }

    private static final long serialVersionUID = 1L;
}
