package com.yupi.yuaicodemother.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.yupi.yuaicodemother.mapper.PointsRecordMapper;
import com.yupi.yuaicodemother.model.dto.points.PointsRecordQueryRequest;
import com.yupi.yuaicodemother.model.entity.PointsRecord;
import com.yupi.yuaicodemother.model.vo.PointsRecordVO;
import com.yupi.yuaicodemother.service.PointsService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static com.yupi.yuaicodemother.model.entity.table.PointsRecordTableDef.POINTS_RECORD;

/**
 * 积分服务实现类
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Service
public class PointsServiceImpl implements PointsService {

    @Resource
    private PointsRecordMapper pointsRecordMapper;

    @Override
    public boolean addPointsRecord(Long userId, String description, Integer pointsChange, String changeType, Long relatedId) {
        // 查询用户当前积分余额
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(POINTS_RECORD.USER_ID.eq(userId))
                .orderBy(POINTS_RECORD.CREATE_TIME.desc())
                .limit(1);
        PointsRecord lastRecord = pointsRecordMapper.selectOneByQuery(queryWrapper);
        int currentBalance = (lastRecord != null && lastRecord.getBalance() != null) ? lastRecord.getBalance() : 0;
        int newBalance = currentBalance + pointsChange;
        
        PointsRecord pointsRecord = PointsRecord.builder()
                .userId(userId)
                .points(pointsChange)  // 新字段：积分变动数量
                .balance(newBalance)   // 新字段：变动后余额
                .type(changeType)      // 新字段：积分类型
                .status("ACTIVE")      // 新字段：积分状态
                .reason(description)   // 新字段：变动原因
                .relatedId(relatedId)
                .description(description)  // 兼容旧字段
                .pointsChange(pointsChange) // 兼容旧字段
                .changeType(changeType)     // 兼容旧字段
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();
        return pointsRecordMapper.insert(pointsRecord) > 0;
    }

    @Override
    public Integer userCheckIn(Long userId) {
        // 检查今日是否已签到
        if (hasCheckedInToday(userId)) {
            return 0;
        }

        // 签到获得10积分
        int points = 10;
        addPointsRecord(userId, "每日签到", points, "SIGN_IN", null);
        return points;
    }

    @Override
    public boolean hasCheckedInToday(Long userId) {
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.plusDays(1).atStartOfDay();

        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(POINTS_RECORD.USER_ID.eq(userId))
                .and(POINTS_RECORD.CHANGE_TYPE.eq("SIGN_IN"))
                .and(POINTS_RECORD.CREATE_TIME.ge(startOfDay))
                .and(POINTS_RECORD.CREATE_TIME.lt(endOfDay));

        return pointsRecordMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public Page<PointsRecordVO> getPointsRecordPage(PointsRecordQueryRequest pointsRecordQueryRequest, Long userId) {
        long pageNum = pointsRecordQueryRequest.getPageNum();
        long pageSize = pointsRecordQueryRequest.getPageSize();
        
        QueryWrapper queryWrapper = getQueryWrapper(pointsRecordQueryRequest);
        queryWrapper.and(POINTS_RECORD.USER_ID.eq(userId));
        queryWrapper.orderBy(POINTS_RECORD.CREATE_TIME.desc());

        Page<PointsRecord> pointsRecordPage = pointsRecordMapper.paginate(pageNum, pageSize, queryWrapper);
        
        // 转换为VO
        Page<PointsRecordVO> pointsRecordVOPage = new Page<>(pageNum, pageSize, pointsRecordPage.getTotalRow());
        List<PointsRecordVO> pointsRecordVOList = BeanUtil.copyToList(pointsRecordPage.getRecords(), PointsRecordVO.class);
        pointsRecordVOPage.setRecords(pointsRecordVOList);
        
        return pointsRecordVOPage;
    }

    @Override
    public Integer getUserTotalPoints(Long userId) {
        // 直接查询最新的余额记录
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(POINTS_RECORD.USER_ID.eq(userId))
                .orderBy(POINTS_RECORD.CREATE_TIME.desc())
                .limit(1);

        PointsRecord result = pointsRecordMapper.selectOneByQuery(queryWrapper);
        return result != null ? result.getBalance() : 0;
    }

    @Override
    public QueryWrapper getQueryWrapper(PointsRecordQueryRequest pointsRecordQueryRequest) {
        QueryWrapper queryWrapper = QueryWrapper.create();

        if (pointsRecordQueryRequest.getUserId() != null) {
            queryWrapper.and(POINTS_RECORD.USER_ID.eq(pointsRecordQueryRequest.getUserId()));
        }

        if (StrUtil.isNotBlank(pointsRecordQueryRequest.getChangeType())) {
            queryWrapper.and(POINTS_RECORD.CHANGE_TYPE.eq(pointsRecordQueryRequest.getChangeType()));
        }

        if (StrUtil.isNotBlank(pointsRecordQueryRequest.getStartTime())) {
            LocalDateTime startTime = LocalDateTime.parse(pointsRecordQueryRequest.getStartTime(), 
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            queryWrapper.and(POINTS_RECORD.CREATE_TIME.ge(startTime));
        }

        if (StrUtil.isNotBlank(pointsRecordQueryRequest.getEndTime())) {
            LocalDateTime endTime = LocalDateTime.parse(pointsRecordQueryRequest.getEndTime(), 
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            queryWrapper.and(POINTS_RECORD.CREATE_TIME.le(endTime));
        }

        return queryWrapper;
    }
}
