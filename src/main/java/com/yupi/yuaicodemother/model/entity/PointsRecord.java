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

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 积分记录 实体类
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("points_record")
public class PointsRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @Id(keyType = KeyType.Generator, value = KeyGenerators.snowFlakeId)
    private Long id;

    /**
     * 用户id
     */
    @Column("userId")
    private Long userId;

    /**
     * 积分变化描述
     */
    @Column("description")
    private String description;

    /**
     * 积分变化数量（正数为增加，负数为减少）
     */
    @Column("pointsChange")
    private Integer pointsChange;

    /**
     * 变化类型：SIGN_IN(签到), CREATE_APP(创建应用), APP_CHAT(应用对话), INVITE(邀请), REGISTER(注册), CONSUME(消费)
     */
    @Column("changeType")
    private String changeType;

    /**
     * 关联对象id（如应用id、对话id等）
     */
    @Column("relatedId")
    private Long relatedId;

    /**
     * 创建时间
     */
    @Column("createTime")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @Column("updateTime")
    private LocalDateTime updateTime;

    /**
     * 是否删除
     */
    @Column(value = "isDelete", isLogicDelete = true)
    private Integer isDelete;
}
