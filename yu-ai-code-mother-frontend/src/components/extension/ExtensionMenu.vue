<script setup lang="ts">
import {
  ApiOutlined,
  BookOutlined,
  SettingOutlined,
  ThunderboltOutlined,
  RightOutlined
} from '@ant-design/icons-vue'

const emit = defineEmits<{
  'select': [type: 'mcp' | 'knowledge' | 'rules' | 'skills']
}>()

defineProps<{
  visible: boolean
}>()

const extensions = [
  {
    id: 'mcp' as const,
    name: 'MCP',
    description: '连接外部 MCP Server，扩展 AI 能力',
    icon: ApiOutlined,
    color: 'from-purple-500 to-violet-600',
    bgColor: 'bg-purple-500/10',
    borderColor: 'border-purple-500/30',
    available: true
  },
  {
    id: 'knowledge' as const,
    name: '知识库',
    description: '上传文档，构建专属知识库',
    icon: BookOutlined,
    color: 'from-blue-500 to-cyan-500',
    bgColor: 'bg-blue-500/10',
    borderColor: 'border-blue-500/30',
    available: false
  },
  {
    id: 'rules' as const,
    name: 'Rules',
    description: '自定义规则，约束生成行为',
    icon: SettingOutlined,
    color: 'from-cyan-500 to-teal-500',
    bgColor: 'bg-cyan-500/10',
    borderColor: 'border-cyan-500/30',
    available: false
  },
  {
    id: 'skills' as const,
    name: 'Skills',
    description: '预设技能包，快速复用能力',
    icon: ThunderboltOutlined,
    color: 'from-orange-500 to-amber-500',
    bgColor: 'bg-orange-500/10',
    borderColor: 'border-orange-500/30',
    available: false
  }
]

const handleSelect = (id: 'mcp' | 'knowledge' | 'rules' | 'skills') => {
  emit('select', id)
}
</script>

<template>
  <Transition name="menu-fade">
    <div v-if="visible" class="extension-menu">
      <div class="menu-header">
        <span class="menu-title">扩展能力</span>
        <span class="menu-subtitle">增强 AI 的工具和知识</span>
      </div>
      
      <div class="menu-list">
        <div
          v-for="ext in extensions"
          :key="ext.id"
          class="menu-item"
          :class="{ disabled: !ext.available }"
          @click="ext.available && handleSelect(ext.id)"
        >
          <div class="item-icon-wrapper" :class="ext.bgColor">
            <div class="item-icon" :class="`bg-gradient-to-br ${ext.color}`">
              <component :is="ext.icon" class="text-white" style="font-size: 18px;" />
            </div>
          </div>
          
          <div class="item-content">
            <div class="item-header">
              <span class="item-name">{{ ext.name }}</span>
              <span v-if="!ext.available" class="coming-soon">即将推出</span>
            </div>
            <span class="item-desc">{{ ext.description }}</span>
          </div>
          
          <RightOutlined 
            v-if="ext.available" 
            class="item-arrow" 
          />
        </div>
      </div>
      
      <div class="menu-footer">
        <span class="footer-hint">点击选择要配置的扩展</span>
      </div>
    </div>
  </Transition>
</template>

<style scoped>
.extension-menu {
  position: absolute;
  bottom: calc(100% + 8px);
  left: 0;
  width: 320px;
  background: rgba(20, 20, 25, 0.98);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 16px;
  box-shadow: 
    0 25px 50px -12px rgba(0, 0, 0, 0.8),
    0 0 0 1px rgba(255, 255, 255, 0.05),
    0 0 80px -20px rgba(139, 92, 246, 0.15);
  overflow: hidden;
  z-index: 100;
}

.menu-header {
  padding: 16px 16px 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.menu-title {
  display: block;
  font-size: 15px;
  font-weight: 600;
  color: #fafafa;
  margin-bottom: 2px;
}

.menu-subtitle {
  font-size: 12px;
  color: #71717a;
}

.menu-list {
  padding: 8px;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
  position: relative;
}

.menu-item:hover:not(.disabled) {
  background: rgba(255, 255, 255, 0.05);
}

.menu-item:hover:not(.disabled) .item-arrow {
  transform: translateX(3px);
  opacity: 1;
}

.menu-item.disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.item-icon-wrapper {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.item-icon {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.item-content {
  flex: 1;
  min-width: 0;
}

.item-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 2px;
}

.item-name {
  font-size: 14px;
  font-weight: 500;
  color: #fafafa;
}

.coming-soon {
  font-size: 10px;
  padding: 2px 6px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 4px;
  color: #71717a;
}

.item-desc {
  font-size: 12px;
  color: #71717a;
  line-height: 1.4;
}

.item-arrow {
  color: #71717a;
  opacity: 0;
  transition: all 0.2s ease;
  flex-shrink: 0;
  font-size: 12px;
}

.menu-footer {
  padding: 10px 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  background: rgba(0, 0, 0, 0.2);
}

.footer-hint {
  font-size: 11px;
  color: #52525b;
}

/* Transition */
.menu-fade-enter-active,
.menu-fade-leave-active {
  transition: all 0.2s ease;
}

.menu-fade-enter-from,
.menu-fade-leave-to {
  opacity: 0;
  transform: translateY(8px) scale(0.96);
}

/* Tailwind-like utility classes */
.bg-purple-500\/10 {
  background-color: rgba(168, 85, 247, 0.1);
}
.bg-blue-500\/10 {
  background-color: rgba(59, 130, 246, 0.1);
}
.bg-cyan-500\/10 {
  background-color: rgba(6, 182, 212, 0.1);
}
.bg-orange-500\/10 {
  background-color: rgba(249, 115, 22, 0.1);
}
.from-purple-500 {
  --tw-gradient-from: #a855f7;
}
.to-violet-600 {
  --tw-gradient-to: #7c3aed;
}
.from-blue-500 {
  --tw-gradient-from: #3b82f6;
}
.to-cyan-500 {
  --tw-gradient-to: #06b6d4;
}
.from-cyan-500 {
  --tw-gradient-from: #06b6d4;
}
.to-teal-500 {
  --tw-gradient-to: #14b8a6;
}
.from-orange-500 {
  --tw-gradient-from: #f97316;
}
.to-amber-500 {
  --tw-gradient-to: #f59e0b;
}
.bg-gradient-to-br {
  background-image: linear-gradient(to bottom right, var(--tw-gradient-from), var(--tw-gradient-to));
}
.text-white {
  color: white;
}
</style>
