-- 初始化用户数据
-- @author <a href="https://github.com/GolderBrother">James</a>
-- @from <a href="https://codefather.cn">编程导航学习圈</a>

-- 使用数据库
use yu_ai_code_mother;

-- 插入管理员用户（密码：admin123，使用MD5 + salt 加密）
-- MD5('admin123yupi') = 0192023a7bbd73250516f069df18b050
INSERT INTO user (userAccount, userPassword, userName, userAvatar, userProfile, userRole) VALUES 
('admin', '0192023a7bbd73250516f069df18b050', '系统管理员', 'https://gw.alipayobjects.com/zos/antfincdn/XAosXuNZyF/BiazfanxmamNRoxxVxka.png', '系统管理员账号', 'admin'),
('user1', '0192023a7bbd73250516f069df18b050', '测试用户1', NULL, '普通测试用户', 'user'),
('user2', '0192023a7bbd73250516f069df18b050', '测试用户2', NULL, '普通测试用户', 'user');

-- 插入示例应用数据
INSERT INTO app (appName, cover, initPrompt, codeGenType, priority, userId) VALUES 
('代码助手', 'https://gw.alipayobjects.com/zos/antfincdn/XAosXuNZyF/BiazfanxmamNRoxxVxka.png', '你是一个专业的代码助手，可以帮助用户编写各种编程语言的代码。', 'CODE_ASSISTANT', 99, 1),
('文档生成', 'https://gw.alipayobjects.com/zos/antfincdn/XAosXuNZyF/BiazfanxmamNRoxxVxka.png', '帮助用户生成各种技术文档和API文档。', 'DOC_GENERATOR', 80, 1),
('SQL优化', 'https://gw.alipayobjects.com/zos/antfincdn/XAosXuNZyF/BiazfanxmamNRoxxVxka.png', '提供SQL查询优化建议和性能分析。', 'SQL_OPTIMIZER', 70, 2);

-- 输出成功信息
SELECT '✅ 数据初始化完成！' as message;
SELECT '管理员账号: admin / admin123' as login_info;
SELECT '普通用户: user1 / admin123' as user_info;