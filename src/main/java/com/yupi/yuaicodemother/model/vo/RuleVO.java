package com.yupi.yuaicodemother.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Rule 视图对象
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Rule ID
     */
    private Long id;

    /**
     * Rule 名称（唯一标识）
     */
    private String name;

    /**
     * Rule 描述
     */
    private String description;

    /**
     * Rule 内容
     */
    private String content;

    /**
     * 主分类（公司代码规范、单元测试等）
     */
    private String category;

    /**
     * 标签（Go,Java,Python 逗号分隔）
     */
    private String tags;

    /**
     * 图标首字母
     */
    private String iconLetter;

    /**
     * 是否已选择
     */
    private Boolean selected;

    /**
     * 来源类型 SYSTEM/CUSTOM
     */
    private String sourceType;

    /**
     * 选择时间
     */
    private LocalDateTime selectedTime;

    /**
     * Rule 链接 URL（可选）
     */
    private String url;
}
