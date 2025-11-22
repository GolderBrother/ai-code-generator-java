# 数据库初始化
# @author <a href="https://github.com/GolderBrother">James</a>
# @from <a href="https://codefather.cn">编程导航学习圈</a>

-- 创建库
create database if not exists yu_ai_code_mother;

-- 切换库
use yu_ai_code_mother;

-- 用户表
-- 以下是建表语句

-- 用户表
create table if not exists user
(
    id           bigint auto_increment comment 'id' primary key,
    userAccount  varchar(256)                           not null comment '账号',
    userPassword varchar(512)                           not null comment '密码',
    userName     varchar(256)                           null comment '用户昵称',
    userAvatar   varchar(1024)                          null comment '用户头像',
    userProfile  varchar(512)                           null comment '用户简介',
    userRole     varchar(256) default 'user'            not null comment '用户角色：user/admin',
    editTime     datetime     default CURRENT_TIMESTAMP not null comment '编辑时间',
    createTime   datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime   datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    points       int           default 0                not null comment '用户积分',
    inviteCode   varchar(32)                            null comment '邀请码',
    email        varchar(128)                           null comment '邮箱',
    isDelete     tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_userAccount (userAccount),
    INDEX idx_userName (userName)
) comment '用户' collate = utf8mb4_unicode_ci;

-- 应用表
create table app
(
    id           bigint auto_increment comment 'id' primary key,
    appName      varchar(256)                       null comment '应用名称',
    cover        varchar(512)                       null comment '应用封面',
    initPrompt   text                               null comment '应用初始化的 prompt',
    codeGenType  varchar(64)                        null comment '代码生成类型（枚举）',
    deployKey    varchar(64)                        null comment '部署标识',
    deployedTime datetime                           null comment '部署时间',
    priority     int      default 0                 not null comment '优先级',
    userId       bigint                             not null comment '创建用户id',
    editTime     datetime default CURRENT_TIMESTAMP not null comment '编辑时间',
    createTime   datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime   datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete     tinyint  default 0                 not null comment '是否删除',
    UNIQUE KEY uk_deployKey (deployKey), -- 确保部署标识唯一
    INDEX idx_appName (appName),         -- 提升基于应用名称的查询性能
    INDEX idx_userId (userId)            -- 提升基于用户 ID 的查询性能
) comment '应用' collate = utf8mb4_unicode_ci;

-- 对话历史表
create table chat_history
(
    id          bigint auto_increment comment 'id' primary key,
    message     text                               not null comment '消息',
    messageType varchar(32)                        not null comment 'user/ai',
    appId       bigint                             not null comment '应用id',
    userId      bigint                             not null comment '创建用户id',
    createTime  datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime  datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete    tinyint  default 0                 not null comment '是否删除',
    INDEX idx_appId (appId),                       -- 提升基于应用的查询性能
    INDEX idx_createTime (createTime),             -- 提升基于时间的查询性能
    INDEX idx_appId_createTime (appId, createTime) -- 游标查询核心索引
) comment '对话历史' collate = utf8mb4_unicode_ci;

-- 积分记录表
create table if not exists points_record
(
    id               bigint auto_increment comment 'id' primary key,
    userId           bigint                                 not null comment '用户id',
    points           int                                    not null comment '积分变动数量（正数为增加，负数为扣减）',
    balance          int          default 0                not null comment '变动后余额',
    type             varchar(64)                            null comment '积分类型（SIGN_IN:签到, REGISTER:注册, INVITE:邀请, GENERATE:生成应用, FIRST_GENERATE:首次生成, EXPIRE:过期）',
    status           varchar(32)  default 'ACTIVE'          not null comment '积分状态（ACTIVE:有效, EXPIRED:已过期, CONSUMED:已消费）',
    reason           varchar(512)                           null comment '变动原因描述',
    relatedId        bigint                                 null comment '关联对象id（如应用id、对话id等）',
    expireTime       datetime                               null comment '积分过期时间',
    remainingPoints  int          default 0                not null comment '剩余积分（用于FIFO消费追踪）',
    description      varchar(512)                           null comment '积分变更描述（兼容旧字段）',
    pointsChange     int                                    null comment '积分变更数量（兼容旧字段）',
    changeType       varchar(32)                            null comment '变更类型（兼容旧字段）',
    createTime       datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime       datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete         tinyint      default 0                 not null comment '是否删除',
    INDEX idx_userId (userId),
    INDEX idx_type (type),
    INDEX idx_status (status),
    INDEX idx_changeType (changeType),
    INDEX idx_createTime (createTime),
    INDEX idx_expireTime (expireTime)
) comment '积分记录表' collate = utf8mb4_unicode_ci;

-- 用户积分表
create table if not exists user_points
(
    id               bigint auto_increment comment 'id' primary key,
    userId           bigint                                 not null comment '用户ID',
    totalPoints      int          default 0                not null comment '累计获得积分',
    availablePoints  int          default 0                not null comment '当前可用积分',
    frozenPoints     int          default 0                not null comment '冻结积分（预留）',
    createTime       datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime       datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete         tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_userId (userId),
    INDEX idx_availablePoints (availablePoints)
) comment '用户积分表' collate = utf8mb4_unicode_ci;

-- 签到记录表
create table if not exists sign_in_record
(
    id              bigint auto_increment comment 'id' primary key,
    userId          bigint                                 not null comment '用户ID',
    signInDate      date                                   not null comment '签到日期',
    continuousDays  int          default 1                 not null comment '连续签到天数',
    pointsEarned    int          default 0                 not null comment '本次签到获得积分',
    createTime      datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    isDelete        tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_userId_signInDate (userId, signInDate),
    INDEX idx_userId (userId),
    INDEX idx_signInDate (signInDate)
) comment '签到记录表' collate = utf8mb4_unicode_ci;

-- 邀请记录表
create table if not exists invite_record
(
    id             bigint auto_increment comment 'id' primary key,
    inviterId      bigint                                 not null comment '邀请人ID',
    inviteeId      bigint                                 null comment '被邀请人ID',
    inviteCode     varchar(32)                            not null comment '邀请码',
    registerIp     varchar(128)                           null comment '注册IP',
    deviceId       varchar(128)                           null comment '设备ID',
    status         varchar(32)  default 'PENDING'         not null comment '状态（PENDING:待确认, REGISTERED:已注册, REWARDED:已奖励, REVOKED:已回收）',
    inviterPoints  int          default 0                 not null comment '邀请人获得积分',
    inviteePoints  int          default 0                 not null comment '被邀请人获得积分',
    createTime     datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    registerTime   datetime                               null comment '注册时间',
    rewardTime     datetime                               null comment '奖励发放时间',
    isDelete       tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_inviteCode (inviteCode),
    INDEX idx_inviterId (inviterId),
    INDEX idx_inviteeId (inviteeId),
    INDEX idx_status (status)
) comment '邀请记录表' collate = utf8mb4_unicode_ci;

-- 应用图片表
create table if not exists app_image
(
    id          bigint auto_increment comment 'id' primary key,
    app_id      bigint                             not null comment '应用id',
    user_id     bigint                             not null comment '用户id',
    image_name  varchar(256)                       not null comment '图片名称',
    image_path  varchar(512)                       not null comment '图片路径',
    image_url   varchar(512)                       not null comment '图片URL',
    image_size  bigint                             not null comment '图片大小（字节）',
    image_type  varchar(64)                        not null comment '图片类型',
    description text                               null comment '图片描述',
    create_time datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    update_time datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_delete   tinyint  default 0                 not null comment '是否删除',
    INDEX idx_app_id (app_id),
    INDEX idx_user_id (user_id),
    INDEX idx_create_time (create_time)
) comment '应用图片' collate = utf8mb4_unicode_ci;