package com.yupi.yuaicodemother.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.yupi.yuaicodemother.mapper.McpToolEnableMapper;
import com.yupi.yuaicodemother.model.dto.mcp.McpToolEnableRequest;
import com.yupi.yuaicodemother.model.entity.McpToolEnable;
import com.yupi.yuaicodemother.model.vo.McpToolVO;
import com.yupi.yuaicodemother.service.McpToolManagementService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * MCP 工具管理服务实现
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Slf4j
@Service
public class McpToolManagementServiceImpl implements McpToolManagementService {

    @Autowired
    private McpToolEnableMapper mcpToolEnableMapper;

    @Override
    public List<McpToolVO> listAllTools() {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(McpToolEnable::getIsDelete).eq(0);
        
        List<McpToolEnable> tools = mcpToolEnableMapper.selectListByQuery(queryWrapper);
        return tools.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public List<McpToolVO> listServerTools(Long serverId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(McpToolEnable::getServerId).eq(serverId)
                .and(McpToolEnable::getIsDelete).eq(0);
        
        List<McpToolEnable> tools = mcpToolEnableMapper.selectListByQuery(queryWrapper);
        return tools.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public List<McpToolVO> listEnabledTools(Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(McpToolEnable::getUserId).eq(userId)
                .and(McpToolEnable::getEnabled).eq(1)
                .and(McpToolEnable::getIsDelete).eq(0);
        
        List<McpToolEnable> tools = mcpToolEnableMapper.selectListByQuery(queryWrapper);
        return tools.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Boolean enableTools(McpToolEnableRequest request) {
        if (request.getTools() == null || request.getTools().isEmpty()) {
            return true;
        }
        
        for (McpToolEnableRequest.ToolItem tool : request.getTools()) {
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .where(McpToolEnable::getUserId).eq(request.getUserId())
                    .and(McpToolEnable::getServerId).eq(tool.getServerId())
                    .and(McpToolEnable::getToolName).eq(tool.getToolName());
            
            McpToolEnable existing = mcpToolEnableMapper.selectOneByQuery(queryWrapper);
            
            if (existing != null) {
                // 更新现有记录
                existing.setEnabled(1);
                existing.setUpdateTime(LocalDateTime.now());
                mcpToolEnableMapper.update(existing);
            } else {
                // 创建新记录
                McpToolEnable mcpTool = new McpToolEnable();
                mcpTool.setUserId(request.getUserId());
                mcpTool.setServerId(tool.getServerId());
                mcpTool.setServerName(tool.getServerName());
                mcpTool.setToolName(tool.getToolName());
                mcpTool.setToolDescription(tool.getToolDescription());
                mcpTool.setInputSchemaJson(tool.getInputSchemaJson());
                mcpTool.setEnabled(1);
                mcpTool.setIsDelete(0);
                LocalDateTime now = LocalDateTime.now();
                mcpTool.setCreateTime(now);
                mcpTool.setUpdateTime(now);
                mcpToolEnableMapper.insert(mcpTool);
            }
        }
        
        log.info("Enabled {} tools for user {}", request.getTools().size(), request.getUserId());
        return true;
    }

    @Override
    @Transactional
    public Boolean disableTools(McpToolEnableRequest request) {
        if (request.getTools() == null || request.getTools().isEmpty()) {
            return true;
        }
        
        for (McpToolEnableRequest.ToolItem tool : request.getTools()) {
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .where(McpToolEnable::getUserId).eq(request.getUserId())
                    .and(McpToolEnable::getServerId).eq(tool.getServerId())
                    .and(McpToolEnable::getToolName).eq(tool.getToolName());
            
            McpToolEnable existing = mcpToolEnableMapper.selectOneByQuery(queryWrapper);
            
            if (existing != null) {
                existing.setEnabled(0);
                existing.setUpdateTime(LocalDateTime.now());
                mcpToolEnableMapper.update(existing);
            }
        }
        
        log.info("Disabled {} tools for user {}", request.getTools().size(), request.getUserId());
        return true;
    }

    @Override
    public Integer discoverTools(Long serverId) {
        // TODO: 实现工具发现逻辑，需要与 MCP Client 通信
        log.info("Discovering tools for server {}", serverId);
        return 0;
    }

    private McpToolVO convertToVO(McpToolEnable tool) {
        McpToolVO vo = new McpToolVO();
        vo.setId(tool.getId());
        vo.setServerId(tool.getServerId());
        vo.setServerName(tool.getServerName());
        vo.setToolName(tool.getToolName());
        vo.setToolDescription(tool.getToolDescription());
        vo.setInputSchemaJson(tool.getInputSchemaJson());
        vo.setEnabled(tool.getEnabled() == 1);
        vo.setCreateTime(tool.getCreateTime());
        vo.setUpdateTime(tool.getUpdateTime());
        return vo;
    }
}
