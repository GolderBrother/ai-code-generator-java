#!/bin/bash

echo "🔍 验证服务状态..."
echo ""

# 检查后端服务
echo "1️⃣ 检查后端服务 (http://localhost:8123/api)"
BACKEND_STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8123/api/actuator/health)
if [ "$BACKEND_STATUS" = "200" ]; then
    echo "   ✅ 后端服务正常运行"
    
    # 获取详细状态
    HEALTH=$(curl -s http://localhost:8123/api/actuator/health)
    echo "   📊 服务状态："
    echo "      - MySQL: $(echo $HEALTH | grep -o '"db":{"status":"[^"]*"' | cut -d'"' -f6)"
    echo "      - Redis: $(echo $HEALTH | grep -o '"redis":{"status":"[^"]*"' | cut -d'"' -f6)"
    echo "      - Mail: $(echo $HEALTH | grep -o '"mail":{"status":"[^"]*"' | cut -d'"' -f6)"
else
    echo "   ❌ 后端服务未运行 (HTTP $BACKEND_STATUS)"
    echo "   💡 请运行: ./start-backend.sh"
fi

echo ""

# 检查前端服务
echo "2️⃣ 检查前端服务 (http://localhost:5173)"
FRONTEND_STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:5173)
if [ "$FRONTEND_STATUS" = "200" ]; then
    echo "   ✅ 前端服务正常运行"
else
    echo "   ❌ 前端服务未运行 (HTTP $FRONTEND_STATUS)"
    echo "   💡 请运行: cd yu-ai-code-mother-frontend && npm run dev"
fi

echo ""

# 检查数据库表
echo "3️⃣ 检查数据库表"
TABLES=$(mysql -u root -p123456 -e "USE yu_ai_code_mother; SHOW TABLES;" 2>/dev/null | grep -v "Tables_in" | wc -l)
if [ $TABLES -ge 8 ]; then
    echo "   ✅ 数据库表完整 ($TABLES 个表)"
    echo "   📋 积分相关表："
    mysql -u root -p123456 -e "USE yu_ai_code_mother; SHOW TABLES;" 2>/dev/null | grep -E "(user_points|sign_in_record|invite_record)" | sed 's/^/      - /'
else
    echo "   ⚠️  数据库表不完整 (只有 $TABLES 个表)"
    echo "   💡 请执行: mysql -u root -p123456 yu_ai_code_mother < sql/add_points_system_tables_fixed.sql"
fi

echo ""

# 检查 API 文档
echo "4️⃣ 检查 API 文档 (http://localhost:8123/api/doc.html)"
DOC_STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8123/api/doc.html)
if [ "$DOC_STATUS" = "200" ]; then
    echo "   ✅ API 文档可访问"
else
    echo "   ❌ API 文档不可访问 (HTTP $DOC_STATUS)"
fi

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""

# 总结
if [ "$BACKEND_STATUS" = "200" ] && [ "$FRONTEND_STATUS" = "200" ] && [ $TABLES -ge 8 ]; then
    echo "🎉 所有服务运行正常！"
    echo ""
    echo "📱 访问地址："
    echo "   - 前端首页: http://localhost:5173"
    echo "   - 签到页面: http://localhost:5173/points/sign-in"
    echo "   - 邀请页面: http://localhost:5173/points/invite"
    echo "   - 积分明细: http://localhost:5173/points/detail"
    echo "   - API文档: http://localhost:8123/api/doc.html"
else
    echo "⚠️  部分服务未运行，请检查上述提示"
fi

echo ""
