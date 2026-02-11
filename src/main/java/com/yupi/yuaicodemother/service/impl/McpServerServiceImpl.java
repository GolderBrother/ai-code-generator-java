package com.yupi.yuaicodemother.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.yupi.yuaicodemother.mapper.McpServerConfigMapper;
import com.yupi.yuaicodemother.mapper.McpToolEnableMapper;
import com.yupi.yuaicodemother.model.dto.mcp.McpServerAddRequest;
import com.yupi.yuaicodemother.model.dto.mcp.McpServerUpdateRequest;
import com.yupi.yuaicodemother.model.entity.McpServerConfig;
import com.yupi.yuaicodemother.model.entity.McpToolEnable;
import com.yupi.yuaicodemother.model.vo.McpServerVO;
import com.yupi.yuaicodemother.model.vo.McpTemplateVO;
import com.yupi.yuaicodemother.service.McpServerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * MCP Server 服务实现
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Slf4j
@Service
public class McpServerServiceImpl implements McpServerService {

    @Autowired
    private McpServerConfigMapper mcpServerConfigMapper;

    @Autowired
    private McpToolEnableMapper mcpToolEnableMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public List<McpServerVO> listServers(Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(McpServerConfig::getUserId).eq(userId)
                .and(McpServerConfig::getIsDelete).eq(0)
                .orderBy(McpServerConfig::getCreateTime).desc();
        
        List<McpServerConfig> configs = mcpServerConfigMapper.selectListByQuery(queryWrapper);
        return configs.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public McpServerVO getServerDetail(Long id) {
        McpServerConfig config = mcpServerConfigMapper.selectOneById(id);
        if (config == null || config.getIsDelete() == 1) {
            return null;
        }
        return convertToVO(config);
    }

    @Override
    @Transactional
    public Long addServer(McpServerAddRequest request, Long userId) {
        // 检查同名服务器是否已存在
        McpServerConfig existing = mcpServerConfigMapper.selectOneByQuery(QueryWrapper.create()
                .eq("user_id", userId)
                .eq("name", request.getName())
                .eq("is_delete", 0));
        if (existing != null) {
            throw new IllegalArgumentException("MCP Server '" + request.getName() + "' already exists");
        }

        McpServerConfig config = new McpServerConfig();
        config.setUserId(userId);
        config.setName(request.getName());
        config.setDescription(request.getDescription());
        config.setEnabled(1);
        config.setTransportType(request.getTransportType());
        config.setTemplateKey(request.getTemplateKey());
        config.setConnectionTimeout(request.getConnectionTimeout() != null ? request.getConnectionTimeout() : 30000);
        config.setRequestTimeout(request.getRequestTimeout() != null ? request.getRequestTimeout() : 60000);
        config.setIsTemplate(0);
        config.setIsDelete(0);
        LocalDateTime now = LocalDateTime.now();
        config.setCreateTime(now);
        config.setUpdateTime(now);
        
        try {
            // 构建配置 JSON，根据传输类型选择对应配置
            Map<String, Object> configMap = new HashMap<>();
            if ("STDIO".equals(request.getTransportType()) && request.getStdio() != null) {
                configMap.put("stdio", request.getStdio());
            } else if (("HTTP".equals(request.getTransportType()) || "SSE".equals(request.getTransportType())) && request.getHttp() != null) {
                configMap.put("http", request.getHttp());
            }
            config.setConfigJson(objectMapper.writeValueAsString(configMap));
        } catch (Exception e) {
            log.error("Failed to serialize config", e);
            config.setConfigJson("{}");
        }
        
        mcpServerConfigMapper.insert(config);
        log.info("Added MCP Server: {} for user: {}", config.getId(), userId);
        return config.getId();
    }

    @Override
    @Transactional
    public Boolean updateServer(Long id, McpServerUpdateRequest request) {
        McpServerConfig config = mcpServerConfigMapper.selectOneById(id);
        if (config == null || config.getIsDelete() == 1) {
            return false;
        }
        
        if (StrUtil.isNotBlank(request.getName())) {
            config.setName(request.getName());
        }
        if (StrUtil.isNotBlank(request.getDescription())) {
            config.setDescription(request.getDescription());
        }
        if (request.getEnabled() != null) {
            config.setEnabled(request.getEnabled() ? 1 : 0);
        }
        if (request.getConnectionTimeout() != null) {
            config.setConnectionTimeout(request.getConnectionTimeout());
        }
        if (request.getRequestTimeout() != null) {
            config.setRequestTimeout(request.getRequestTimeout());
        }
        
        config.setUpdateTime(LocalDateTime.now());
        mcpServerConfigMapper.update(config);
        log.info("Updated MCP Server: {}", id);
        return true;
    }

    @Override
    @Transactional
    public Boolean deleteServer(Long id) {
        McpServerConfig config = mcpServerConfigMapper.selectOneById(id);
        if (config == null || config.getIsDelete() == 1) {
            return false;
        }
        
        // 软删除：只更新需要的字段，忽略 null 值避免覆盖其他字段
        try {
            // 创建一个新的实体，只设置 is_delete 和 update_time
            McpServerConfig updateConfig = new McpServerConfig();
            updateConfig.setIsDelete(1);
            updateConfig.setUpdateTime(LocalDateTime.now());
            
            // 构建查询条件，只更新这条记录
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .where(McpServerConfig::getId).eq(id);
            
            // updateByQuery(entity, ignoreNulls, queryWrapper) - 仅更新非 null 值
            mcpServerConfigMapper.updateByQuery(updateConfig, true, queryWrapper);
            
            // 删除相关的工具启用记录
            QueryWrapper toolQueryWrapper = QueryWrapper.create()
                    .where(McpToolEnable::getServerId).eq(id);
            mcpToolEnableMapper.deleteByQuery(toolQueryWrapper);
            
            log.info("Deleted MCP Server: {}", id);
            return true;
        } catch (Exception e) {
            log.error("Failed to delete MCP Server: {}", id, e);
            throw new RuntimeException("删除 MCP Server 失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Boolean connectServer(Long id) {
        McpServerConfig config = mcpServerConfigMapper.selectOneById(id);
        if (config == null || config.getIsDelete() == 1) {
            return false;
        }
        
        // TODO: 实现 MCP 连接逻辑
        log.info("Connecting to MCP Server: {}", id);
        return true;
    }

    @Override
    public Boolean disconnectServer(Long id) {
        McpServerConfig config = mcpServerConfigMapper.selectOneById(id);
        if (config == null || config.getIsDelete() == 1) {
            return false;
        }
        
        // TODO: 实现 MCP 断开连接逻辑
        log.info("Disconnecting from MCP Server: {}", id);
        return true;
    }

    @Override
    public Boolean testServerConnection(Long id) {
        McpServerConfig config = mcpServerConfigMapper.selectOneById(id);
        if (config == null || config.getIsDelete() == 1) {
            return false;
        }
        
        // TODO: 实现连接测试逻辑
        log.info("Testing connection to MCP Server: {}", id);
        return true;
    }

    @Override
    public Map<Long, String> getAllServerStatus(Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(McpServerConfig::getUserId).eq(userId)
                .and(McpServerConfig::getIsDelete).eq(0);
        
        List<McpServerConfig> configs = mcpServerConfigMapper.selectListByQuery(queryWrapper);
        Map<Long, String> statusMap = new HashMap<>();
        
        for (McpServerConfig config : configs) {
            // TODO: 实现从实际 MCP 连接状态获取
            statusMap.put(config.getId(), "DISCONNECTED");
        }
        
        return statusMap;
    }

    @Override
    public List<McpTemplateVO> listTemplates() {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(McpServerConfig::getIsTemplate).eq(1)
                .and(McpServerConfig::getIsDelete).eq(0);
        
        List<McpServerConfig> templates = mcpServerConfigMapper.selectListByQuery(queryWrapper);
        
        // 如果数据库有模板数据，使用数据库数据
        if (templates != null && !templates.isEmpty()) {
            return templates.stream().map(this::convertToTemplateVO).collect(Collectors.toList());
        }
        
        // 数据库无模板数据时，返回内置默认模板
        return getBuiltInTemplates();
    }
    
    /**
     * 获取内置默认模板列表
     */
    private List<McpTemplateVO> getBuiltInTemplates() {
        List<McpTemplateVO> templates = new ArrayList<>();
        
        // 1. GitHub MCP Server
        McpTemplateVO github = new McpTemplateVO();
        github.setId(1L);
        github.setTemplateKey("github");
        github.setName("GitHub");
        github.setDescription("Access GitHub repositories, issues, pull requests, and perform various GitHub operations");
        github.setTransportType("STDIO");
        github.setIcon("github");
        github.setCategory("Version Control");
        github.setDocumentationUrl("https://modelcontextprotocol.io/docs/servers/github");
        
        McpTemplateVO.StdioTemplateConfig githubStdio = new McpTemplateVO.StdioTemplateConfig();
        githubStdio.setCommand("npx");
        githubStdio.setArgs(Arrays.asList("-y", "@modelcontextprotocol/server-github"));
        githubStdio.setEnv(Map.of("GITHUB_PERSONAL_ACCESS_TOKEN", ""));
        github.setStdio(githubStdio);
        
        List<McpTemplateVO.ConfigParam> githubParams = new ArrayList<>();
        McpTemplateVO.ConfigParam githubToken = new McpTemplateVO.ConfigParam();
        githubToken.setName("GitHub Token");
        githubToken.setPath("env.GITHUB_PERSONAL_ACCESS_TOKEN");
        githubToken.setDescription("Your GitHub personal access token");
        githubToken.setRequired(true);
        githubToken.setType("token");
        githubToken.setPlaceholder("ghp_xxxxxxxxxxxx");
        githubParams.add(githubToken);
        github.setConfigParams(githubParams);
        
        templates.add(github);
        
        // 2. Filesystem MCP Server
        McpTemplateVO filesystem = new McpTemplateVO();
        filesystem.setId(2L);
        filesystem.setTemplateKey("filesystem");
        filesystem.setName("Filesystem");
        filesystem.setDescription("Secure file operations with configurable access controls");
        filesystem.setTransportType("STDIO");
        filesystem.setIcon("folder");
        filesystem.setCategory("File System");
        filesystem.setDocumentationUrl("https://modelcontextprotocol.io/docs/servers/filesystem");
        
        McpTemplateVO.StdioTemplateConfig filesystemStdio = new McpTemplateVO.StdioTemplateConfig();
        filesystemStdio.setCommand("npx");
        filesystemStdio.setArgs(Arrays.asList("-y", "@modelcontextprotocol/server-filesystem", "/path/to/allowed/directory"));
        filesystem.setStdio(filesystemStdio);
        
        List<McpTemplateVO.ConfigParam> filesystemParams = new ArrayList<>();
        McpTemplateVO.ConfigParam pathParam = new McpTemplateVO.ConfigParam();
        pathParam.setName("Allowed Directory");
        pathParam.setPath("args[2]");
        pathParam.setDescription("Path to the directory for file operations");
        pathParam.setRequired(true);
        pathParam.setType("path");
        pathParam.setPlaceholder("/path/to/directory");
        filesystemParams.add(pathParam);
        filesystem.setConfigParams(filesystemParams);
        
        templates.add(filesystem);
        
        // 3. Fetch MCP Server
        McpTemplateVO fetch = new McpTemplateVO();
        fetch.setId(3L);
        fetch.setTemplateKey("fetch");
        fetch.setName("Fetch");
        fetch.setDescription("Web content fetching and conversion for efficient LLM usage");
        fetch.setTransportType("STDIO");
        fetch.setIcon("globe");
        fetch.setCategory("Web");
        fetch.setDocumentationUrl("https://modelcontextprotocol.io/docs/servers/fetch");
        
        McpTemplateVO.StdioTemplateConfig fetchStdio = new McpTemplateVO.StdioTemplateConfig();
        fetchStdio.setCommand("uvx");
        fetchStdio.setArgs(Arrays.asList("mcp-server-fetch"));
        fetch.setStdio(fetchStdio);
        fetch.setConfigParams(new ArrayList<>());
        
        templates.add(fetch);
        
        // 4. PostgreSQL MCP Server
        McpTemplateVO postgres = new McpTemplateVO();
        postgres.setId(4L);
        postgres.setTemplateKey("postgres");
        postgres.setName("PostgreSQL");
        postgres.setDescription("Read-only database access with schema inspection capabilities");
        postgres.setTransportType("STDIO");
        postgres.setIcon("database");
        postgres.setCategory("Database");
        postgres.setDocumentationUrl("https://modelcontextprotocol.io/docs/servers/postgres");
        
        McpTemplateVO.StdioTemplateConfig postgresStdio = new McpTemplateVO.StdioTemplateConfig();
        postgresStdio.setCommand("npx");
        postgresStdio.setArgs(Arrays.asList("-y", "@modelcontextprotocol/server-postgres"));
        postgresStdio.setEnv(Map.of("POSTGRES_CONNECTION_STRING", "postgresql://user:password@localhost:5432/database"));
        postgres.setStdio(postgresStdio);
        
        List<McpTemplateVO.ConfigParam> postgresParams = new ArrayList<>();
        McpTemplateVO.ConfigParam connString = new McpTemplateVO.ConfigParam();
        connString.setName("Connection String");
        connString.setPath("env.POSTGRES_CONNECTION_STRING");
        connString.setDescription("PostgreSQL connection string");
        connString.setRequired(true);
        connString.setType("string");
        connString.setPlaceholder("postgresql://user:password@localhost:5432/database");
        postgresParams.add(connString);
        postgres.setConfigParams(postgresParams);
        
        templates.add(postgres);
        
        // 5. Memory MCP Server
        McpTemplateVO memory = new McpTemplateVO();
        memory.setId(5L);
        memory.setTemplateKey("memory");
        memory.setName("Memory");
        memory.setDescription("Knowledge graph-based persistent memory system");
        memory.setTransportType("STDIO");
        memory.setIcon("brain");
        memory.setCategory("AI Tools");
        memory.setDocumentationUrl("https://modelcontextprotocol.io/docs/servers/memory");
        
        McpTemplateVO.StdioTemplateConfig memoryStdio = new McpTemplateVO.StdioTemplateConfig();
        memoryStdio.setCommand("npx");
        memoryStdio.setArgs(Arrays.asList("-y", "@modelcontextprotocol/server-memory"));
        memory.setStdio(memoryStdio);
        memory.setConfigParams(new ArrayList<>());
        
        templates.add(memory);
        
        // 6. Puppeteer MCP Server
        McpTemplateVO puppeteer = new McpTemplateVO();
        puppeteer.setId(6L);
        puppeteer.setTemplateKey("puppeteer");
        puppeteer.setName("Puppeteer");
        puppeteer.setDescription("Browser automation and web scraping capabilities");
        puppeteer.setTransportType("STDIO");
        puppeteer.setIcon("chrome");
        puppeteer.setCategory("Automation");
        puppeteer.setDocumentationUrl("https://modelcontextprotocol.io/docs/servers/puppeteer");
        
        McpTemplateVO.StdioTemplateConfig puppeteerStdio = new McpTemplateVO.StdioTemplateConfig();
        puppeteerStdio.setCommand("npx");
        puppeteerStdio.setArgs(Arrays.asList("-y", "@modelcontextprotocol/server-puppeteer"));
        puppeteer.setStdio(puppeteerStdio);
        puppeteer.setConfigParams(new ArrayList<>());
        
        templates.add(puppeteer);
        
        // 7. Slack MCP Server
        McpTemplateVO slack = new McpTemplateVO();
        slack.setId(7L);
        slack.setTemplateKey("slack");
        slack.setName("Slack");
        slack.setDescription("Slack workspace integration for messaging and channel management");
        slack.setTransportType("STDIO");
        slack.setIcon("slack");
        slack.setCategory("Communication");
        slack.setDocumentationUrl("https://modelcontextprotocol.io/docs/servers/slack");
        
        McpTemplateVO.StdioTemplateConfig slackStdio = new McpTemplateVO.StdioTemplateConfig();
        slackStdio.setCommand("npx");
        slackStdio.setArgs(Arrays.asList("-y", "@modelcontextprotocol/server-slack"));
        slackStdio.setEnv(Map.of("SLACK_BOT_TOKEN", "", "SLACK_TEAM_ID", ""));
        slack.setStdio(slackStdio);
        
        List<McpTemplateVO.ConfigParam> slackParams = new ArrayList<>();
        McpTemplateVO.ConfigParam slackToken = new McpTemplateVO.ConfigParam();
        slackToken.setName("Slack Bot Token");
        slackToken.setPath("env.SLACK_BOT_TOKEN");
        slackToken.setDescription("Your Slack bot token (xoxb-...)");
        slackToken.setRequired(true);
        slackToken.setType("token");
        slackToken.setPlaceholder("xoxb-xxxxxxxxxxxx");
        slackParams.add(slackToken);
        
        McpTemplateVO.ConfigParam slackTeam = new McpTemplateVO.ConfigParam();
        slackTeam.setName("Slack Team ID");
        slackTeam.setPath("env.SLACK_TEAM_ID");
        slackTeam.setDescription("Your Slack workspace team ID");
        slackTeam.setRequired(true);
        slackTeam.setType("string");
        slackTeam.setPlaceholder("T0XXXXXXX");
        slackParams.add(slackTeam);
        slack.setConfigParams(slackParams);
        
        templates.add(slack);
        
        // 8. Brave Search MCP Server
        McpTemplateVO brave = new McpTemplateVO();
        brave.setId(8L);
        brave.setTemplateKey("brave-search");
        brave.setName("Brave Search");
        brave.setDescription("Web and local search using Brave's Search API");
        brave.setTransportType("STDIO");
        brave.setIcon("search");
        brave.setCategory("Search");
        brave.setDocumentationUrl("https://modelcontextprotocol.io/docs/servers/brave-search");
        
        McpTemplateVO.StdioTemplateConfig braveStdio = new McpTemplateVO.StdioTemplateConfig();
        braveStdio.setCommand("npx");
        braveStdio.setArgs(Arrays.asList("-y", "@modelcontextprotocol/server-brave-search"));
        braveStdio.setEnv(Map.of("BRAVE_API_KEY", ""));
        brave.setStdio(braveStdio);
        
        List<McpTemplateVO.ConfigParam> braveParams = new ArrayList<>();
        McpTemplateVO.ConfigParam braveKey = new McpTemplateVO.ConfigParam();
        braveKey.setName("Brave API Key");
        braveKey.setPath("env.BRAVE_API_KEY");
        braveKey.setDescription("Your Brave Search API key");
        braveKey.setRequired(true);
        braveKey.setType("token");
        braveKey.setPlaceholder("BSA-xxxxxxxxxxxx");
        braveParams.add(braveKey);
        brave.setConfigParams(braveParams);
        
        templates.add(brave);
        
        return templates;
    }

    @Override
    @Transactional
    public Long createFromTemplate(String templateKey, McpServerAddRequest request, Long userId) {
        // 从模板创建服务器
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(McpServerConfig::getTemplateKey).eq(templateKey)
                .and(McpServerConfig::getIsTemplate).eq(1);
        
        McpServerConfig template = mcpServerConfigMapper.selectOneByQuery(queryWrapper);
        if (template == null) {
            log.warn("Template not found: {}", templateKey);
            return null;
        }
        
        McpServerConfig config = new McpServerConfig();
        config.setUserId(userId);
        config.setName(request.getName() != null ? request.getName() : template.getName());
        config.setDescription(request.getDescription() != null ? request.getDescription() : template.getDescription());
        config.setEnabled(1);
        config.setTransportType(template.getTransportType());
        config.setConfigJson(template.getConfigJson());
        config.setConnectionTimeout(template.getConnectionTimeout());
        config.setRequestTimeout(template.getRequestTimeout());
        config.setIsTemplate(0);
        config.setIsDelete(0);
        LocalDateTime now = LocalDateTime.now();
        config.setCreateTime(now);
        config.setUpdateTime(now);
        
        mcpServerConfigMapper.insert(config);
        log.info("Created MCP Server from template: {} for user: {}", templateKey, userId);
        return config.getId();
    }

    @Override
    public Integer discoverTools(Long serverId) {
        McpServerConfig config = mcpServerConfigMapper.selectOneById(serverId);
        if (config == null || config.getIsDelete() == 1) {
            return 0;
        }
        
        // TODO: 实现工具发现逻辑，调用 MCP 服务器发现可用工具
        log.info("Discovering tools for MCP Server: {}", serverId);
        return 0;
    }

    // ==================== 私有方法 ====================

    private McpServerVO convertToVO(McpServerConfig config) {
        McpServerVO vo = new McpServerVO();
        vo.setId(config.getId());
        vo.setUserId(config.getUserId());
        vo.setName(config.getName());
        vo.setDescription(config.getDescription());
        vo.setEnabled(config.getEnabled() == 1);
        vo.setTransportType(config.getTransportType());
        vo.setConnectionTimeout(config.getConnectionTimeout());
        vo.setRequestTimeout(config.getRequestTimeout());
        vo.setIsTemplate(config.getIsTemplate() == 1);
        vo.setTemplateKey(config.getTemplateKey());
        vo.setCreateTime(config.getCreateTime());
        vo.setUpdateTime(config.getUpdateTime());
        
        // 解析配置 JSON
        try {
            if (StrUtil.isNotBlank(config.getConfigJson())) {
                JsonNode jsonNode = objectMapper.readTree(config.getConfigJson());
                
                if ("STDIO".equals(config.getTransportType()) && jsonNode.has("stdio")) {
                    JsonNode stdioNode = jsonNode.get("stdio");
                    McpServerVO.StdioConfigVO stdioVO = new McpServerVO.StdioConfigVO();
                    stdioVO.setCommand(stdioNode.get("command").asText());
                    stdioVO.setArgs(objectMapper.convertValue(stdioNode.get("args"), List.class));
                    stdioVO.setEnv(objectMapper.convertValue(stdioNode.get("env"), Map.class));
                    stdioVO.setWorkingDirectory(stdioNode.get("workingDirectory").asText());
                    vo.setStdio(stdioVO);
                } else if (("HTTP".equals(config.getTransportType()) || "SSE".equals(config.getTransportType())) && jsonNode.has("http")) {
                    JsonNode httpNode = jsonNode.get("http");
                    McpServerVO.HttpConfigVO httpVO = new McpServerVO.HttpConfigVO();
                    httpVO.setUrl(httpNode.get("url").asText());
                    httpVO.setHeaders(objectMapper.convertValue(httpNode.get("headers"), Map.class));
                    httpVO.setHasApiKey(httpNode.has("apiKey"));
                    vo.setHttp(httpVO);
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse config JSON for server: {}", config.getId(), e);
        }
        
        // 统计工具数量
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(McpToolEnable::getServerId).eq(config.getId());
        long toolCount = mcpToolEnableMapper.selectCountByQuery(queryWrapper);
        vo.setToolCount((int) toolCount);
        
        // 统计启用的工具数量
        QueryWrapper enabledWrapper = QueryWrapper.create()
                .where(McpToolEnable::getServerId).eq(config.getId())
                .and(McpToolEnable::getEnabled).eq(1);
        long enabledCount = mcpToolEnableMapper.selectCountByQuery(enabledWrapper);
        vo.setEnabledToolCount((int) enabledCount);
        
        return vo;
    }

    private McpTemplateVO convertToTemplateVO(McpServerConfig config) {
        McpTemplateVO vo = new McpTemplateVO();
        vo.setId(config.getId());
        vo.setName(config.getName());
        vo.setDescription(config.getDescription());
        vo.setTransportType(config.getTransportType());
        vo.setTemplateKey(config.getTemplateKey());
        return vo;
    }
}
