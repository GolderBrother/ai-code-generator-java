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
import com.yupi.yuaicodemother.service.McpServerService;
import com.yupi.yuaicodemother.service.McpToolManagementService;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.constant.UserConstant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * MCP 管理控制器
 * 实现本地 MCP 业务逻辑
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Slf4j
@RestController
@RequestMapping("/mcp")
@SuppressWarnings("unchecked")
public class McpController {

    @Autowired
    private McpServerService mcpServerService;

    @Autowired
    private McpToolManagementService mcpToolManagementService;

    private Long getCurrentUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            // 使用系统统一的 session key 常量
            User user = (User) session.getAttribute(UserConstant.USER_LOGIN_STATE);
            if (user != null) {
                return user.getId();
            }
        }
        return null;
    }

    // ========== MCP Server 管理接口 ==========

    /**
     * 获取当前用户的 MCP Server 列表
     */
    @GetMapping("/servers")
    public BaseResponse<List<McpServerVO>> listServers(HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            if (userId == null) {
                return (BaseResponse<List<McpServerVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            List<McpServerVO> servers = mcpServerService.listServers(userId);
            return ResultUtils.success(servers);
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
            Long userId = getCurrentUserId(request);
            if (userId == null) {
                return (BaseResponse<Long>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            Long serverId = mcpServerService.addServer(addRequest, userId);
            return ResultUtils.success(serverId);
        } catch (IllegalArgumentException e) {
            log.warn("添加 MCP Server 参数校验失败: {}", e.getMessage());
            return (BaseResponse<Long>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, e.getMessage());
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
            Boolean result = mcpServerService.updateServer(id, updateRequest);
            if (result) {
                return ResultUtils.success(true);
            } else {
                return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, "Server not found");
            }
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
            Boolean result = mcpServerService.deleteServer(id);
            if (result) {
                return ResultUtils.success(true);
            } else {
                return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, "Server not found");
            }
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
            McpServerVO server = mcpServerService.getServerDetail(id);
            if (server != null) {
                return ResultUtils.success(server);
            } else {
                return (BaseResponse<McpServerVO>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, "Server not found");
            }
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
            Boolean result = mcpServerService.connectServer(id);
            if (result) {
                return ResultUtils.success(true);
            } else {
                return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, "Server not found");
            }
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
            Boolean result = mcpServerService.disconnectServer(id);
            if (result) {
                return ResultUtils.success(true);
            } else {
                return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, "Server not found");
            }
        } catch (Exception e) {
            log.error("断开 MCP Server 失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "断开 MCP Server 失败");
        }
    }

    /**
     * 测试 MCP Server 连接
     */
    @PostMapping("/servers/test")
    public BaseResponse<Boolean> testServerConnection(@RequestParam Long id,
                                                      HttpServletRequest request) {
        try {
            Boolean result = mcpServerService.testServerConnection(id);
            return ResultUtils.success(result);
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
            Long userId = getCurrentUserId(request);
            if (userId == null) {
                return (BaseResponse<Map<Long, String>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            Map<Long, String> status = mcpServerService.getAllServerStatus(userId);
            return ResultUtils.success(status);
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
            List<McpToolVO> tools = mcpToolManagementService.listAllTools();
            return ResultUtils.success(tools);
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
            List<McpToolVO> tools = mcpToolManagementService.listServerTools(serverId);
            return ResultUtils.success(tools);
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
            Integer count = mcpToolManagementService.discoverTools(serverId);
            return ResultUtils.success(count);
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
            Boolean result = mcpToolManagementService.enableTools(enableRequest);
            return ResultUtils.success(result);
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
            Boolean result = mcpToolManagementService.disableTools(disableRequest);
            return ResultUtils.success(result);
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
            Long userId = getCurrentUserId(request);
            if (userId == null) {
                return (BaseResponse<List<McpToolVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            List<McpToolVO> tools = mcpToolManagementService.listEnabledTools(userId);
            return ResultUtils.success(tools);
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
            List<McpTemplateVO> templates = mcpServerService.listTemplates();
            return ResultUtils.success(templates);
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
                                                 @RequestBody(required = false) McpServerAddRequest request,
                                                 HttpServletRequest httpRequest) {
        try {
            Long userId = getCurrentUserId(httpRequest);
            if (userId == null) {
                return (BaseResponse<Long>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            if (request == null) {
                request = new McpServerAddRequest();
            }
            Long serverId = mcpServerService.createFromTemplate(templateKey, request, userId);
            if (serverId != null) {
                return ResultUtils.success(serverId);
            } else {
                return (BaseResponse<Long>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, "Template not found");
            }
        } catch (Exception e) {
            log.error("从模板创建 MCP Server 失败", e);
            return (BaseResponse<Long>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "从模板创建 MCP Server 失败");
        }
    }
}
