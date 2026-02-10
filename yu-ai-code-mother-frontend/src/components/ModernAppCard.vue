<script setup lang="ts">
import { computed } from 'vue'
import {
  EyeOutlined,
  EditOutlined,
  DeleteOutlined,
  RocketOutlined,
  MessageOutlined,
  CodeOutlined,
  Html5Outlined,
  FileOutlined
} from '@ant-design/icons-vue'

interface AppVO {
  id: string | number
  appName?: string
  appDesc?: string
  appType?: string
  codeGenType?: string
  coverImage?: string
  deployKey?: string
  createTime?: string
  updateTime?: string
}

const props = defineProps<{
  app: AppVO
  featured?: boolean
}>()

const emit = defineEmits<{
  'view-chat': [app: AppVO]
  'view-work': [app: AppVO]
  'edit': [app: AppVO]
  'preview': [app: AppVO]
  'deploy': [app: AppVO]
  'delete': [app: AppVO]
}>()

const appTypeConfig: Record<string, { icon: any; label: string; color: string }> = {
  'HTML': { icon: Html5Outlined, label: 'HTML', color: '#e34c26' },
  'VUE_PROJECT': { icon: CodeOutlined, label: 'Vue', color: '#42b883' },
  'MULTI_FILE': { icon: FileOutlined, label: '多文件', color: '#6366f1' },
}

const typeInfo = computed(() => {
  const type = props.app.codeGenType || props.app.appType || 'HTML'
  return appTypeConfig[type] || appTypeConfig['HTML']
})

const formattedDate = computed(() => {
  if (!props.app.createTime) return ''
  const date = new Date(props.app.createTime)
  return date.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'short',
    day: 'numeric'
  })
})

// 默认封面的 SVG 数据 URI
const DEFAULT_COVER_SVG = 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iNDAwIiBoZWlnaHQ9IjMwMCIgeG1sbnM9Imh0dHA6Ly93d3cudzMub3JnLzIwMDAvc3ZnIj48cmVjdCB3aWR0aD0iNDAwIiBoZWlnaHQ9IjMwMCIgZmlsbD0iI2VlZWUiLz48dGV4dCB4PSI1MCUiIHk9IjUwJSIgZm9udC1zaXplPSIxOCIgdGV4dC1hbmNob3I9Im1pZGRsZSIgZHk9Ii4zZW0iIGZpbGw9IiM5OTkiIGZvbnQtZmFtaWx5PSJBcmlhbCxzYW5zLXNlcmlmIj5ObyBJbWFnZTwvdGV4dD48L3N2Zz4='

const coverImageUrl = computed(() => {
  if (props.app.coverImage) {
    return props.app.coverImage
  }
  return DEFAULT_COVER_SVG
})

const isDeployed = computed(() => !!props.app.deployKey)
</script>

<template>
  <div class="modern-app-card" :class="{ 'featured': featured }">
    <!-- Cover Image -->
    <div class="card-cover">
      <img 
        :src="coverImageUrl" 
        :alt="app.appName || '未命名应用'"
        class="cover-image"
      />
      <div class="cover-overlay">
        <div class="overlay-actions">
          <button 
            v-if="isDeployed"
            class="overlay-btn primary"
            @click="emit('preview', app)"
            title="预览应用"
          >
            <EyeOutlined />
          </button>
          <button 
            class="overlay-btn"
            @click="emit('view-chat', app)"
            title="查看对话"
          >
            <MessageOutlined />
          </button>
          <button 
            v-if="!featured"
            class="overlay-btn"
            @click="emit('edit', app)"
            title="编辑应用"
          >
            <EditOutlined />
          </button>
        </div>
      </div>
      
      <!-- Type Badge -->
      <div class="type-badge" :style="{ background: typeInfo.color }">
        <component :is="typeInfo.icon" />
        <span>{{ typeInfo.label }}</span>
      </div>
      
      <!-- Deployed Badge -->
      <div v-if="isDeployed" class="deployed-badge">
        <RocketOutlined />
        <span>已部署</span>
      </div>
    </div>

    <!-- Card Content -->
    <div class="card-content">
      <h3 class="app-name">{{ app.appName || '未命名应用' }}</h3>
      <p class="app-desc">{{ app.appDesc || '暂无描述' }}</p>
      
      <div class="card-meta">
        <span class="meta-date">{{ formattedDate }}</span>
        
        <!-- Action Buttons -->
        <div class="card-actions" v-if="!featured">
          <button 
            v-if="isDeployed"
            class="action-btn"
            @click="emit('preview', app)"
            title="预览"
          >
            <EyeOutlined />
          </button>
          <button 
            class="action-btn"
            @click="emit('view-chat', app)"
            title="对话"
          >
            <MessageOutlined />
          </button>
          <button 
            v-if="!isDeployed"
            class="action-btn deploy"
            @click="emit('deploy', app)"
            title="部署"
          >
            <RocketOutlined />
          </button>
          <button 
            class="action-btn delete"
            @click="emit('delete', app)"
            title="删除"
          >
            <DeleteOutlined />
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.modern-app-card {
  background: var(--bg-elevated);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-2xl);
  overflow: hidden;
  transition: box-shadow 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  contain: layout style;
}

.modern-app-card:hover {
  box-shadow: 
    0 8px 30px rgba(0, 0, 0, 0.12),
    0 0 0 1px rgba(99, 102, 241, 0.15);
}

.modern-app-card.featured {
  border-color: rgba(99, 102, 241, 0.2);
}

.modern-app-card.featured::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: linear-gradient(90deg, var(--primary-500), var(--secondary-400));
}

/* Cover */
.card-cover {
  position: relative;
  aspect-ratio: 16 / 10;
  overflow: hidden;
  background: var(--bg-tertiary);
}

.cover-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(
    to bottom,
    transparent 0%,
    transparent 50%,
    rgba(0, 0, 0, 0.6) 100%
  );
  opacity: 0;
  transition: opacity 0.3s ease;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  padding: var(--space-4);
  pointer-events: none;
  will-change: opacity;
}

.modern-app-card:hover .cover-overlay {
  opacity: 1;
  pointer-events: auto;
}

.overlay-actions {
  display: flex;
  gap: var(--space-2);
  transform: translateY(20px);
  transition: transform 0.3s ease;
}

.modern-app-card:hover .overlay-actions {
  transform: translateY(0);
}

.overlay-btn {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.9);
  border: none;
  border-radius: var(--radius-lg);
  color: var(--text-primary);
  cursor: pointer;
  transition: all 0.2s ease;
  backdrop-filter: blur(8px);
}

.overlay-btn:hover {
  background: white;
  transform: scale(1.1);
}

.overlay-btn.primary {
  background: var(--primary-500);
  color: white;
}

.overlay-btn.primary:hover {
  background: var(--primary-600);
}

/* Badges */
.type-badge {
  position: absolute;
  top: var(--space-3);
  left: var(--space-3);
  display: flex;
  align-items: center;
  gap: var(--space-1);
  padding: var(--space-1) var(--space-2);
  color: white;
  font-size: 0.75rem;
  font-weight: 600;
  border-radius: var(--radius-md);
  backdrop-filter: blur(8px);
}

.deployed-badge {
  position: absolute;
  top: var(--space-3);
  right: var(--space-3);
  display: flex;
  align-items: center;
  gap: var(--space-1);
  padding: var(--space-1) var(--space-2);
  background: rgba(34, 197, 94, 0.9);
  color: white;
  font-size: 0.75rem;
  font-weight: 600;
  border-radius: var(--radius-md);
  backdrop-filter: blur(8px);
}

/* Content */
.card-content {
  padding: var(--space-5);
  isolation: isolate;
}

.app-name {
  font-size: 1.125rem;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0 0 var(--space-2);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.app-desc {
  font-size: 0.875rem;
  color: var(--text-tertiary);
  margin: 0 0 var(--space-4);
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 2.625rem;
}

.card-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.meta-date {
  font-size: 0.8125rem;
  color: var(--text-muted);
}

.card-actions {
  display: flex;
  gap: var(--space-1);
}

.action-btn {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  border: none;
  border-radius: var(--radius-md);
  color: var(--text-tertiary);
  cursor: pointer;
  transition: all 0.2s ease;
}

.action-btn:hover {
  background: var(--bg-tertiary);
  color: var(--text-primary);
}

.action-btn.deploy:hover {
  background: rgba(99, 102, 241, 0.1);
  color: var(--primary-500);
}

.action-btn.delete:hover {
  background: rgba(239, 68, 68, 0.1);
  color: var(--error-500);
}

/* Responsive */
@media (max-width: 768px) {
  .card-content {
    padding: var(--space-4);
  }

  .app-name {
    font-size: 1rem;
  }

  .app-desc {
    font-size: 0.8125rem;
    -webkit-line-clamp: 1;
    min-height: auto;
  }
}
</style>
