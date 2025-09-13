-- 创建数据库
CREATE DATABASE IF NOT EXISTS yu_ai_code_mother DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE yu_ai_code_mother;

-- 用户表
CREATE TABLE IF NOT EXISTS user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '用户ID',
    user_account VARCHAR(256) NOT NULL COMMENT '用户账号',
    user_password VARCHAR(512) NOT NULL COMMENT '用户密码',
    user_name VARCHAR(256) COMMENT '用户昵称',
    user_avatar VARCHAR(1024) COMMENT '用户头像',
    user_profile VARCHAR(512) COMMENT '用户简介',
    user_role VARCHAR(256) NOT NULL DEFAULT 'user' COMMENT '用户角色：user/admin/ban',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除',
    UNIQUE KEY uk_user_account (user_account),
    INDEX idx_user_name (user_name)
) COMMENT = '用户表';

-- 代码生成器表
CREATE TABLE IF NOT EXISTS generator (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '生成器ID',
    name VARCHAR(128) NOT NULL COMMENT '生成器名称',
    description TEXT COMMENT '生成器描述',
    base_package VARCHAR(128) COMMENT '基础包名',
    version VARCHAR(32) COMMENT '版本号',
    author VARCHAR(128) COMMENT '作者',
    tags VARCHAR(1024) COMMENT '标签列表（JSON数组）',
    picture VARCHAR(256) COMMENT '生成器图片',
    file_config TEXT COMMENT '文件配置（JSON字符串）',
    model_config TEXT COMMENT '模型配置（JSON字符串）',
    dist_path VARCHAR(512) COMMENT '代码生成器产物路径',
    status INT NOT NULL DEFAULT 0 COMMENT '状态（0-默认, 1-上线, 2-下线）',
    user_id BIGINT NOT NULL COMMENT '创建用户ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除',
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_name (name)
) COMMENT = '代码生成器表';

-- 聊天历史表
CREATE TABLE IF NOT EXISTS chat_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '聊天记录ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    chat_id VARCHAR(128) NOT NULL COMMENT '聊天会话ID',
    model_id BIGINT COMMENT '使用的模型ID',
    message_role VARCHAR(32) NOT NULL COMMENT '消息角色（user/assistant/system）',
    message_content TEXT NOT NULL COMMENT '消息内容',
    message_tokens INT COMMENT '消息token数量',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_delete TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除',
    INDEX idx_user_id (user_id),
    INDEX idx_chat_id (chat_id),
    INDEX idx_create_time (create_time)
) COMMENT = '聊天历史表';

-- 插入默认管理员用户
INSERT INTO user (user_account, user_password, user_name, user_role) 
VALUES ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8ioctqWHQ0nDS0Qc3pC0UBPdPdTF2', '管理员', 'admin')
ON DUPLICATE KEY UPDATE user_name = VALUES(user_name);