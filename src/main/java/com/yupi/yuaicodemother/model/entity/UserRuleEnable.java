package com.yupi.yuaicodemother.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import com.mybatisflex.core.keygen.KeyGenerators;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户 Rule 启用表实体类
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(value = "user_rule_enable")
public class UserRuleEnable implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @Id(keyType = KeyType.Generator, value = KeyGenerators.snowFlakeId)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * Rule 名称（唯一标识）
     */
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

    /**
     * 来源类型 SYSTEM/CUSTOM
     */
    private String sourceType;

    /**
     * 是否启用 0-禁用 1-启用
     */
    private Integer enabled;

    /**
     * 创建时间
     */
    @Column("create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @Column("update_time")
    private LocalDateTime updateTime;

    /**
     * 是否删除
     */
    private Integer isDelete;
}
