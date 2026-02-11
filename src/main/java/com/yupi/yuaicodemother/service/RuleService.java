package com.yupi.yuaicodemother.service;

import com.yupi.yuaicodemother.model.dto.rule.RuleSelectRequest;
import com.yupi.yuaicodemother.model.entity.UserRuleEnable;
import com.yupi.yuaicodemother.model.vo.RuleVO;

import java.util.List;

/**
 * Rule 服务接口
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
public interface RuleService {

    /**
     * 获取所有 Rule 列表（包含系统预设和自定义）
     * @param userId 用户ID，用于标记已选择的 Rule
     * @param keyword 搜索关键词（可选）
     * @param tags 标签筛选（可选，逗号分隔）
     * @return Rule 列表
     */
    List<RuleVO> listRules(Long userId, String keyword, String tags);

    /**
     * 获取用户已选择的 Rule 列表
     * @param userId 用户ID
     * @return 用户已选择的 Rule 列表
     */
    List<RuleVO> listSelectedRules(Long userId);

    /**
     * 选择 Rule
     * @param request 选择请求
     * @param userId 用户ID
     * @return 是否成功
     */
    Boolean selectRule(RuleSelectRequest request, Long userId);

    /**
     * 取消选择 Rule
     * @param ruleName Rule 名称
     * @param userId 用户ID
     * @return 是否成功
     */
    Boolean unselectRule(String ruleName, Long userId);

    /**
     * 获取 Rule 详情
     * @param ruleName Rule 名称
     * @param userId 用户ID（可选，用于标记已选择状态）
     * @return Rule 详情
     */
    RuleVO getRuleDetail(String ruleName, Long userId);

    /**
     * 获取用户已启用的 Rule 实体列表（用于 AI 工作流注入）
     * @param userId 用户ID
     * @return 用户已启用的 Rule 实体列表
     */
    List<UserRuleEnable> getEnabledRulesByUserId(Long userId);
}
