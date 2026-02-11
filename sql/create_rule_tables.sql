# Rule 功能数据库表
# @author <a href="https://github.com/GolderBrother">James</a>

-- 使用数据库
use yu_ai_code_mother;

-- 用户 Rule 启用表
create table if not exists user_rule_enable
(
    id                  bigint auto_increment comment 'id' primary key,
    user_id             bigint                                 not null comment '用户ID',
    rule_name           varchar(200)                           not null comment 'Rule 名称（唯一标识）',
    rule_description    varchar(2000)                          null comment 'Rule 描述',
    rule_content        longtext                               null comment 'Rule 内容',
    rule_category       varchar(100)                           null comment 'Rule 分类',
    rule_tags           varchar(500)                           null comment 'Rule 标签（逗号分隔）',
    source_type         varchar(30)  default 'SYSTEM'          not null comment '来源类型 SYSTEM/CUSTOM',
    enabled             tinyint      default 1                 not null comment '是否启用 0-禁用 1-启用',
    create_time         datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    update_time         datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_delete           tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_user_id_rule_name (user_id, rule_name, is_delete),
    INDEX idx_user_id (user_id),
    INDEX idx_rule_name (rule_name),
    INDEX idx_enabled (enabled),
    INDEX idx_source_type (source_type),
    INDEX idx_rule_category (rule_category)
) comment '用户 Rule 启用表' collate = utf8mb4_unicode_ci;
