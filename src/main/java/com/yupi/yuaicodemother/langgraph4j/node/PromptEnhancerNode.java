package com.yupi.yuaicodemother.langgraph4j.node;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.yupi.yuaicodemother.ai.tools.SkillDynamicLoader;
import com.yupi.yuaicodemother.ai.tools.SkillToolWrapper;
import com.yupi.yuaicodemother.langgraph4j.model.ImageResource;
import com.yupi.yuaicodemother.langgraph4j.state.WorkflowContext;
import com.yupi.yuaicodemother.monitor.MonitorContext;
import com.yupi.yuaicodemother.monitor.MonitorContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

/**
 * 提示词增强工作节点
 * 负责增强用户提示词，包括：
 * 1. 添加图片资源信息
 * 2. 注入用户已启用的 Skill 内容
 */
@Slf4j
public class PromptEnhancerNode {

    private final SkillDynamicLoader skillDynamicLoader;

    public PromptEnhancerNode(SkillDynamicLoader skillDynamicLoader) {
        this.skillDynamicLoader = skillDynamicLoader;
    }

    public static AsyncNodeAction<MessagesState<String>> create() {
        return create(null);
    }

    public static AsyncNodeAction<MessagesState<String>> create(SkillDynamicLoader skillDynamicLoader) {
        PromptEnhancerNode node = new PromptEnhancerNode(skillDynamicLoader);
        return node.createAction();
    }

    public AsyncNodeAction<MessagesState<String>> createAction() {
        return node_async(state -> {
            WorkflowContext context = WorkflowContext.getContext(state);
            log.info("执行节点: 提示词增强");
            
            // 获取原始提示词和图片列表
            String originalPrompt = context.getOriginalPrompt();
            String imageListStr = context.getImageListStr();
            List<ImageResource> imageList = context.getImageList();
            
            // 构建增强后的提示词
            StringBuilder enhancedPromptBuilder = new StringBuilder();
            enhancedPromptBuilder.append(originalPrompt);
            
            // 1. 如果有图片资源，则添加图片信息
            if (CollUtil.isNotEmpty(imageList) || StrUtil.isNotBlank(imageListStr)) {
                enhancedPromptBuilder.append("\n\n## 可用素材资源\n");
                enhancedPromptBuilder.append("请在生成网站使用以下图片资源，将这些图片合理地嵌入到网站的相应位置中。\n");
                if (CollUtil.isNotEmpty(imageList)) {
                    for (ImageResource image : imageList) {
                        enhancedPromptBuilder.append("- ")
                                .append(image.getCategory().getText())
                                .append("：")
                                .append(image.getDescription())
                                .append("（")
                                .append(image.getUrl())
                                .append("）\n");
                    }
                } else {
                    enhancedPromptBuilder.append(imageListStr);
                }
            }
            
            // 2. 注入用户已启用的 Skill 内容
            String skillsContent = buildSkillsContent(context);
            if (StrUtil.isNotBlank(skillsContent)) {
                context.setSkillsContent(skillsContent);
                enhancedPromptBuilder.append("\n\n## 可用的 AI Skill\n");
                enhancedPromptBuilder.append(skillsContent);
            }
            
            String enhancedPrompt = enhancedPromptBuilder.toString();
            
            // 更新状态
            context.setCurrentStep("提示词增强");
            context.setEnhancedPrompt(enhancedPrompt);
            log.info("提示词增强完成，增强后长度: {} 字符", enhancedPrompt.length());
            
            return WorkflowContext.saveContext(context);
        });
    }

    /**
     * 构建 Skills 内容字符串
     * 从用户已启用的 Skill 合并生成
     */
    private String buildSkillsContent(WorkflowContext context) {
        try {
            if (skillDynamicLoader == null) {
                log.warn("SkillDynamicLoader 未初始化");
                return "";
            }

            // 获取用户 ID
            Long userId = context.getUserId();
            if (userId == null) {
                // 尝试从 MonitorContextHolder 中获取
                MonitorContext monitorContext = MonitorContextHolder.getContext();
                if (monitorContext != null && monitorContext.getUserId() != null) {
                    userId = Long.parseLong(monitorContext.getUserId());
                    context.setUserId(userId);
                } else {
                    log.warn("无法获取用户 ID");
                    return "";
                }
            }

            // 加载用户已启用的 Skill
            SkillToolWrapper[] skillTools = skillDynamicLoader.loadEnabledSkills(userId);
            
            if (skillTools.length == 0) {
                log.info("用户 {} 未启用任何 Skill", userId);
                return "";
            }

            // 合并 Skill 内容
            StringBuilder skillsBuilder = new StringBuilder();
            for (SkillToolWrapper skillTool : skillTools) {
                skillsBuilder.append(skillTool.getFullContent()).append("\n");
            }

            log.info("为用户 {} 加载了 {} 个 Skill，总长度: {} 字符", userId, skillTools.length, skillsBuilder.length());
            return skillsBuilder.toString();
        } catch (Exception e) {
            log.error("构建 Skill 内容失败", e);
            return "";
        }
    }
}