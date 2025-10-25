#!/bin/bash

# 对话页面重构测试脚本

echo "========================================="
echo "对话页面重构测试"
echo "========================================="
echo ""

# 检查文件是否存在
echo "1. 检查重构文件..."
files=(
  "yu-ai-code-mother-frontend/src/pages/app/AppChatPage_new.vue"
  "yu-ai-code-mother-frontend/src/pages/app/README.md"
  "yu-ai-code-mother-frontend/src/pages/app/components/CodePreviewPanel.vue"
  "yu-ai-code-mother-frontend/src/pages/app/components/lovable/CodePanelLovable.vue"
  "yu-ai-code-mother-frontend/src/pages/app/composables/useChatMessages.ts"
  "yu-ai-code-mother-frontend/src/pages/app/composables/useCodeGeneration.ts"
  "yu-ai-code-mother-frontend/src/pages/app/composables/useAppInfo.ts"
  "yu-ai-code-mother-frontend/src/pages/app/composables/useAppDeployment.ts"
  "yu-ai-code-mother-frontend/src/pages/app/composables/useVersionManagement.ts"
  "yu-ai-code-mother-frontend/src/pages/app/utils/contentFilters.ts"
  "yu-ai-code-mother-frontend/src/pages/app/styles/AppChatPage.css"
)

all_exist=true
for file in "${files[@]}"; do
  if [ -f "$file" ]; then
    echo "✅ $file"
  else
    echo "❌ $file (不存在)"
    all_exist=false
  fi
done

echo ""

# 统计代码行数
echo "2. 统计代码行数..."
echo ""
echo "原始文件:"
wc -l yu-ai-code-mother-frontend/src/pages/app/AppChatPage.vue
echo ""
echo "重构后文件:"
wc -l yu-ai-code-mother-frontend/src/pages/app/AppChatPage_new.vue
echo ""
echo "Composables:"
wc -l yu-ai-code-mother-frontend/src/pages/app/composables/*.ts
echo ""
echo "Utils:"
wc -l yu-ai-code-mother-frontend/src/pages/app/utils/*.ts
echo ""
echo "Components:"
wc -l yu-ai-code-mother-frontend/src/pages/app/components/*.vue
wc -l yu-ai-code-mother-frontend/src/pages/app/components/lovable/*.vue
echo ""
echo "Styles:"
wc -l yu-ai-code-mother-frontend/src/pages/app/styles/*.css
echo ""

# 检查TypeScript语法
echo "3. 检查TypeScript语法..."
if command -v tsc &> /dev/null; then
  cd yu-ai-code-mother-frontend
  npx tsc --noEmit --skipLibCheck src/pages/app/composables/*.ts src/pages/app/utils/*.ts 2>&1 | head -20
  cd ..
else
  echo "⚠️  TypeScript未安装,跳过语法检查"
fi

echo ""
echo "========================================="
echo "测试完成!"
echo "========================================="
echo ""
echo "下一步操作:"
echo "1. 备份原文件: cp yu-ai-code-mother-frontend/src/pages/app/AppChatPage.vue yu-ai-code-mother-frontend/src/pages/app/AppChatPage_backup.vue"
echo "2. 替换文件: mv yu-ai-code-mother-frontend/src/pages/app/AppChatPage_new.vue yu-ai-code-mother-frontend/src/pages/app/AppChatPage.vue"
echo "3. 启动项目测试功能"
echo "4. 如有问题回滚: mv yu-ai-code-mother-frontend/src/pages/app/AppChatPage_backup.vue yu-ai-code-mother-frontend/src/pages/app/AppChatPage.vue"
echo ""
