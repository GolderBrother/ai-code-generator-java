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
     * 用户ID
     */
    private Long userId;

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
         * MCP Server 名称
         */
        private String serverName;

        /**
         * 工具名称
         */
        private String toolName;

        /**
         * 工具描述
         */
        private String toolDescription;

        /**
         * 输入参数 Schema JSON
         */
        private String inputSchemaJson;

        private static final long serialVersionUID = 1L;
    }

    private static final long serialVersionUID = 1L;
}
