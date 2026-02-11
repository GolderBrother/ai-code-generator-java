package com.yupi.yuaicodemother.ai.tools;

import com.yupi.yuaicodemother.model.entity.UserSkillEnable;
import com.yupi.yuaicodemother.service.SkillService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Skill 工具动态加载器
 * 负责从数据库加载用户已启用的 Skill，并转换为 LangChain4j 可调用的工具
 */
@Slf4j
@Component
public class SkillDynamicLoader {

    @Autowired(required = false)
    private SkillService skillService;

    /**
     * 缓存已加载的 Skill 工具包装器
     * Key: skillName, Value: SkillToolWrapper
     */
    private final Map<String, SkillToolWrapper> skillToolCache = new ConcurrentHashMap<>();

    /**
     * 加载用户的已启用 Skill
     *
     * @param userId 用户 ID
     * @return Skill 工具包装器数组
     */
    public SkillToolWrapper[] loadEnabledSkills(Long userId) {
        try {
            log.info("为用户 {} 加载已启用的 Skill", userId);

            List<SkillToolWrapper> toolWrappers = new ArrayList<>();
            
            if (skillService != null) {
                // 从服务获取用户已启用的 Skill（存储在 UserSkillEnable 表中）
                List<UserSkillEnable> enabledSkills = skillService.getEnabledSkillsByUserId(userId);
                
                for (UserSkillEnable skillEntity : enabledSkills) {
                    try {
                        String skillName = skillEntity.getSkillName();
                        String displayName = skillName.replace("-", " ");
                        String description = skillEntity.getSkillDescription();
                        String content = skillEntity.getSkillContent();
                        String sourceType = skillEntity.getSourceType();

                        if (skillName == null || skillName.isEmpty()) {
                            log.warn("Skill 名称为空，跳过");
                            continue;
                        }

                        // 创建 Skill 工具包装器
                        SkillToolWrapper wrapper = new SkillToolWrapper(
                                skillName,
                                displayName != null ? displayName : skillName,
                                description != null ? description : "",
                                content != null ? content : "",
                                sourceType != null ? sourceType : "CUSTOM"
                        );

                        toolWrappers.add(wrapper);
                        skillToolCache.put(skillName, wrapper);
                        log.info("已加载 Skill: {} (类型: {})", skillName, sourceType);
                    } catch (Exception e) {
                        log.error("加载 Skill 失败，Skill 信息: {}", skillEntity.getSkillName(), e);
                    }
                }
            }

            log.info("为用户 {} 加载了 {} 个 Skill", userId, toolWrappers.size());
            return toolWrappers.toArray(new SkillToolWrapper[0]);
        } catch (Exception e) {
            log.error("加载用户 {} 的 Skill 失败", userId, e);
            return new SkillToolWrapper[0];
        }
    }

    /**
     * 清空工具缓存
     */
    public void clearCache() {
        skillToolCache.clear();
        log.info("Skill 工具缓存已清空");
    }

    /**
     * 获取已缓存的工具
     *
     * @param skillName Skill 名称
     * @return 工具包装器，如果不存在则返回 null
     */
    public SkillToolWrapper getCachedTool(String skillName) {
        return skillToolCache.get(skillName);
    }
}
