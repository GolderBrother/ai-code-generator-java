package com.yupi.yuaicodemother.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.yupi.yuaicodemother.exception.BusinessException;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.mapper.PointsRecordMapper;
import com.yupi.yuaicodemother.mapper.UserPointsMapper;
import com.yupi.yuaicodemother.model.entity.PointsRecord;
import com.yupi.yuaicodemother.model.entity.UserPoints;
import com.yupi.yuaicodemother.service.UserPointsService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 用户积分服务实现
 *
 * @author James
 */
@Slf4j
@Service
public class UserPointsServiceImpl implements UserPointsService {

    @Resource
    private UserPointsMapper userPointsMapper;

    @Resource
    private PointsRecordMapper pointsRecordMapper;

    @Override
    public UserPoints getOrCreateUserPoints(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户ID无效");
        }

        QueryWrapper queryWrapper = QueryWrapper.create()
                .from(UserPoints.class)
                .where("user_id = {0}", userId);
        UserPoints userPoints = userPointsMapper.selectOneByQuery(queryWrapper);

        if (userPoints == null) {
            // 创建新的用户积分记录
            userPoints = UserPoints.builder()
                    .userId(userId)
                    .totalPoints(0)
                    .availablePoints(0)
                    .frozenPoints(0)
                    .createTime(LocalDateTime.now())
                    .updateTime(LocalDateTime.now())
                    .build();
            userPointsMapper.insert(userPoints);
        }

        return userPoints;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addPoints(Long userId, Integer points, String type, String reason, Long relatedId) {
        if (userId == null || points == null || points <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数错误");
        }

        try {
            // 获取或创建用户积分记录
            UserPoints userPoints = getOrCreateUserPoints(userId);

            // 更新积分
            int newTotalPoints = userPoints.getTotalPoints() + points;
            int newAvailablePoints = userPoints.getAvailablePoints() + points;

            userPoints.setTotalPoints(newTotalPoints);
            userPoints.setAvailablePoints(newAvailablePoints);
            userPoints.setUpdateTime(LocalDateTime.now());

            int updateResult = userPointsMapper.update(userPoints);
            if (updateResult <= 0) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新用户积分失败");
            }

            // 记录积分变动
            PointsRecord pointsRecord = PointsRecord.builder()
                    .userId(userId)
                    .points(points)
                    .balance(newAvailablePoints)
                    .type(type)
                    .status("ACTIVE")
                    .reason(reason)
                    .relatedId(relatedId)
                    .remainingPoints(points)
                    .createTime(LocalDateTime.now())
                    .build();

            pointsRecordMapper.insert(pointsRecord);

            log.info("用户 {} 增加积分成功，类型：{}，数量：{}，原因：{}", userId, type, points, reason);
            return true;
        } catch (Exception e) {
            log.error("用户 {} 增加积分失败", userId, e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "增加积分失败：" + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductPoints(Long userId, Integer points, String type, String reason, Long relatedId) {
        if (userId == null || points == null || points <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数错误");
        }

        try {
            // 获取用户积分记录
            UserPoints userPoints = getOrCreateUserPoints(userId);

            // 检查积分是否充足
            if (userPoints.getAvailablePoints() < points) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "积分不足");
            }

            // 扣减积分
            int newAvailablePoints = userPoints.getAvailablePoints() - points;
            userPoints.setAvailablePoints(newAvailablePoints);
            userPoints.setUpdateTime(LocalDateTime.now());

            int updateResult = userPointsMapper.update(userPoints);
            if (updateResult <= 0) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新用户积分失败");
            }

            // 记录积分变动（负数表示扣减）
            PointsRecord pointsRecord = PointsRecord.builder()
                    .userId(userId)
                    .points(-points)
                    .balance(newAvailablePoints)
                    .type(type)
                    .status("CONSUMED")
                    .reason(reason)
                    .relatedId(relatedId)
                    .createTime(LocalDateTime.now())
                    .build();

            pointsRecordMapper.insert(pointsRecord);

            log.info("用户 {} 扣减积分成功，类型：{}，数量：{}，原因：{}", userId, type, points, reason);
            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("用户 {} 扣减积分失败", userId, e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "扣减积分失败：" + e.getMessage());
        }
    }

    @Override
    public Integer getAvailablePoints(Long userId) {
        UserPoints userPoints = getOrCreateUserPoints(userId);
        return userPoints.getAvailablePoints();
    }

    @Override
    public boolean checkPointsSufficient(Long userId, Integer points) {
        if (userId == null || points == null || points <= 0) {
            return false;
        }
        Integer availablePoints = getAvailablePoints(userId);
        return availablePoints >= points;
    }
}
