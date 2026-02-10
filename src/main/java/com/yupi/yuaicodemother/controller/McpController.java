package com.yupi.yuaicodemother.controller;

import com.yupi.yuaicodemother.common.BaseResponse;
import com.yupi.yuaicodemother.common.ResultUtils;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.model.dto.mcp.McpServerAddRequest;
import com.yupi.yuaicodemother.model.dto.mcp.McpServerUpdateRequest;
import com.yupi.yuaicodemother.model.dto.mcp.McpToolEnableRequest;
import com.yupi.yuaicodemother.model.vo.McpServerVO;
import com.yupi.yuaicodemother.model.vo.McpTemplateVO;
import com.yupi.yuaicodemother.model.vo.McpToolVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * MCP 管理控制器 - 前置网关
 * 将所有 MCP 请求转发给微服务 (yu-ai-code-app:8125/api/mcp)
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Slf4j
@RestController
@RequestMapping("/mcp")
@SuppressWarnings("unchecked")
public class McpController {

    private final String MCP_SERVICE_URL = "http://localhost:8125/api/mcp";
    private final RestTemplate restTemplate = new RestTemplate();

    private HttpHeaders copyHeaders(HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        String cookie = request.getHeader("Cookie");
        if (StringUtils.isNotBlank(cookie)) {
            headers.set("Cookie", cookie);
        }
        headers.set("Content-Type", "application/json");
        return headers;
    }

    // ========== MCP Server 管理接口 ==========

    /**
     * 获取当前用户的 MCP Server 列表
     */
    @GetMapping("/servers")
    public BaseResponse<List<McpServerVO>> listServers(HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<List<McpServerVO>>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/servers",
                    HttpMethod.GET,
                    new HttpEntity<>(copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<List<McpServerVO>>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("获取 MCP Server 列表失败", e);
            return (BaseResponse<List<McpServerVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取 MCP Server 列表失败");
        }
    }

    /**
     * 添加 MCP Server 配置
     */
    @PostMapping("/servers")
    public BaseResponse<Long> addServer(@RequestBody McpServerAddRequest addRequest, HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<Long>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/servers",
                    HttpMethod.POST,
                    new HttpEntity<>(addRequest, copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<Long>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("添加 MCP Server 失败", e);
            return (BaseResponse<Long>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "添加 MCP Server 失败");
        }
    }

    /**
     * 更新 MCP Server 配置
     */
    @PutMapping("/servers/{id}")
    public BaseResponse<Boolean> updateServer(@PathVariable Long id,
                                              @RequestBody McpServerUpdateRequest updateRequest,
                                              HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<Boolean>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/servers/" + id,
                    HttpMethod.PUT,
                    new HttpEntity<>(updateRequest, copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<Boolean>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("更新 MCP Server 失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "更新 MCP Server 失败");
        }
    }

    /**
     * 删除 MCP Server 配置
     */
    @DeleteMapping("/servers/{id}")
    public BaseResponse<Boolean> deleteServer(@PathVariable Long id, HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<Boolean>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/servers/" + id,
                    HttpMethod.DELETE,
                    new HttpEntity<>(copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<Boolean>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("删除 MCP Server 失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "删除 MCP Server 失败");
        }
    }

    /**
     * 获取单个 MCP Server 详情
     */
    @GetMapping("/servers/{id}")
    public BaseResponse<McpServerVO> getServerDetail(@PathVariable Long id, HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<McpServerVO>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/servers/" + id,
                    HttpMethod.GET,
                    new HttpEntity<>(copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<McpServerVO>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("获取 MCP Server 详情失败", e);
            return (BaseResponse<McpServerVO>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取 MCP Server 详情失败");
        }
    }

    // ========== MCP 连接管理接口 ==========

    /**
     * 连接指定的 MCP Server
     */
    @PostMapping("/servers/{id}/connect")
    public BaseResponse<Boolean> connectServer(@PathVariable Long id, HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<Boolean>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/servers/" + id + "/connect",
                    HttpMethod.POST,
                    new HttpEntity<>(copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<Boolean>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("连接 MCP Server 失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "连接 MCP Server 失败");
        }
    }

    /**
     * 断开指定的 MCP Server
     */
    @PostMapping("/servers/{id}/disconnect")
    public BaseResponse<Boolean> disconnectServer(@PathVariable Long id, HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<Boolean>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/servers/" + id + "/disconnect",
                    HttpMethod.POST,
                    new HttpEntity<>(copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<Boolean>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("断开 MCP Server 失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "断开 MCP Server 失败");
        }
    }

    /**
     * 测试 MCP Server 连接
     */
    @PostMapping("/servers/test")
    public BaseResponse<Boolean> testServerConnection(@RequestBody McpServerAddRequest addRequest,
                                                      HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<Boolean>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/servers/test",
                    HttpMethod.POST,
                    new HttpEntity<>(addRequest, copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<Boolean>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("测试 MCP Server 连接失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "测试 MCP Server 连接失败");
        }
    }

    /**
     * 获取所有 MCP Server 的连接状态
     */
    @GetMapping("/servers/status")
    public BaseResponse<Map<Long, String>> getAllServerStatus(HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<Map<Long, String>>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/servers/status",
                    HttpMethod.GET,
                    new HttpEntity<>(copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<Map<Long, String>>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("获取 MCP Server 状态失败", e);
            return (BaseResponse<Map<Long, String>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取 MCP Server 状态失败");
        }
    }

    // ========== MCP 工具管理接口 ==========

    /**
     * 获取所有可用的 MCP 工具
     */
    @GetMapping("/tools")
    public BaseResponse<List<McpToolVO>> listAllTools(HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<List<McpToolVO>>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/tools",
                    HttpMethod.GET,
                    new HttpEntity<>(copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<List<McpToolVO>>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("获取 MCP 工具列表失败", e);
            return (BaseResponse<List<McpToolVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取 MCP 工具列表失败");
        }
    }

    /**
     * 获取指定服务器的 MCP 工具
     */
    @GetMapping("/tools/{serverId}")
    public BaseResponse<List<McpToolVO>> listServerTools(@PathVariable Long serverId, HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<List<McpToolVO>>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/tools/" + serverId,
                    HttpMethod.GET,
                    new HttpEntity<>(copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<List<McpToolVO>>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("获取 MCP 服务器工具列表失败", e);
            return (BaseResponse<List<McpToolVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取 MCP 服务器工具列表失败");
        }
    }

    /**
     * 重新发现工具
     */
    @PostMapping("/tools/discover")
    public BaseResponse<Integer> discoverTools(@RequestParam(required = false) Long serverId,
                                               HttpServletRequest request) {
        try {
            String url = MCP_SERVICE_URL + "/tools/discover";
            if (serverId != null) {
                url += "?serverId=" + serverId;
            }
            ResponseEntity<BaseResponse<Integer>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    new HttpEntity<>(copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<Integer>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("重新发现 MCP 工具失败", e);
            return (BaseResponse<Integer>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "重新发现 MCP 工具失败");
        }
    }

    /**
     * 启用指定的工具
     */
    @PostMapping("/tools/enable")
    public BaseResponse<Boolean> enableTools(@RequestBody McpToolEnableRequest enableRequest,
                                             HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<Boolean>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/tools/enable",
                    HttpMethod.POST,
                    new HttpEntity<>(enableRequest, copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<Boolean>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("启用 MCP 工具失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "启用 MCP 工具失败");
        }
    }

    /**
     * 禁用指定的工具
     */
    @PostMapping("/tools/disable")
    public BaseResponse<Boolean> disableTools(@RequestBody McpToolEnableRequest disableRequest,
                                              HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<Boolean>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/tools/disable",
                    HttpMethod.POST,
                    new HttpEntity<>(disableRequest, copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<Boolean>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("禁用 MCP 工具失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "禁用 MCP 工具失败");
        }
    }

    /**
     * 获取用户已启用的工具列表
     */
    @GetMapping("/tools/enabled")
    public BaseResponse<List<McpToolVO>> listEnabledTools(HttpServletRequest request) {
        try {
            ResponseEntity<BaseResponse<List<McpToolVO>>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/tools/enabled",
                    HttpMethod.GET,
                    new HttpEntity<>(copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<List<McpToolVO>>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("获取已启用 MCP 工具列表失败", e);
            return (BaseResponse<List<McpToolVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取已启用 MCP 工具列表失败");
        }
    }

    // ========== MCP 模板管理接口 ==========

    /**
     * 获取预置的 MCP Server 模板列表
     */
    @GetMapping("/servers/templates")
    public BaseResponse<List<McpTemplateVO>> listTemplates() {
        try {
            ResponseEntity<BaseResponse<List<McpTemplateVO>>> response = restTemplate.exchange(
                    MCP_SERVICE_URL + "/servers/templates",
                    HttpMethod.GET,
                    new HttpEntity<>(new HttpHeaders()),
                    new ParameterizedTypeReference<BaseResponse<List<McpTemplateVO>>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("获取 MCP 模板列表失败", e);
            return (BaseResponse<List<McpTemplateVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取 MCP 模板列表失败");
        }
    }

    /**
     * 从模板创建 MCP Server
     */
    @PostMapping("/servers/from-template")
    public BaseResponse<Long> createFromTemplate(@RequestParam String templateKey,
                                                 @RequestParam(required = false) String customName,
                                                 HttpServletRequest request) {
        try {
            String url = MCP_SERVICE_URL + "/servers/from-template?templateKey=" + templateKey;
            if (StringUtils.isNotBlank(customName)) {
                url += "&customName=" + customName;
            }
            ResponseEntity<BaseResponse<Long>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    new HttpEntity<>(copyHeaders(request)),
                    new ParameterizedTypeReference<BaseResponse<Long>>() {}
            );
            return response.getBody();
        } catch (Exception e) {
            log.error("从模板创建 MCP Server 失败", e);
            return (BaseResponse<Long>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "从模板创建 MCP Server 失败");
        }
    }
}
