#!/bin/bash

# 测试邮箱注册功能

EMAIL="test$(date +%s)@qq.com"
echo "测试邮箱: $EMAIL"

# 1. 发送验证码
echo "1. 发送验证码..."
curl -s -X POST "http://localhost:8123/api/user/send-email-code" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$EMAIL\"}"
echo ""

# 2. 等待2秒
sleep 2

# 3. 从Redis获取验证码
echo "2. 从Redis获取验证码..."
CODE=$(redis-cli GET "email_code:$EMAIL" | tr -d '"')
echo "验证码: $CODE"

# 4. 注册
echo "3. 注册用户..."
RESULT=$(curl -s -X POST "http://localhost:8123/api/user/register" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$EMAIL\",\"emailCode\":\"$CODE\",\"userPassword\":\"12345678\",\"checkPassword\":\"12345678\"}")
echo "注册结果: $RESULT"

# 5. 检查是否成功
if echo "$RESULT" | grep -q '"code":0'; then
  echo "✅ 注册成功!"
else
  echo "❌ 注册失败!"
  echo "详细信息: $RESULT"
fi
