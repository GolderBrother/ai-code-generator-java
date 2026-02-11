package com.yupi.yuaicodemother.model.dto.skill;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * Skill 选择请求
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Data
public class SkillSelectRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Skill 名称
     */
    @NotBlank(message = "Skill 名称不能为空")
    private String skillName;

    /**
     * Skill 描述
     */
    private String skillDescription;

    /**
     * Skill URL
     */
    private String skillUrl;
}
