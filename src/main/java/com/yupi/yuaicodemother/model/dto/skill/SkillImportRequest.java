package com.yupi.yuaicodemother.model.dto.skill;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * Skill 导入请求
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Data
public class SkillImportRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 导入类型: URL / CONTENT
     */
    @NotBlank(message = "导入类型不能为空")
    private String importType;

    /**
     * GitHub URL 或其他 URL
     * 当 importType 为 URL 时必填
     */
    private String url;

    /**
     * Skill 内容（SKILL.md 的内容）
     * 当 importType 为 CONTENT 时必填
     */
    private String content;

    /**
     * 自定义 Skill 名称
     * 可选，如果不提供则从内容中解析
     */
    private String customName;

    /**
     * 自定义 Skill 描述
     * 可选，如果不提供则从内容中解析
     */
    private String customDescription;
}
