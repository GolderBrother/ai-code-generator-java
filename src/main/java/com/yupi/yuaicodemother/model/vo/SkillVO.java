package com.yupi.yuaicodemother.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Skill 视图对象
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SkillVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Skill 名称（唯一标识）
     */
    private String name;

    /**
     * Skill 描述
     */
    private String description;

    /**
     * Skill 来源 URL（GitHub 链接）
     */
    private String url;

    /**
     * 来源类型 GITHUB/CUSTOM
     */
    private String sourceType;

    /**
     * 是否已选择
     */
    private Boolean selected;

    /**
     * 选择时间
     */
    private LocalDateTime selectedTime;

    /**
     * Skill 图标首字母
     */
    private String iconLetter;

    /**
     * Skill 分类（可选）
     */
    private String category;
}
