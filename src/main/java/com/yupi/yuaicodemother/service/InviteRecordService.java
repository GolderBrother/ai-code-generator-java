package com.yupi.yuaicodemother.service;

import com.yupi.yuaicodemother.model.entity.InviteRecord;

import java.util.List;

/**
 * 邀请记录服务接口
 *
 * @author James
 */
public interface InviteRecordService {

    /**
     * 为用户生成邀请码
     *
     * @param userId 用户ID
     * @return 邀请码
     */
    String generateInviteCode(Long userId);

    /**
     * 绑定邀请关系（新用户注册时调用）
     *
     * @param inviteCode 邀请码
     * @param inviteeId  被邀请人ID
     * @param registerIp 注册IP
     * @param deviceId   设备ID
     * @return 是否绑定成功
     */
    boolean bindInvite(String inviteCode, Long inviteeId, String registerIp, String deviceId);

    /**
     * 发放邀请注册奖励
     *
     * @param inviteeId 被邀请人ID
     * @return 是否发放成功
     */
    boolean rewardInviteRegister(Long inviteeId);

    /**
     * 获取用户的邀请记录列表
     *
     * @param userId 用户ID
     * @return 邀请记录列表
     */
    List<InviteRecord> getUserInviteRecords(Long userId);

    /**
     * 获取用户的邀请码
     *
     * @param userId 用户ID
     * @return 邀请码
     */
    String getUserInviteCode(Long userId);
}
