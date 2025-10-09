-- 创建应用图片表
CREATE TABLE `app_image` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
    `app_id` bigint NOT NULL COMMENT '应用 id',
    `user_id` bigint NOT NULL COMMENT '用户 id',
    `image_name` varchar(256) NOT NULL COMMENT '图片名称',
    `image_path` varchar(512) NOT NULL COMMENT '图片路径',
    `image_url` varchar(512) NOT NULL COMMENT '图片URL',
    `image_size` bigint NOT NULL COMMENT '图片大小（字节）',
    `image_type` varchar(64) NOT NULL COMMENT '图片类型',
    `description` text COMMENT '图片描述',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` tinyint NOT NULL DEFAULT '0' COMMENT '是否删除',
    PRIMARY KEY (`id`),
    KEY `idx_app_id` (`app_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='应用图片';