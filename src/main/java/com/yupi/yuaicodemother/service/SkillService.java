package com.yupi.yuaicodemother.service;

import com.yupi.yuaicodemother.model.dto.skill.SkillImportRequest;
import com.yupi.yuaicodemother.model.dto.skill.SkillSelectRequest;
import com.yupi.yuaicodemother.model.entity.UserSkillEnable;
import com.yupi.yuaicodemother.model.vo.SkillVO;

import java.util.List;

/**
 * Skill 服务接口
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
public interface SkillService {

    /**
     * 获取所有 Skill 列表（包含 GitHub 官方和自定义）
     * @param userId 用户ID，用于标记已选择的 Skill
     * @param keyword 搜索关键词（可选）
     * @return Skill 列表
     */
    List<SkillVO> listSkills(Long userId, String keyword);

    /**
     * 获取用户已选择的 Skill 列表
     * @param userId 用户ID
     * @return 用户已选择的 Skill 列表
     */
    List<SkillVO> listSelectedSkills(Long userId);

    /**
     * 选择 Skill
     * @param request 选择请求
     * @param userId 用户ID
     * @return 是否成功
     */
    Boolean selectSkill(SkillSelectRequest request, Long userId);

    /**
     * 取消选择 Skill
     * @param skillName Skill 名称
     * @param userId 用户ID
     * @return 是否成功
     */
    Boolean unselectSkill(String skillName, Long userId);

    /**
     * 导入 Skill（通过 URL 或内容）
     * @param request 导入请求
     * @param userId 用户ID
     * @return 导入的 Skill 名称
     */
    String importSkill(SkillImportRequest request, Long userId);

    /**
     * 获取 Skill 详情
     * @param skillName Skill 名称
     * @param userId 用户ID（可选，用于标记已选择状态）
     * @return Skill 详情
     */
    SkillVO getSkillDetail(String skillName, Long userId);

    /**
     * 获取 Skill 完整内容（SKILL.md）
     * @param skillName Skill 名称
     * @return Skill 内容
     */
    String getSkillContent(String skillName);

    /**
     * 刷新 GitHub Skill 缓存
     */
    void refreshGitHubCache();

    /**
     * 获取用户已启用的 Skill 实体列表（用于 AI 工作流注入）
     * @param userId 用户ID
     * @return 用户已启用的 Skill 实体列表
     */
    List<UserSkillEnable> getEnabledSkillsByUserId(Long userId);
}
