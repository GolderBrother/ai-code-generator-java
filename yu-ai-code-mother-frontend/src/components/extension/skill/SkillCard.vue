<script setup lang="ts">
import { computed } from 'vue'
import { GithubOutlined, PlusOutlined, CloseOutlined } from '@ant-design/icons-vue'

const props = defineProps<{
  skill: API.SkillVO
  loading?: boolean
}>()

const emit = defineEmits<{
  select: []
  unselect: []
}>()

// 生成图标背景渐变色（基于名称哈希）
const iconGradient = computed(() => {
  const name = props.skill.name || ''
  let hash = 0
  for (let i = 0; i < name.length; i++) {
    hash = name.charCodeAt(i) + ((hash << 5) - hash)
  }
  
  // 使用紫色系渐变
  const gradients = [
    'linear-gradient(135deg, #A855F7 0%, #7C3AED 100%)',
    'linear-gradient(135deg, #8B5CF6 0%, #6366F1 100%)',
    'linear-gradient(135deg, #9333EA 0%, #4F46E5 100%)',
    'linear-gradient(135deg, #C084FC 0%, #A855F7 100%)',
    'linear-gradient(135deg, #7C3AED 0%, #5B21B6 100%)',
    'linear-gradient(135deg, #A78BFA 0%, #8B5CF6 100%)',
  ]
  
  return gradients[Math.abs(hash) % gradients.length]
})

// 获取图标显示的首字母
const iconLetter = computed(() => {
  return props.skill.iconLetter || (props.skill.name?.charAt(0)?.toUpperCase() || 'S')
})

// GitHub 链接
const githubUrl = computed(() => {
  if (props.skill.url) {
    return props.skill.url
  }
  // 默认构建 GitHub 链接
  return `https://github.com/anthropics/skills/tree/main/skills/${props.skill.name}`
})

// 是否已选择
const isSelected = computed(() => props.skill.selected)

// 处理链接点击
const handleLinkClick = () => {
  window.open(githubUrl.value, '_blank')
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
  <div class="skill-card" :class="{ 'is-selected': isSelected }">
    <!-- 第一列：图标 -->
    <div class="skill-icon" :style="{ background: iconGradient }">
      <span class="icon-letter">{{ iconLetter }}</span>
    </div>

    <!-- 第二列：名称和描述 -->
    <div class="skill-content">
      <h4 class="skill-name">{{ skill.name }}</h4>
      <p class="skill-desc">{{ skill.description || '暂无描述' }}</p>
      <div v-if="skill.author || skill.downloads" class="skill-meta">
        <span v-if="skill.author" class="meta-item">
          创建者: {{ skill.author }}
        </span>
        <span v-if="skill.downloads" class="meta-item">
          下载量: {{ skill.downloads }}
        </span>
      </div>
    </div>

    <!-- 第三列：GitHub 链接 -->
    <div class="skill-link">
      <button class="link-btn" title="查看 GitHub" @click="handleLinkClick">
        <GithubOutlined />
      </button>
    </div>

    <!-- 第四列：选择按钮 -->
    <div class="skill-action">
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
.skill-card {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px;
  background: #FFFFFF;
  border: 1px solid #E4E4E7;
  border-radius: 10px;
  transition: all 0.2s ease;
}

.skill-card:hover {
  border-color: rgba(99, 102, 241, 0.4);
  box-shadow: 0 2px 8px rgba(99, 102, 241, 0.08);
  background: #FAFAFA;
}

.skill-card.is-selected {
  border-color: rgba(99, 102, 241, 0.5);
  box-shadow: 0 1px 4px rgba(99, 102, 241, 0.1);
}

/* ===== 第一列：图标 ===== */
.skill-icon {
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
.skill-content {
  flex: 1;
  min-width: 0;
}

.skill-name {
  font-size: 14px;
  font-weight: 600;
  color: #18181B;
  margin: 0 0 3px 0;
  line-height: 1.3;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.skill-desc {
  font-size: 12px;
  color: #71717A;
  margin: 0;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.skill-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
}

.meta-item {
  font-size: 11px;
  color: #A1A1AA;
}

/* ===== 第三列：链接 ===== */
.skill-link {
  flex-shrink: 0;
  margin-top: 2px;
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
  border-color: #6366F1;
  color: #6366F1;
  background: rgba(99, 102, 241, 0.08);
}

/* ===== 第四列：操作按钮 ===== */
.skill-action {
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
  background: linear-gradient(135deg, #6366F1 0%, #4F46E5 100%);
  color: #FFFFFF;
}

.btn-select:hover:not(:disabled) {
  filter: brightness(1.1);
  box-shadow: 0 2px 8px rgba(99, 102, 241, 0.25);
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
  .skill-card {
    flex-wrap: wrap;
    gap: 12px;
  }
  
  .skill-content {
    flex: 1 1 100%;
    max-width: none;
    order: 2;
  }
  
  .skill-icon {
    order: 1;
  }
  
  .skill-link {
    order: 3;
    margin-left: auto;
  }
  
  .skill-action {
    order: 4;
  }
}
</style>
