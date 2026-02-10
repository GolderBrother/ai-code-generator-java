<script setup lang="ts">
import { computed } from 'vue'
import {
  LoadingOutlined,
  ExclamationCircleOutlined,
  DeleteOutlined,
  EditOutlined,
  ToolOutlined
} from '@ant-design/icons-vue'

const props = defineProps<{
  server: API.McpServerVO
  connecting?: boolean
}>()

const emit = defineEmits<{
  'connect': []
  'disconnect': []
  'edit': []
  'delete': []
  'viewTools': []
}>()

const statusConfig = computed(() => {
  const status = props.server.connectionStatus
  switch (status) {
    case 'CONNECTED':
      return { dotClass: 'dot-connected', label: '已连接' }
    case 'CONNECTING':
      return { dotClass: 'dot-connecting', label: '连接中' }
    case 'FAILED':
      return { dotClass: 'dot-failed', label: '失败' }
    default:
      return { dotClass: 'dot-disconnected', label: '未连接' }
  }
})

const transportLabel = computed(() => {
  const type = props.server.transportType
  return type === 'STREAMABLE_HTTP' ? 'HTTP' : type
})

const isConnected = computed(() => props.server.connectionStatus === 'CONNECTED')
const isConnecting = computed(() => props.server.connectionStatus === 'CONNECTING' || props.connecting)
</script>

<template>
  <div class="mcp-card" :class="{ 'is-connected': isConnected }">
    <!-- 顶部：状态 + 类型标签 -->
    <div class="card-top">
      <div class="status-row">
        <span class="status-dot" :class="statusConfig.dotClass"></span>
        <span class="status-label">{{ statusConfig.label }}</span>
      </div>
      <span class="transport-tag">{{ transportLabel }}</span>
    </div>

    <!-- 主体信息 -->
    <div class="card-body">
      <h4 class="server-title">{{ server.name }}</h4>
      <p class="server-desc">{{ server.description || '暂无描述' }}</p>
      
      <!-- 错误提示 -->
      <div v-if="server.connectionError" class="error-tip">
        <ExclamationCircleOutlined />
        <span>{{ server.connectionError }}</span>
      </div>
    </div>

    <!-- 底部：统计 + 操作 -->
    <div class="card-bottom">
      <div class="stats-row">
        <span class="stat">
          <em>{{ server.toolCount || 0 }}</em>
          <small>工具</small>
        </span>
        <span class="stat">
          <em class="highlight">{{ server.enabledToolCount || 0 }}</em>
          <small>已启用</small>
        </span>
      </div>

      <div class="action-row">
        <!-- 主操作按钮 -->
        <button
          v-if="!isConnected"
          class="btn btn-primary"
          :class="{ loading: isConnecting }"
          :disabled="isConnecting"
          @click="emit('connect')"
        >
          <LoadingOutlined v-if="isConnecting" class="spin" />
          <span>{{ isConnecting ? '连接中' : '连接' }}</span>
        </button>
        <button v-else class="btn btn-ghost" @click="emit('disconnect')">断开</button>
        
        <!-- 查看工具 -->
        <button
          v-if="isConnected && (server.toolCount || 0) > 0"
          class="btn btn-tool"
          @click="emit('viewTools')"
        >
          <ToolOutlined />
        </button>

        <!-- 图标操作 -->
        <button class="icon-action" title="编辑" @click="emit('edit')">
          <EditOutlined />
        </button>
        <button class="icon-action icon-danger" title="删除" @click="emit('delete')">
          <DeleteOutlined />
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* ===== 卡片容器 ===== */
.mcp-card {
  background: linear-gradient(145deg, #ffffff, #f8f9fc);
  border: 1px solid #e4e4e7;
  border-radius: 12px;
  padding: 14px;
  transition: all 0.2s ease;
}

.mcp-card:hover {
  border-color: rgba(99, 102, 241, 0.3);
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.08);
}

.mcp-card.is-connected {
  border-color: rgba(16, 185, 129, 0.35);
  box-shadow: 0 2px 8px rgba(16, 185, 129, 0.08);
}

/* ===== 顶部状态行 ===== */
.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.status-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  flex-shrink: 0;
}

.dot-connected {
  background: #10b981;
  box-shadow: 0 0 6px rgba(16, 185, 129, 0.5);
}

.dot-connecting {
  background: #eab308;
  animation: pulse 1.5s ease-in-out infinite;
}

.dot-failed {
  background: #ef4444;
}

.dot-disconnected {
  background: #a1a1aa;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}

.status-label {
  font-size: 11px;
  font-weight: 500;
  color: #71717a;
}

.transport-tag {
  padding: 2px 6px;
  background: #f4f4f5;
  border: 1px solid #e4e4e7;
  border-radius: 4px;
  font-size: 10px;
  font-weight: 600;
  color: #71717a;
  letter-spacing: 0.3px;
}

/* ===== 主体内容 ===== */
.card-body {
  margin-bottom: 12px;
}

.server-title {
  font-size: 14px;
  font-weight: 600;
  color: #18181b;
  margin: 0 0 4px 0;
  line-height: 1.3;
}

.server-desc {
  font-size: 12px;
  color: #71717a;
  margin: 0;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.error-tip {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 8px;
  padding: 6px 8px;
  background: rgba(239, 68, 68, 0.08);
  border-radius: 6px;
  font-size: 11px;
  color: #dc2626;
}

/* ===== 底部统计与操作 ===== */
.card-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 10px;
  border-top: 1px solid #e4e4e7;
}

.stats-row {
  display: flex;
  gap: 16px;
}

.stat {
  display: flex;
  align-items: baseline;
  gap: 3px;
}

.stat em {
  font-style: normal;
  font-size: 15px;
  font-weight: 600;
  color: #52525b;
}

.stat em.highlight {
  color: #6366f1;
}

.stat small {
  font-size: 10px;
  color: #a1a1aa;
}

/* ===== 操作按钮 ===== */
.action-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 5px 10px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  border: none;
  cursor: pointer;
  transition: all 0.15s ease;
}

.btn-primary {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: #fff;
}

.btn-primary:hover:not(:disabled) {
  filter: brightness(1.1);
  box-shadow: 0 2px 8px rgba(99, 102, 241, 0.3);
}

.btn-primary:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-primary.loading {
  padding-left: 8px;
}

.btn-ghost {
  background: #f4f4f5;
  color: #71717a;
  border: 1px solid #e4e4e7;
}

.btn-ghost:hover {
  background: #e4e4e7;
  color: #52525b;
}

.btn-tool {
  padding: 5px 8px;
  background: rgba(99, 102, 241, 0.1);
  color: #6366f1;
  border: 1px solid rgba(99, 102, 241, 0.2);
}

.btn-tool:hover {
  background: rgba(99, 102, 241, 0.18);
}

/* 图标按钮 */
.icon-action {
  width: 26px;
  height: 26px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  border: none;
  border-radius: 5px;
  color: #a1a1aa;
  cursor: pointer;
  transition: all 0.15s ease;
  font-size: 13px;
}

.icon-action:hover {
  background: #f4f4f5;
  color: #71717a;
}

.icon-action.icon-danger:hover {
  background: rgba(239, 68, 68, 0.1);
  color: #ef4444;
}

/* 加载动画 */
.spin {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}
</style>
