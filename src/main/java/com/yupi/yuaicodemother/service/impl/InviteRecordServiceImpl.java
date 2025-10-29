package com.yupi.yuaicodemother.service.impl;

import cn.hutool.core.util.RandomUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.yupi.yuaicodemother.exception.BusinessException;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.mapper.InviteRecordMapper;
import com.yupi.yuaicodemother.mapper.UserMapper;
import com.yupi.yuaicodemother.model.entity.InviteRecord;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.service.InviteRecordService;
import com.yupi.yuaicodemother.service.UserPointsService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 邀请记录服务实现
 *
 * @author James
 */
@Slf4j
@Service
public class InviteRecordServiceImpl implements InviteRecordService {

    @Resource
    private InviteRecordMapper inviteRecordMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private UserPointsService userPointsService;

    /**
     * 邀请奖励积分
     */
    private static final int INVITER_REGISTER_POINTS = 50;  // 邀请人注册奖励
    private static final int INVITEE_REGISTER_POINTS = 50;  // 被邀请人注册奖励

    @Override
    public String generateInviteCode(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户ID无效");
        }

        // 生成6位随机邀请码
        String inviteCode;
        int maxAttempts = 10;
        int attempts = 0;

        do {
            inviteCode = RandomUtil.randomString(6).toUpperCase();
            attempts++;

            // 检查邀请码是否已存在
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .from(InviteRecord.class)
                    .where("invite_code = {0}", inviteCode);
            long count = inviteRecordMapper.selectCountByQuery(queryWrapper);

            if (count == 0) {
                break;
            }

            if (attempts >= maxAttempts) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "生成邀请码失败，请重试");
            }
        } while (true);

        // 创建邀请记录
        InviteRecord inviteRecord = InviteRecord.builder()
                .inviterId(userId)
                .inviteCode(inviteCode)
                .status("PENDING")
                .createTime(LocalDateTime.now())
                .build();

        inviteRecordMapper.insert(inviteRecord);

        log.info("为用户 {} 生成邀请码：{}", userId, inviteCode);
        return inviteCode;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean bindInvite(String inviteCode, Long inviteeId, String registerIp, String deviceId) {
        if (inviteCode == null || inviteCode.isEmpty() || inviteeId == null || inviteeId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数错误");
        }

        try {
            // 查找邀请记录
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .from(InviteRecord.class)
                    .where("invite_code = {0}", inviteCode)
                    .and("status = {0}", "PENDING");

            InviteRecord inviteRecord = inviteRecordMapper.selectOneByQuery(queryWrapper);
            if (inviteRecord == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "邀请码无效或已使用");
            }

            // 检查是否自己邀请自己
            if (inviteRecord.getInviterId().equals(inviteeId)) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "不能使用自己的邀请码");
            }

            // 更新邀请记录
            inviteRecord.setInviteeId(inviteeId);
            inviteRecord.setRegisterIp(registerIp);
            inviteRecord.setDeviceId(deviceId);
            inviteRecord.setStatus("REGISTERED");
            inviteRecord.setRegisterTime(LocalDateTime.now());

            inviteRecordMapper.update(inviteRecord);

            log.info("绑定邀请关系成功，邀请人：{}，被邀请人：{}", inviteRecord.getInviterId(), inviteeId);
            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("绑定邀请关系失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "绑定邀请关系失败：" + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rewardInviteRegister(Long inviteeId) {
        if (inviteeId == null || inviteeId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户ID无效");
        }

        try {
            // 查找邀请记录
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .from(InviteRecord.class)
                    .where("invitee_id = {0}", inviteeId)
                    .and("status = {0}", "REGISTERED");

            InviteRecord inviteRecord = inviteRecordMapper.selectOneByQuery(queryWrapper);
            if (inviteRecord == null) {
                log.info("用户 {} 没有邀请记录，跳过邀请奖励", inviteeId);
                return false;
            }

            Long inviterId = inviteRecord.getInviterId();

            // 发放邀请人奖励
            userPointsService.addPoints(
                    inviterId,
                    INVITER_REGISTER_POINTS,
                    "INVITE",
                    "邀请好友注册奖励",
                    inviteRecord.getId()
            );

            // 发放被邀请人奖励
            userPointsService.addPoints(
                    inviteeId,
                    INVITEE_REGISTER_POINTS,
                    "REGISTER",
                    "通过邀请码注册奖励",
                    inviteRecord.getId()
            );

            // 更新邀请记录
            inviteRecord.setStatus("REWARDED");
            inviteRecord.setInviterPoints(INVITER_REGISTER_POINTS);
            inviteRecord.setInviteePoints(INVITEE_REGISTER_POINTS);
            inviteRecord.setRewardTime(LocalDateTime.now());

            inviteRecordMapper.update(inviteRecord);

            log.info("发放邀请注册奖励成功，邀请人：{} 获得 {} 积分，被邀请人：{} 获得 {} 积分",
                    inviterId, INVITER_REGISTER_POINTS, inviteeId, INVITEE_REGISTER_POINTS);
            return true;
        } catch (Exception e) {
            log.error("发放邀请注册奖励失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "发放邀请奖励失败：" + e.getMessage());
        }
    }

    @Override
    public List<InviteRecord> getUserInviteRecords(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户ID无效");
        }

        QueryWrapper queryWrapper = QueryWrapper.create()
                .from(InviteRecord.class)
                .where("inviter_id = {0}", userId)
                .orderBy("create_time desc");

        return inviteRecordMapper.selectListByQuery(queryWrapper);
    }

    @Override
    public String getUserInviteCode(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户ID无效");
        }

        // 先查找用户已有的邀请码
        QueryWrapper queryWrapper = QueryWrapper.create()
                .from(InviteRecord.class)
                .where("inviter_id = {0}", userId)
                .and("status = {0}", "PENDING")
                .orderBy("create_time desc")
                .limit(1);

        InviteRecord inviteRecord = inviteRecordMapper.selectOneByQuery(queryWrapper);

        if (inviteRecord != null) {
            return inviteRecord.getInviteCode();
        }

        // 如果没有，则生成新的邀请码
        return generateInviteCode(userId);
    }
}
