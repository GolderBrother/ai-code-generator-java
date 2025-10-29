-- 完善积分体系 - 新增表
-- @author James
-- @date 2025-10-25

-- 1. 用户积分表（独立管理用户积分）
CREATE TABLE IF NOT EXISTS `user_points` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `userId` bigint NOT NULL COMMENT '用户ID',
  `totalPoints` int NOT NULL DEFAULT 0 COMMENT '累计获得积分',
  `availablePoints` int NOT NULL DEFAULT 0 COMMENT '当前可用积分',
  `frozenPoints` int NOT NULL DEFAULT 0 COMMENT '冻结积分（预留）',
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `isDelete` tinyint NOT NULL DEFAULT 0 COMMENT '是否删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_userId` (`userId`),
  INDEX `idx_availablePoints` (`availablePoints`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户积分表';

-- 2. 签到记录表
CREATE TABLE IF NOT EXISTS `sign_in_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `userId` bigint NOT NULL COMMENT '用户ID',
  `signInDate` date NOT NULL COMMENT '签到日期',
  `continuousDays` int NOT NULL DEFAULT 1 COMMENT '连续签到天数',
  `pointsEarned` int NOT NULL DEFAULT 0 COMMENT '本次签到获得积分',
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `isDelete` tinyint NOT NULL DEFAULT 0 COMMENT '是否删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_userId_signInDate` (`userId`, `signInDate`),
  INDEX `idx_userId` (`userId`),
  INDEX `idx_signInDate` (`signInDate`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='签到记录表';

-- 3. 邀请记录表
CREATE TABLE IF NOT EXISTS `invite_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `inviterId` bigint NOT NULL COMMENT '邀请人ID',
  `inviteeId` bigint DEFAULT NULL COMMENT '被邀请人ID',
  `inviteCode` varchar(32) NOT NULL COMMENT '邀请码',
  `registerIp` varchar(128) DEFAULT NULL COMMENT '注册IP',
  `deviceId` varchar(128) DEFAULT NULL COMMENT '设备ID',
  `status` varchar(32) NOT NULL DEFAULT 'PENDING' COMMENT '状态（PENDING:待确认, REGISTERED:已注册, REWARDED:已奖励, REVOKED:已回收）',
  `inviterPoints` int DEFAULT 0 COMMENT '邀请人获得积分',
  `inviteePoints` int DEFAULT 0 COMMENT '被邀请人获得积分',
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `registerTime` datetime DEFAULT NULL COMMENT '注册时间',
  `rewardTime` datetime DEFAULT NULL COMMENT '奖励发放时间',
  `isDelete` tinyint NOT NULL DEFAULT 0 COMMENT '是否删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inviteCode` (`inviteCode`),
  INDEX `idx_inviterId` (`inviterId`),
  INDEX `idx_inviteeId` (`inviteeId`),
  INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='邀请记录表';

-- 4. 扩展积分记录表字段（如果已存在则添加新字段）
ALTER TABLE `points_record` 
  ADD COLUMN IF NOT EXISTS `balance` int DEFAULT 0 COMMENT '变动后余额',
  ADD COLUMN IF NOT EXISTS `type` varchar(64) DEFAULT NULL COMMENT '积分类型（SIGN_IN:签到, REGISTER:注册, INVITE:邀请, GENERATE:生成应用, FIRST_GENERATE:首次生成, EXPIRE:过期）',
  ADD COLUMN IF NOT EXISTS `status` varchar(32) DEFAULT 'ACTIVE' COMMENT '积分状态（ACTIVE:有效, EXPIRED:已过期, CONSUMED:已消费）',
  ADD COLUMN IF NOT EXISTS `reason` varchar(512) DEFAULT NULL COMMENT '变动原因描述',
  ADD COLUMN IF NOT EXISTS `expireTime` datetime DEFAULT NULL COMMENT '积分过期时间',
  ADD COLUMN IF NOT EXISTS `remainingPoints` int DEFAULT 0 COMMENT '剩余积分（用于FIFO消费追踪）';

-- 5. 为积分记录表添加索引
ALTER TABLE `points_record`
  ADD INDEX IF NOT EXISTS `idx_type` (`type`),
  ADD INDEX IF NOT EXISTS `idx_status` (`status`),
  ADD INDEX IF NOT EXISTS `idx_expireTime` (`expireTime`);
