package com.yupi.yuaicodemother.controller;

import com.yupi.yuaicodemother.common.BaseResponse;
import com.yupi.yuaicodemother.common.ResultUtils;
import com.yupi.yuaicodemother.constant.UserConstant;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.model.dto.skill.SkillImportRequest;
import com.yupi.yuaicodemother.model.dto.skill.SkillSelectRequest;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.model.vo.SkillVO;
import com.yupi.yuaicodemother.service.SkillService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Skill 管理控制器
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Slf4j
@RestController
@RequestMapping("/skill")
@SuppressWarnings("unchecked")
public class SkillController {

    @Autowired
    private SkillService skillService;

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

    // ========== Skill 列表接口 ==========

    /**
     * 获取所有 Skill 列表
     * @param keyword 搜索关键词（可选）
     */
    @GetMapping("/list")
    public BaseResponse<List<SkillVO>> listSkills(
            @RequestParam(required = false) String keyword,
            HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            List<SkillVO> skills = skillService.listSkills(userId, keyword);
            return ResultUtils.success(skills);
        } catch (Exception e) {
            log.error("获取 Skill 列表失败", e);
            return (BaseResponse<List<SkillVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取 Skill 列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户已选择的 Skill 列表
     */
    @GetMapping("/selected")
    public BaseResponse<List<SkillVO>> listSelectedSkills(HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            if (userId == null) {
                return (BaseResponse<List<SkillVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            List<SkillVO> skills = skillService.listSelectedSkills(userId);
            return ResultUtils.success(skills);
        } catch (Exception e) {
            log.error("获取已选择 Skill 列表失败", e);
            return (BaseResponse<List<SkillVO>>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取已选择 Skill 列表失败: " + e.getMessage());
        }
    }

    // ========== Skill 选择接口 ==========

    /**
     * 选择 Skill
     */
    @PostMapping("/select")
    public BaseResponse<Boolean> selectSkill(@RequestBody SkillSelectRequest selectRequest,
                                             HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            if (userId == null) {
                return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            Boolean result = skillService.selectSkill(selectRequest, userId);
            return ResultUtils.success(result);
        } catch (IllegalArgumentException e) {
            log.warn("选择 Skill 参数校验失败: {}", e.getMessage());
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.PARAMS_ERROR, e.getMessage());
        } catch (Exception e) {
            log.error("选择 Skill 失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "选择 Skill 失败: " + e.getMessage());
        }
    }

    /**
     * 取消选择 Skill
     */
    @PostMapping("/unselect")
    public BaseResponse<Boolean> unselectSkill(@RequestParam String skillName,
                                               HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            if (userId == null) {
                return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            Boolean result = skillService.unselectSkill(skillName, userId);
            if (result) {
                return ResultUtils.success(true);
            } else {
                return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, "Skill 未找到或未选择");
            }
        } catch (Exception e) {
            log.error("取消选择 Skill 失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "取消选择 Skill 失败: " + e.getMessage());
        }
    }

    // ========== Skill 导入接口 ==========

    /**
     * 导入 Skill（通过 URL 或内容）
     */
    @PostMapping("/import")
    public BaseResponse<String> importSkill(@RequestBody SkillImportRequest importRequest,
                                            HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            if (userId == null) {
                return (BaseResponse<String>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            String skillName = skillService.importSkill(importRequest, userId);
            return ResultUtils.success(skillName);
        } catch (IllegalArgumentException e) {
            log.warn("导入 Skill 参数校验失败: {}", e.getMessage());
            return (BaseResponse<String>) (BaseResponse<?>) ResultUtils.error(ErrorCode.PARAMS_ERROR, e.getMessage());
        } catch (Exception e) {
            log.error("导入 Skill 失败", e);
            return (BaseResponse<String>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "导入 Skill 失败: " + e.getMessage());
        }
    }

    // ========== Skill 详情接口 ==========

    /**
     * 获取 Skill 详情
     */
    @GetMapping("/detail")
    public BaseResponse<SkillVO> getSkillDetail(@RequestParam String skillName,
                                                HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            SkillVO skill = skillService.getSkillDetail(skillName, userId);
            if (skill != null) {
                return ResultUtils.success(skill);
            } else {
                return (BaseResponse<SkillVO>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, "Skill 未找到");
            }
        } catch (Exception e) {
            log.error("获取 Skill 详情失败", e);
            return (BaseResponse<SkillVO>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取 Skill 详情失败: " + e.getMessage());
        }
    }

    /**
     * 获取 Skill 完整内容
     */
    @GetMapping("/content")
    public BaseResponse<String> getSkillContent(@RequestParam String skillName) {
        try {
            String content = skillService.getSkillContent(skillName);
            if (content != null) {
                return ResultUtils.success(content);
            } else {
                return (BaseResponse<String>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_FOUND_ERROR, "Skill 内容未找到");
            }
        } catch (Exception e) {
            log.error("获取 Skill 内容失败", e);
            return (BaseResponse<String>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "获取 Skill 内容失败: " + e.getMessage());
        }
    }

    // ========== 缓存管理接口 ==========

    /**
     * 刷新 GitHub Skill 缓存
     */
    @PostMapping("/refresh-cache")
    public BaseResponse<Boolean> refreshCache(HttpServletRequest request) {
        try {
            Long userId = getCurrentUserId(request);
            if (userId == null) {
                return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR);
            }
            skillService.refreshGitHubCache();
            return ResultUtils.success(true);
        } catch (Exception e) {
            log.error("刷新 Skill 缓存失败", e);
            return (BaseResponse<Boolean>) (BaseResponse<?>) ResultUtils.error(ErrorCode.OPERATION_ERROR, "刷新缓存失败: " + e.getMessage());
        }
    }
}
