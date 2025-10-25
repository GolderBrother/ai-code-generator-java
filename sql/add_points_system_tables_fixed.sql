-- 积分体系相关表创建脚本（修复版）

-- 1. 用户积分表
CREATE TABLE IF NOT EXISTS `user_points` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
  `userId` bigint NOT NULL COMMENT '用户ID',
  `totalPoints` int DEFAULT 0 NOT NULL COMMENT '累计获得积分',
  `availablePoints` int DEFAULT 0 NOT NULL COMMENT '当前可用积分',
  `frozenPoints` int DEFAULT 0 NOT NULL COMMENT '冻结积分（预留）',
  `createTime` datetime DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT '创建时间',
  `updateTime` datetime DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `isDelete` tinyint DEFAULT 0 NOT NULL COMMENT '是否删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_userId` (`userId`),
  KEY `idx_availablePoints` (`availablePoints`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户积分表';

-- 2. 签到记录表
CREATE TABLE IF NOT EXISTS `sign_in_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
  `userId` bigint NOT NULL COMMENT '用户ID',
  `signInDate` date NOT NULL COMMENT '签到日期',
  `continuousDays` int DEFAULT 1 NOT NULL COMMENT '连续签到天数',
  `pointsEarned` int DEFAULT 0 NOT NULL COMMENT '本次签到获得积分',
  `createTime` datetime DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT '创建时间',
  `isDelete` tinyint DEFAULT 0 NOT NULL COMMENT '是否删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_userId_signInDate` (`userId`, `signInDate`),
  KEY `idx_userId` (`userId`),
  KEY `idx_signInDate` (`signInDate`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='签到记录表';

-- 3. 邀请记录表
CREATE TABLE IF NOT EXISTS `invite_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
  `inviterId` bigint NOT NULL COMMENT '邀请人ID',
  `inviteeId` bigint DEFAULT NULL COMMENT '被邀请人ID',
  `inviteCode` varchar(32) NOT NULL COMMENT '邀请码',
  `registerIp` varchar(128) DEFAULT NULL COMMENT '注册IP',
  `deviceId` varchar(128) DEFAULT NULL COMMENT '设备ID',
  `status` varchar(32) DEFAULT 'PENDING' NOT NULL COMMENT '状态（PENDING:待确认, REGISTERED:已注册, REWARDED:已奖励, REVOKED:已回收）',
  `inviterPoints` int DEFAULT 0 NOT NULL COMMENT '邀请人获得积分',
  `inviteePoints` int DEFAULT 0 NOT NULL COMMENT '被邀请人获得积分',
  `createTime` datetime DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT '创建时间',
  `registerTime` datetime DEFAULT NULL COMMENT '注册时间',
  `rewardTime` datetime DEFAULT NULL COMMENT '奖励发放时间',
  `isDelete` tinyint DEFAULT 0 NOT NULL COMMENT '是否删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inviteCode` (`inviteCode`),
  KEY `idx_inviterId` (`inviterId`),
  KEY `idx_inviteeId` (`inviteeId`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='邀请记录表';

-- 4. 检查并添加积分记录表的新字段
-- 注意：这里使用存储过程来安全地添加字段

DELIMITER $$

DROP PROCEDURE IF EXISTS add_points_record_columns$$

CREATE PROCEDURE add_points_record_columns()
BEGIN
    -- 添加 points 字段
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS 
        WHERE TABLE_SCHEMA = DATABASE() 
        AND TABLE_NAME = 'points_record' 
        AND COLUMN_NAME = 'points'
    ) THEN
        ALTER TABLE `points_record` ADD COLUMN `points` int NOT NULL COMMENT '积分变动数量（正数为增加，负数为扣减）';
    END IF;

    -- 添加 balance 字段
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS 
        WHERE TABLE_SCHEMA = DATABASE() 
        AND TABLE_NAME = 'points_record' 
        AND COLUMN_NAME = 'balance'
    ) THEN
        ALTER TABLE `points_record` ADD COLUMN `balance` int DEFAULT 0 NOT NULL COMMENT '变动后余额';
    END IF;

    -- 添加 type 字段
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS 
        WHERE TABLE_SCHEMA = DATABASE() 
        AND TABLE_NAME = 'points_record' 
        AND COLUMN_NAME = 'type'
    ) THEN
        ALTER TABLE `points_record` ADD COLUMN `type` varchar(64) DEFAULT NULL COMMENT '积分类型（SIGN_IN:签到, REGISTER:注册, INVITE:邀请, GENERATE:生成应用, FIRST_GENERATE:首次生成, EXPIRE:过期）';
    END IF;

    -- 添加 status 字段
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS 
        WHERE TABLE_SCHEMA = DATABASE() 
        AND TABLE_NAME = 'points_record' 
        AND COLUMN_NAME = 'status'
    ) THEN
        ALTER TABLE `points_record` ADD COLUMN `status` varchar(32) DEFAULT 'ACTIVE' NOT NULL COMMENT '积分状态（ACTIVE:有效, EXPIRED:已过期, CONSUMED:已消费）';
    END IF;

    -- 添加 reason 字段
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS 
        WHERE TABLE_SCHEMA = DATABASE() 
        AND TABLE_NAME = 'points_record' 
        AND COLUMN_NAME = 'reason'
    ) THEN
        ALTER TABLE `points_record` ADD COLUMN `reason` varchar(512) DEFAULT NULL COMMENT '变动原因描述';
    END IF;

    -- 添加 expireTime 字段
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS 
        WHERE TABLE_SCHEMA = DATABASE() 
        AND TABLE_NAME = 'points_record' 
        AND COLUMN_NAME = 'expireTime'
    ) THEN
        ALTER TABLE `points_record` ADD COLUMN `expireTime` datetime DEFAULT NULL COMMENT '积分过期时间';
    END IF;

    -- 添加 remainingPoints 字段
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS 
        WHERE TABLE_SCHEMA = DATABASE() 
        AND TABLE_NAME = 'points_record' 
        AND COLUMN_NAME = 'remainingPoints'
    ) THEN
        ALTER TABLE `points_record` ADD COLUMN `remainingPoints` int DEFAULT 0 NOT NULL COMMENT '剩余积分（用于FIFO消费追踪）';
    END IF;
END$$

DELIMITER ;

-- 执行存储过程
CALL add_points_record_columns();

-- 删除存储过程
DROP PROCEDURE IF EXISTS add_points_record_columns;

-- 5. 添加索引（如果不存在）
-- 为 points_record 表添加索引

-- 检查并添加 idx_type 索引
SET @index_exists = (
    SELECT COUNT(1) 
    FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'points_record' 
    AND INDEX_NAME = 'idx_type'
);

SET @sql = IF(@index_exists = 0, 
    'ALTER TABLE `points_record` ADD INDEX `idx_type` (`type`)', 
    'SELECT "Index idx_type already exists"'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 检查并添加 idx_status 索引
SET @index_exists = (
    SELECT COUNT(1) 
    FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'points_record' 
    AND INDEX_NAME = 'idx_status'
);

SET @sql = IF(@index_exists = 0, 
    'ALTER TABLE `points_record` ADD INDEX `idx_status` (`status`)', 
    'SELECT "Index idx_status already exists"'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 检查并添加 idx_expireTime 索引
SET @index_exists = (
    SELECT COUNT(1) 
    FROM information_schema.STATISTICS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'points_record' 
    AND INDEX_NAME = 'idx_expireTime'
);

SET @sql = IF(@index_exists = 0, 
    'ALTER TABLE `points_record` ADD INDEX `idx_expireTime` (`expireTime`)', 
    'SELECT "Index idx_expireTime already exists"'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 完成
SELECT '积分体系表创建/更新完成！' AS message;
