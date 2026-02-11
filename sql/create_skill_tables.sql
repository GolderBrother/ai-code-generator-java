# Skill 功能数据库表
# @author <a href="https://github.com/GolderBrother">James</a>

-- 使用数据库
use yu_ai_code_mother;

-- 用户 Skill 启用表
create table if not exists user_skill_enable
(
    id                  bigint auto_increment comment 'id' primary key,
    user_id             bigint                                 not null comment '用户ID',
    skill_name          varchar(200)                           not null comment 'Skill 名称（唯一标识）',
    skill_description   varchar(2000)                          null comment 'Skill 描述',
    skill_url           varchar(500)                           null comment 'Skill 来源 URL（GitHub 链接或自定义链接）',
    skill_content       longtext                               null comment 'Skill 内容（SKILL.md 的完整内容）',
    source_type         varchar(30)  default 'GITHUB'          not null comment '来源类型 GITHUB/CUSTOM',
    enabled             tinyint      default 1                 not null comment '是否启用 0-禁用 1-启用',
    create_time         datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    update_time         datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_delete           tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_user_id_skill_name (user_id, skill_name, is_delete),
    INDEX idx_user_id (user_id),
    INDEX idx_skill_name (skill_name),
    INDEX idx_enabled (enabled),
    INDEX idx_source_type (source_type)
) comment '用户 Skill 启用表' collate = utf8mb4_unicode_ci;
