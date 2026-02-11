<script setup lang="ts">
import { computed } from 'vue'
import { LinkOutlined, PlusOutlined, CloseOutlined } from '@ant-design/icons-vue'

const props = defineProps<{
  rule: API.RuleVO
  loading?: boolean
}>()

const emit = defineEmits<{
  select: []
  unselect: []
}>()

// 生成图标背景渐变色（基于名称哈希）
const iconGradient = computed(() => {
  const name = props.rule.name || ''
  let hash = 0
  for (let i = 0; i < name.length; i++) {
    hash = name.charCodeAt(i) + ((hash << 5) - hash)
  }
  
  // 使用紫色系渐变
  const gradients = [
    'linear-gradient(135deg, #8B5CF6 0%, #7C3AED 100%)',
    'linear-gradient(135deg, #A855F7 0%, #8B5CF6 100%)',
    'linear-gradient(135deg, #7C3AED 0%, #6366F1 100%)',
    'linear-gradient(135deg, #9333EA 0%, #7C3AED 100%)',
    'linear-gradient(135deg, #A78BFA 0%, #8B5CF6 100%)',
    'linear-gradient(135deg, #C084FC 0%, #A855F7 100%)',
  ]
  
  return gradients[Math.abs(hash) % gradients.length]
})

// 获取图标显示的首字母
const iconLetter = computed(() => {
  return props.rule.iconLetter || (props.rule.name?.charAt(0)?.toUpperCase() || 'R')
})

// 链接地址
const linkUrl = computed(() => {
  return props.rule.url || ''
})

// 是否有链接
const hasLink = computed(() => {
  return !!linkUrl.value
})

// 是否已选择
const isSelected = computed(() => props.rule.selected)

// 处理链接点击
const handleLinkClick = () => {
  if (hasLink.value) {
    window.open(linkUrl.value, '_blank')
  }
}

// 处理选择/取消选择
const handleToggle = () => {
  if (isSelected.value) {
    emit('unselect')
  } else {
    emit('select')
  }
}
</script>

<template>
  <div class="rule-card" :class="{ 'is-selected': isSelected }">
    <!-- 第一列：图标 -->
    <div class="rule-icon" :style="{ background: iconGradient }">
      <span class="icon-letter">{{ iconLetter }}</span>
    </div>

    <!-- 第二列：名称和描述 -->
    <div class="rule-content">
      <h4 class="rule-name">{{ rule.name }}</h4>
      <p class="rule-desc">{{ rule.description || '暂无描述' }}</p>
      <div v-if="rule.category || rule.tags" class="rule-meta">
        <span v-if="rule.category" class="meta-item meta-category">
          {{ rule.category }}
        </span>
      </div>
    </div>

    <!-- 第三列：链接 -->
    <div class="rule-link">
      <button 
        v-if="hasLink"
        class="link-btn" 
        title="查看链接" 
        @click="handleLinkClick"
      >
        <LinkOutlined />
      </button>
    </div>

    <!-- 第四列：选择按钮 -->
    <div class="rule-action">
      <button
        v-if="!isSelected"
        class="btn btn-select"
        :class="{ loading: loading }"
        :disabled="loading"
        @click="handleToggle"
      >
        <PlusOutlined />
        <span>选择</span>
      </button>
      <button
        v-else
        class="btn btn-unselect"
        :class="{ loading: loading }"
        :disabled="loading"
        @click="handleToggle"
      >
        <CloseOutlined />
        <span>取消选择</span>
      </button>
    </div>
  </div>
</template>

<style scoped>
/* ===== 卡片容器 ===== */
.rule-card {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px;
  background: #FFFFFF;
  border: 1px solid #E4E4E7;
  border-radius: 10px;
  transition: all 0.2s ease;
}

.rule-card:hover {
  border-color: rgba(139, 92, 246, 0.4);
  box-shadow: 0 2px 8px rgba(139, 92, 246, 0.08);
  background: #FAFAFA;
}

.rule-card.is-selected {
  border-color: rgba(139, 92, 246, 0.5);
  box-shadow: 0 1px 4px rgba(139, 92, 246, 0.1);
}

/* ===== 第一列：图标 ===== */
.rule-icon {
  flex-shrink: 0;
  width: 44px;
  height: 44px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.15);
  margin-top: 2px;
}

.icon-letter {
  font-size: 18px;
  font-weight: 700;
  color: #FFFFFF;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.2);
}

/* ===== 第二列：内容 ===== */
.rule-content {
  flex: 1;
  min-width: 0;
}

.rule-name {
  font-size: 14px;
  font-weight: 600;
  color: #18181B;
  margin: 0 0 3px 0;
  line-height: 1.3;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rule-desc {
  font-size: 12px;
  color: #71717A;
  margin: 0;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.rule-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
}

.meta-item {
  font-size: 11px;
  color: #A1A1AA;
}

.meta-category {
  padding: 2px 6px;
  background: rgba(139, 92, 246, 0.1);
  color: #8B5CF6;
  border-radius: 4px;
}

/* ===== 第三列：链接 ===== */
.rule-link {
  flex-shrink: 0;
  margin-top: 2px;
  width: 32px;
}

.link-btn {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #F4F4F5;
  border: 1px solid #E4E4E7;
  border-radius: 6px;
  color: #71717A;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.link-btn:hover {
  border-color: #8B5CF6;
  color: #8B5CF6;
  background: rgba(139, 92, 246, 0.08);
}

/* ===== 第四列：操作按钮 ===== */
.rule-action {
  flex-shrink: 0;
  margin-top: 2px;
}

.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 6px 12px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  border: none;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.btn-select {
  background: linear-gradient(135deg, #8B5CF6 0%, #7C3AED 100%);
  color: #FFFFFF;
}

.btn-select:hover:not(:disabled) {
  filter: brightness(1.1);
  box-shadow: 0 2px 8px rgba(139, 92, 246, 0.25);
  transform: translateY(-0.5px);
}

.btn-select:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-unselect {
  background: transparent;
  color: #EF4444;
  border: 1px solid #EF4444;
}

.btn-unselect:hover:not(:disabled) {
  background: rgba(239, 68, 68, 0.08);
}

.btn-unselect:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn.loading {
  opacity: 0.7;
}

/* ===== 响应式调整 ===== */
@media (max-width: 600px) {
  .rule-card {
    flex-wrap: wrap;
    gap: 12px;
  }
  
  .rule-content {
    flex: 1 1 100%;
    max-width: none;
    order: 2;
  }
  
  .rule-icon {
    order: 1;
  }
  
  .rule-link {
    order: 3;
    margin-left: auto;
  }
  
  .rule-action {
    order: 4;
  }
}
</style>
