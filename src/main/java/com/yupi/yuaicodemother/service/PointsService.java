package com.yupi.yuaicodemother.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.yupi.yuaicodemother.model.dto.points.PointsRecordQueryRequest;
import com.yupi.yuaicodemother.model.entity.PointsRecord;
import com.yupi.yuaicodemother.model.vo.PointsRecordVO;

import java.util.List;

/**
 * 积分服务接口
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
public interface PointsService {

    /**
     * 添加积分记录
     *
     * @param userId 用户id
     * @param description 描述
     * @param pointsChange 积分变化
     * @param changeType 变化类型
     * @param relatedId 关联对象id
     * @return 是否成功
     */
    boolean addPointsRecord(Long userId, String description, Integer pointsChange, String changeType, Long relatedId);

    /**
     * 用户签到
     *
     * @param userId 用户id
     * @return 签到获得的积分
     */
    Integer userCheckIn(Long userId);

    /**
     * 检查用户今日是否已签到
     *
     * @param userId 用户id
     * @return 是否已签到
     */
    boolean hasCheckedInToday(Long userId);

    /**
     * 获取用户积分记录分页列表
     *
     * @param pointsRecordQueryRequest 查询请求
     * @param userId 用户id
     * @return 分页结果
     */
    Page<PointsRecordVO> getPointsRecordPage(PointsRecordQueryRequest pointsRecordQueryRequest, Long userId);

    /**
     * 获取用户总积分
     *
     * @param userId 用户id
     * @return 总积分
     */
    Integer getUserTotalPoints(Long userId);

    /**
     * 根据查询条件构造数据查询参数
     *
     * @param pointsRecordQueryRequest 查询请求
     * @return 查询条件
     */
    QueryWrapper getQueryWrapper(PointsRecordQueryRequest pointsRecordQueryRequest);
}
