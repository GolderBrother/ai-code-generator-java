package com.yupi.yuaicodemother.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 积分记录视图对象
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Data
public class PointsRecordVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    private Long id;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 积分变化描述
     */
    private String description;

    /**
     * 积分变化数量
     */
    private Integer pointsChange;

    /**
     * 变化类型
     */
    private String changeType;

    /**
     * 关联对象id
     */
    private Long relatedId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
