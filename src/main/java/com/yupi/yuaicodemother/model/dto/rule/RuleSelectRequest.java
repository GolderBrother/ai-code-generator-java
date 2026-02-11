package com.yupi.yuaicodemother.model.dto.rule;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * Rule 选择请求
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Data
public class RuleSelectRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Rule 名称
     */
    @NotBlank(message = "Rule 名称不能为空")
    private String ruleName;

    /**
     * Rule 描述
     */
    private String ruleDescription;

    /**
     * Rule 内容
     */
    private String ruleContent;

    /**
     * Rule 分类
     */
    private String ruleCategory;

    /**
     * Rule 标签
     */
    private String ruleTags;
}
