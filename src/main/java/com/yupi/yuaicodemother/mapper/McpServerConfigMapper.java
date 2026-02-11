package com.yupi.yuaicodemother.mapper;

import com.mybatisflex.core.BaseMapper;
import com.yupi.yuaicodemother.model.entity.McpServerConfig;
import org.apache.ibatis.annotations.Update;

/**
 * MCP Server 配置表 Mapper
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
public interface McpServerConfigMapper extends BaseMapper<McpServerConfig> {
    
    /**
     * 软删除：仅更新 is_delete 字段，避免唯一键约束冲突
     */
    @Update("UPDATE mcp_server_config SET is_delete = 1, update_time = NOW() WHERE id = #{id}")
    int softDeleteById(Long id);
}
