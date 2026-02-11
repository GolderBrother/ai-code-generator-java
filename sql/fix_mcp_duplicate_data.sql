-- 修复 MCP Server 配置表中的重复数据问题
-- 本脚本用于清理重复的 (user_id, name, is_delete) 组合
-- 保留最新的记录（按 update_time 排序）

use yu_ai_code_mother;

-- 检查重复数据
SELECT user_id, name, is_delete, COUNT(*) as count
FROM mcp_server_config
GROUP BY user_id, name, is_delete
HAVING count > 1;

-- 删除重复数据：保留最新的记录，删除旧的记录
DELETE FROM mcp_server_config
WHERE id NOT IN (
    SELECT max_id FROM (
        SELECT MAX(id) as max_id
        FROM mcp_server_config
        GROUP BY user_id, name, is_delete
    ) as t
);

-- 验证修复后的结果
SELECT user_id, name, is_delete, COUNT(*) as count
FROM mcp_server_config
GROUP BY user_id, name, is_delete
HAVING count > 1;

-- 显示所有剩余的 MCP Server 配置
SELECT id, user_id, name, is_delete, create_time, update_time
FROM mcp_server_config
ORDER BY user_id, name, is_delete DESC;
