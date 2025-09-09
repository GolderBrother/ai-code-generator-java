-- 添加用户表字段
ALTER TABLE `user` ADD COLUMN `points` int DEFAULT 0 COMMENT '用户积分';
ALTER TABLE `user` ADD COLUMN `inviteCode` varchar(32) DEFAULT NULL COMMENT '邀请码';
ALTER TABLE `user` ADD COLUMN `email` varchar(128) DEFAULT NULL COMMENT '邮箱';

-- 创建积分记录表
CREATE TABLE `points_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
  `userId` bigint NOT NULL COMMENT '用户id',
  `description` varchar(512) NOT NULL COMMENT '积分变化描述',
  `pointsChange` int NOT NULL COMMENT '积分变化数量（正数为增加，负数为减少）',
  `changeType` varchar(32) NOT NULL COMMENT '变化类型：SIGN_IN(签到), CREATE_APP(创建应用), APP_CHAT(应用对话), INVITE(邀请), REGISTER(注册), CONSUME(消费)',
  `relatedId` bigint DEFAULT NULL COMMENT '关联对象id（如应用id、对话id等）',
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `isDelete` tinyint NOT NULL DEFAULT '0' COMMENT '是否删除',
  PRIMARY KEY (`id`),
  KEY `idx_userId` (`userId`),
  KEY `idx_changeType` (`changeType`),
  KEY `idx_createTime` (`createTime`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分记录表';
