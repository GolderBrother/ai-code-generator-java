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

// import static com.yupi.yuaicodemother.model.entity.table.PointsRecordTableDef.POINTS_RECORD;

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
        PointsRecord pointsRecord = PointsRecord.builder()
                .userId(userId)
                .description(description)
                .pointsChange(pointsChange)
                .changeType(changeType)
                .relatedId(relatedId)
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
                .select("id")
                .from("points_record")
                .where("userId = ?", userId)
                .and("changeType = ?", "SIGN_IN")
                .and("createTime >= ?", startOfDay)
                .and("createTime < ?", endOfDay);

        return pointsRecordMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public Page<PointsRecordVO> getPointsRecordPage(PointsRecordQueryRequest pointsRecordQueryRequest, Long userId) {
        long pageNum = pointsRecordQueryRequest.getPageNum();
        long pageSize = pointsRecordQueryRequest.getPageSize();
        
        QueryWrapper queryWrapper = getQueryWrapper(pointsRecordQueryRequest);
        queryWrapper.and("userId = ?", userId);
        queryWrapper.orderBy("createTime desc");

        Page<PointsRecord> pointsRecordPage = pointsRecordMapper.paginate(pageNum, pageSize, queryWrapper);
        
        // 转换为VO
        Page<PointsRecordVO> pointsRecordVOPage = new Page<>(pageNum, pageSize, pointsRecordPage.getTotalRow());
        List<PointsRecordVO> pointsRecordVOList = BeanUtil.copyToList(pointsRecordPage.getRecords(), PointsRecordVO.class);
        pointsRecordVOPage.setRecords(pointsRecordVOList);
        
        return pointsRecordVOPage;
    }

    @Override
    public Integer getUserTotalPoints(Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .select("SUM(pointsChange) as totalPoints")
                .from("points_record")
                .where("userId = ?", userId);

        PointsRecord result = pointsRecordMapper.selectOneByQuery(queryWrapper);
        return result != null ? result.getPointsChange() : 0;
    }

    @Override
    public QueryWrapper getQueryWrapper(PointsRecordQueryRequest pointsRecordQueryRequest) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .from("points_record");

        if (pointsRecordQueryRequest.getUserId() != null) {
            queryWrapper.and("userId = ?", pointsRecordQueryRequest.getUserId());
        }

        if (StrUtil.isNotBlank(pointsRecordQueryRequest.getChangeType())) {
            queryWrapper.and("changeType = ?", pointsRecordQueryRequest.getChangeType());
        }

        if (StrUtil.isNotBlank(pointsRecordQueryRequest.getStartTime())) {
            LocalDateTime startTime = LocalDateTime.parse(pointsRecordQueryRequest.getStartTime(), 
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            queryWrapper.and("createTime >= ?", startTime);
        }

        if (StrUtil.isNotBlank(pointsRecordQueryRequest.getEndTime())) {
            LocalDateTime endTime = LocalDateTime.parse(pointsRecordQueryRequest.getEndTime(), 
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            queryWrapper.and("createTime <= ?", endTime);
        }

        return queryWrapper;
    }
}
