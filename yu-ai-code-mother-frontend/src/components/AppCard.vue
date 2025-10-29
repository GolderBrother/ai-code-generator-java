<template>
  <div class="app-card" :class="{ 'app-card--featured': featured }" @click="handleCardClick">
    <!-- 操作按钮 -->
    <div class="app-actions" v-if="!featured" @click.stop>
      <a-dropdown :trigger="['hover']" placement="bottomRight">
        <a-button type="text" class="action-trigger">
          <template #icon>
            <DownOutlined />
          </template>
        </a-button>
        <template #overlay>
          <a-menu @click="handleMenuClick">
            <a-menu-item key="edit">
              <EditOutlined />
              编辑
            </a-menu-item>
            <a-menu-item key="preview" :disabled="!app.deployKey">
              <a-tooltip
                :title="!app.deployKey ? '该应用暂未部署，可前往部署' : ''"
                placement="left"
              >
                <div>
                  <EyeOutlined />
                  预览
                </div>
              </a-tooltip>
            </a-menu-item>
            <a-menu-item key="delete" class="delete-item">
              <DeleteOutlined />
              删除
            </a-menu-item>
          </a-menu>
        </template>
      </a-dropdown>
    </div>

    <div class="app-preview">
      <img v-if="app.cover" :src="app.cover" :alt="app.appName" />
      <div v-else class="app-placeholder">
        <span>🤖</span>
      </div>
      <div class="app-overlay">
        <a-space>
          <a-button type="primary" @click.stop="handleViewChat">查看对话</a-button>
          <a-button v-if="app.deployKey" type="default" @click.stop="handleViewWork"
            >查看作品</a-button
          >
        </a-space>
      </div>
    </div>
    <div class="app-info">
      <div class="app-info-left">
        <a-avatar :src="app.user?.userAvatar" :size="40">
          {{ app.user?.userName?.charAt(0) || 'U' }}
        </a-avatar>
      </div>
      <div class="app-info-right">
        <h3 class="app-title">{{ app.appName || '未命名应用' }}</h3>
        <p class="app-author">
          {{ app.user?.userName || (featured ? '官方' : '未知用户') }}
        </p>
        <div class="app-meta">
          <a-tag v-if="app.deployedTime" color="blue">当前线上</a-tag>
          <a-tag v-if="app.deployedTime" color="green" style="margin-left: 6px">稳定版</a-tag>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { DownOutlined, EditOutlined, EyeOutlined, DeleteOutlined } from '@ant-design/icons-vue'
import { useAppCard } from '@/composables/useAppCard'

interface Props {
  app: API.AppVO
  featured?: boolean
}

interface Emits {
  (e: 'view-chat', appId: string | number | undefined): void
  (e: 'view-work', app: API.AppVO): void
  (e: 'edit', app: API.AppVO): void
  (e: 'preview', app: API.AppVO): void
  (e: 'deploy', app: API.AppVO): void
  (e: 'delete', app: API.AppVO): void
}

const props = withDefaults(defineProps<Props>(), {
  featured: false,
})

const emit = defineEmits<Emits>()

const { handleAppClick, viewChat, viewWork } = useAppCard()

const handleCardClick = () => {
  handleAppClick(props.app)
}

const handleViewChat = () => {
  emit('view-chat', props.app.id)
}

const handleViewWork = () => {
  emit('view-work', props.app)
}

const handleMenuClick = ({ key }: { key: string }) => {
  switch (key) {
    case 'edit':
      emit('edit', props.app)
      break
    case 'preview':
      if (props.app.deployKey) {
        emit('preview', props.app)
      } else {
        emit('deploy', props.app)
      }
      break
    case 'delete':
      emit('delete', props.app)
      break
  }
}
</script>

<style scoped>
.app-card {
  background: rgba(255, 255, 255, 0.95);
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.2);
  transition:
    transform 0.3s,
    box-shadow 0.3s;
  cursor: pointer;
  position: relative;
}

.app-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 15px 50px rgba(0, 0, 0, 0.25);
}

/* 操作按钮样式 */
.app-actions {
  position: absolute;
  top: 12px;
  right: 12px;
  z-index: 10;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.app-card:hover .app-actions {
  opacity: 1;
}

.action-trigger {
  background: rgba(255, 255, 255, 0.9);
  border: none;
  border-radius: 6px;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  transition: all 0.3s ease;
}

.action-trigger:hover {
  background: rgba(255, 255, 255, 1);
  transform: scale(1.1);
}

/* 删除菜单项样式 */
:deep(.delete-item) {
  color: #ff4d4f !important;
}

:deep(.delete-item:hover) {
  background-color: #fff2f0 !important;
}

.app-preview {
  height: 180px;
  background: #f5f5f5;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  position: relative;
}

.app-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.app-placeholder {
  font-size: 48px;
  color: #d9d9d9;
}

.app-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s;
}

.app-card:hover .app-overlay {
  opacity: 1;
}

.app-info {
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.app-info-left {
  flex-shrink: 0;
}

.app-info-right {
  flex: 1;
  min-width: 0;
}

.app-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 4px;
  color: #1a1a1a;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.app-author {
  font-size: 14px;
  color: #666;
  margin: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 暗色主题样式 */
:global(.theme-dark) .app-card {
  background: rgba(30, 41, 59, 0.95);
  border-color: #334155;
}

:global(.theme-dark) .app-card:hover {
  border-color: #60a5fa;
  box-shadow: 0 8px 24px rgba(96, 165, 250, 0.2);
}

:global(.theme-dark) .app-title {
  color: #f1f5f9;
}

:global(.theme-dark) .app-author {
  color: #94a3b8;
}

:global(.theme-dark) .app-placeholder {
  color: #475569;
}

:global(.theme-dark) .app-overlay {
  background: rgba(0, 0, 0, 0.7);
}
</style>
