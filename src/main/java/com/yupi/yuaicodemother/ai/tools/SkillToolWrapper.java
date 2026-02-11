package com.yupi.yuaicodemother.ai.tools;

import cn.hutool.json.JSONObject;
import com.yupi.yuaicodemother.ai.model.message.StreamMessageTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;

/**
 * Skill 工具包装器
 * 将用户选择的 Skill 包装为 BaseTool 以供 LangChain4j 调用
 * Skill 的内容会被注入到 AI 的系统提示中，作为 AI 可用的功能指南
 */
@Slf4j
@Data
@EqualsAndHashCode(callSuper = false)
public class SkillToolWrapper extends BaseTool {

    /**
     * Skill 名称（英文）
     */
    private String skillName;

    /**
     * Skill 显示名称（中文）
     */
    private String displayName;

    /**
     * Skill 描述
     */
    private String skillDescription;

    /**
     * Skill 内容（从 GitHub 或自定义上传）
     * 这是 Skill 的核心内容，会被注入到 AI 系统提示中
     */
    private String skillContent;

    /**
     * Skill 来源类型：GITHUB 或 CUSTOM
     */
    private String sourceType;

    public SkillToolWrapper(String skillName, String displayName, String skillDescription, 
                           String skillContent, String sourceType) {
        this.skillName = skillName;
        this.displayName = displayName;
        this.skillDescription = skillDescription;
        this.skillContent = skillContent;
        this.sourceType = sourceType;
    }

    @Override
    public String getToolName() {
        return "skill_" + skillName;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public StreamMessageTypeEnum getMessageType() {
        return StreamMessageTypeEnum.TOOL_EXECUTED;
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        return String.format("Skill '%s' 已应用到当前对话", displayName);
    }

    /**
     * 获取 Skill 的完整内容
     * 这会被注入到 AI 的系统提示中
     */
    public String getFullContent() {
        StringBuilder sb = new StringBuilder();
        sb.append("## Skill: ").append(displayName).append("\n\n");
        
        if (skillDescription != null && !skillDescription.isEmpty()) {
            sb.append("**描述**: ").append(skillDescription).append("\n\n");
        }
        
        if (skillContent != null && !skillContent.isEmpty()) {
            sb.append("**内容**:\n\n").append(skillContent).append("\n\n");
        }
        
        return sb.toString();
    }
}
