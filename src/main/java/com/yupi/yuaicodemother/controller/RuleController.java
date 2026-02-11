package com.yupi.yuaicodemother.controller;

import com.yupi.yuaicodemother.common.BaseResponse;
import com.yupi.yuaicodemother.common.ResultUtils;
import com.yupi.yuaicodemother.constant.UserConstant;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.model.dto.rule.RuleSelectRequest;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.model.vo.RuleVO;
import com.yupi.yuaicodemother.service.RuleService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Rule 管理控制器
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Slf4j
@RestController
@RequestMapping("/rule")
@SuppressWarnings("unchecked")
public class RuleController {

    @Autowired
    private RuleService ruleService;

    private Long getCurrentUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            User user = (User) session.getAttribute(UserConstant.USER_LOGIN_STATE);
            if (user != null) {
                return user.getId();
            }
        }
        return null;
    }

    // ========== Rule 列表接口 ==========

    /**
     * 获取所有 Rule 列表
     * @param keyword 搜索关键词（可选）
     * @param tags 标签筛选（可选，逗号分隔）
     */
    @GetMapping("/list")
    public BaseResponse<List<RuleVO>> listRules(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tags,
            HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            List<RuleVO> rules = ruleService.listRules(userId, keyword, tags);
            return ResultUtils.success(rules);
        } catch (Exception e) {
            log.error("获取 Rule 列表失败", e);
            return (BaseResponse<List<RuleVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取 Rule 列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户已选择的 Rule 列表
     */
    @GetMapping("/selected")
    public BaseResponse<List<RuleVO>> listSelectedRules(HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            if (userId == null) {
                return (BaseResponse<List<RuleVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            List<RuleVO> rules = ruleService.listSelectedRules(userId);
            return ResultUtils.success(rules);
        } catch (Exception e) {
            log.error("获取已选择 Rule 列表失败", e);
            return (BaseResponse<List<RuleVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取已选择 Rule 列表失败: " + e.getMessage());
        }
    }

    // ========== Rule 选择接口 ==========

    /**
     * 选择 Rule
     */
    @PostMapping("/select")
    public BaseResponse<Boolean> selectRule(@RequestBody RuleSelectRequest selectRequest,
                                            HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            if (userId == null) {
                return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            Boolean result = ruleService.selectRule(selectRequest, userId);
            return ResultUtils.success(result);
        } catch (IllegalArgumentException e) {
            log.warn("选择 Rule 参数校验失败: {}", e.getMessage());
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.PARAMS_ERROR, e.getMessage());
        } catch (Exception e) {
            log.error("选择 Rule 失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "选择 Rule 失败: " + e.getMessage());
        }
    }

    /**
     * 取消选择 Rule
     */
    @PostMapping("/unselect")
    public BaseResponse<Boolean> unselectRule(@RequestParam String ruleName,
                                              HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            if (userId == null) {
                return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            Boolean result = ruleService.unselectRule(ruleName, userId);
            if (result) {
                return ResultUtils.success(true);
            } else {
                return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, "Rule 未找到或未选择");
            }
        } catch (Exception e) {
            log.error("取消选择 Rule 失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "取消选择 Rule 失败: " + e.getMessage());
        }
    }

    // ========== Rule 详情接口 ==========

    /**
     * 获取 Rule 详情
     */
    @GetMapping("/detail")
    public BaseResponse<RuleVO> getRuleDetail(@RequestParam String ruleName,
                                              HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            RuleVO rule = ruleService.getRuleDetail(ruleName, userId);
            if (rule != null) {
                return ResultUtils.success(rule);
            } else {
                return (BaseResponse<RuleVO>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, "Rule 未找到");
            }
        } catch (Exception e) {
            log.error("获取 Rule 详情失败", e);
            return (BaseResponse<RuleVO>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取 Rule 详情失败: " + e.getMessage());
        }
    }
}
