package com.yupi.yuaicodemother.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.yupi.yuaicodemother.mapper.McpToolEnableMapper;
import com.yupi.yuaicodemother.model.entity.McpToolEnable;
import com.yupi.yuaicodemother.service.McpToolService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * MCP 工具服务实现
 * 从数据库获取已启用的 MCP 工具
 */
@Slf4j
@Service
public class McpToolServiceImpl implements McpToolService {

    @Autowired
    private McpToolEnableMapper mcpToolEnableMapper;

    @Override
    public List<Map<String, Object>> getEnabledToolsByUserId(Long userId) {
        try {
            log.info("获取用户 {} 的已启用工具", userId);

            QueryWrapper queryWrapper = QueryWrapper.create()
                    .eq(McpToolEnable::getUserId, userId)
                    .eq(McpToolEnable::getEnabled, 1)
                    .eq(McpToolEnable::getIsDelete, 0);
            
            List<McpToolEnable> tools = mcpToolEnableMapper.selectListByQuery(queryWrapper);
            List<Map<String, Object>> result = tools.stream()
                    .map(this::convertToMap)
                    .collect(Collectors.toList());
            
            log.info("成功获取用户 {} 的 {} 个已启用工具", userId, result.size());
            return result;
        } catch (Exception e) {
            log.warn("获取用户 {} 的已启用工具异常", userId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<Map<String, Object>> getAllEnabledTools() {
        try {
            log.info("获取所有已启用工具");

            QueryWrapper queryWrapper = QueryWrapper.create()
                    .eq(McpToolEnable::getEnabled, 1)
                    .eq(McpToolEnable::getIsDelete, 0);
            
            List<McpToolEnable> tools = mcpToolEnableMapper.selectListByQuery(queryWrapper);
            List<Map<String, Object>> result = tools.stream()
                    .map(this::convertToMap)
                    .collect(Collectors.toList());
            
            log.info("成功获取 {} 个已启用工具", result.size());
            return result;
        } catch (Exception e) {
            log.warn("获取已启用工具异常", e);
            return new ArrayList<>();
        }
    }

    private Map<String, Object> convertToMap(McpToolEnable tool) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", tool.getId());
        map.put("userId", tool.getUserId());
        map.put("serverId", tool.getServerId());
        map.put("serverName", tool.getServerName());
        map.put("toolName", tool.getToolName());
        map.put("toolDescription", tool.getToolDescription());
        map.put("inputSchemaJson", tool.getInputSchemaJson());
        map.put("enabled", tool.getEnabled());
        map.put("createTime", tool.getCreateTime());
        map.put("updateTime", tool.getUpdateTime());
        return map;
    }
}
