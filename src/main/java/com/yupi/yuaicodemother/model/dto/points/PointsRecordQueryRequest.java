package com.yupi.yuaicodemother.model.dto.points;

import com.yupi.yuaicodemother.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 积分记录查询请求
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class PointsRecordQueryRequest extends PageRequest {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 变化类型
     */
    private String changeType;

    /**
     * 开始时间
     */
    private String startTime;

    /**
     * 结束时间
     */
    private String endTime;
}
