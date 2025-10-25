package com.yupi.yuaicodemother.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.yupi.yuaicodemother.exception.BusinessException;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.mapper.SignInRecordMapper;
import com.yupi.yuaicodemother.model.entity.SignInRecord;
import com.yupi.yuaicodemother.service.SignInRecordService;
import com.yupi.yuaicodemother.service.UserPointsService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 签到记录服务实现
 *
 * @author James
 */
@Slf4j
@Service
public class SignInRecordServiceImpl implements SignInRecordService {

    @Resource
    private SignInRecordMapper signInRecordMapper;

    @Resource
    private UserPointsService userPointsService;

    /**
     * 签到积分规则
     */
    private static final int BASE_POINTS = 5;           // 基础签到积分
    private static final int BONUS_3_DAYS = 3;          // 连续3天额外奖励
    private static final int BONUS_7_DAYS = 10;         // 连续7天额外奖励
    private static final int BONUS_30_DAYS = 50;        // 连续30天额外奖励

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> dailySignIn(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户ID无效");
        }

        // 检查今日是否已签到
        if (hasSignedInToday(userId)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "今日已签到，请勿重复签到");
        }

        try {
            // 获取昨天的签到记录
            LocalDate yesterday = LocalDate.now().minusDays(1);
            QueryWrapper yesterdayQuery = QueryWrapper.create()
                    .from(SignInRecord.class)
                    .where("user_id = {0}", userId)
                    .and("sign_in_date = {0}", yesterday);
            SignInRecord yesterdayRecord = signInRecordMapper.selectOneByQuery(yesterdayQuery);

            // 计算连续签到天数
            int continuousDays = 1;
            if (yesterdayRecord != null) {
                continuousDays = yesterdayRecord.getContinuousDays() + 1;
            }

            // 计算获得的积分
            int pointsEarned = calculateSignInPoints(continuousDays);

            // 创建签到记录
            SignInRecord signInRecord = SignInRecord.builder()
                    .userId(userId)
                    .signInDate(LocalDate.now())
                    .continuousDays(continuousDays)
                    .pointsEarned(pointsEarned)
                    .createTime(LocalDateTime.now())
                    .build();

            signInRecordMapper.insert(signInRecord);

            // 增加用户积分
            userPointsService.addPoints(
                    userId,
                    pointsEarned,
                    "SIGN_IN",
                    String.format("每日签到，连续%d天", continuousDays),
                    signInRecord.getId()
            );

            Map<String, Object> result = new HashMap<>();
            result.put("points", pointsEarned);
            result.put("continuousDays", continuousDays);
            result.put("message", String.format("签到成功！获得%d积分，已连续签到%d天", pointsEarned, continuousDays));

            log.info("用户 {} 签到成功，连续{}天，获得{}积分", userId, continuousDays, pointsEarned);
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("用户 {} 签到失败", userId, e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "签到失败：" + e.getMessage());
        }
    }

    @Override
    public boolean hasSignedInToday(Long userId) {
        if (userId == null || userId <= 0) {
            return false;
        }

        LocalDate today = LocalDate.now();
        QueryWrapper queryWrapper = QueryWrapper.create()
                .from(SignInRecord.class)
                .where("user_id = {0}", userId)
                .and("sign_in_date = {0}", today);

        return signInRecordMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public Integer getContinuousDays(Long userId) {
        if (userId == null || userId <= 0) {
            return 0;
        }

        // 获取最近的签到记录
        QueryWrapper queryWrapper = QueryWrapper.create()
                .from(SignInRecord.class)
                .where("user_id = {0}", userId)
                .orderBy("sign_in_date desc")
                .limit(1);

        SignInRecord latestRecord = signInRecordMapper.selectOneByQuery(queryWrapper);
        if (latestRecord == null) {
            return 0;
        }

        // 检查最近签到是否是今天或昨天
        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        LocalDate signInDate = latestRecord.getSignInDate();

        if (signInDate.equals(today) || signInDate.equals(yesterday)) {
            return latestRecord.getContinuousDays();
        }

        return 0;
    }

    @Override
    public Map<String, Object> getSignInStatus(Long userId) {
        Map<String, Object> status = new HashMap<>();

        // 检查今日是否已签到
        boolean hasSignedInToday = hasSignedInToday(userId);
        status.put("hasSignedInToday", hasSignedInToday);

        // 获取连续签到天数
        Integer continuousDays = getContinuousDays(userId);
        status.put("continuousDays", continuousDays);

        // 获取本月已签到日期列表
        LocalDate firstDayOfMonth = LocalDate.now().withDayOfMonth(1);
        LocalDate lastDayOfMonth = LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth());

        QueryWrapper queryWrapper = QueryWrapper.create()
                .from(SignInRecord.class)
                .where("user_id = {0}", userId)
                .and("sign_in_date >= {0}", firstDayOfMonth)
                .and("sign_in_date <= {0}", lastDayOfMonth)
                .orderBy("sign_in_date asc");

        List<SignInRecord> monthRecords = signInRecordMapper.selectListByQuery(queryWrapper);
        List<String> signedDates = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (SignInRecord record : monthRecords) {
            signedDates.add(record.getSignInDate().format(formatter));
        }

        status.put("signedDates", signedDates);

        return status;
    }

    /**
     * 计算签到积分
     *
     * @param continuousDays 连续签到天数
     * @return 获得的积分
     */
    private int calculateSignInPoints(int continuousDays) {
        int points = BASE_POINTS;

        if (continuousDays >= 30) {
            points += BONUS_30_DAYS;
        } else if (continuousDays >= 7) {
            points += BONUS_7_DAYS;
        } else if (continuousDays >= 3) {
            points += BONUS_3_DAYS;
        }

        return points;
    }
}
