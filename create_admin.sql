-- 创建admin管理员账户
-- 用户名: admin, 密码: admin123

USE yu_ai_code_mother;

INSERT INTO user (
    userAccount, 
    userPassword, 
    userName, 
    userRole,
    createTime,
    updateTime,
    editTime
) VALUES (
    'admin',
    '962a7c5b451eb703523f1d643f8e5cbb',  -- admin123 + yupi 的MD5哈希
    '管理员',
    'admin',
    NOW(),
    NOW(),
    NOW()
);

-- 查询确认admin账户创建成功
SELECT id, userAccount, userName, userRole, createTime 
FROM user 
WHERE userAccount = 'admin';