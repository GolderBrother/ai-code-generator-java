<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import {
  PlusOutlined,
  ReloadOutlined,
  ApiOutlined,
  CloseOutlined,
  SearchOutlined,
  LinkOutlined,
  CheckOutlined,
  CloseCircleOutlined
} from '@ant-design/icons-vue'
import { message, Modal } from 'ant-design-vue'
import { useMcpStore } from '@/stores/mcpStore'
import McpServerCard from './McpServerCard.vue'
import McpToolSelector from './McpToolSelector.vue'

const props = defineProps<{
  visible: boolean
}>()

const emit = defineEmits<{
  'update:visible': [value: boolean]
}>()

const mcpStore = useMcpStore()

// 视图状态
const activeTab = ref<'my-mcp' | 'select-mcp'>('select-mcp')
const toolSelectorVisible = ref(false)
const searchKeyword = ref('')
const addingTemplates = ref<Set<string>>(new Set())

// 初始化数据
onMounted(async () => {
  if (!mcpStore.servers.length) {
    await mcpStore.init()
  }
})

watch(() => props.visible, async (val) => {
  if (val) {
    // 打开时强制刷新，确保数据与后端同步
    await Promise.all([
      mcpStore.fetchServers(),
      mcpStore.fetchTemplates(),
    ])
  }
}, { immediate: false })

// 计算属性
const hasServers = computed(() => mcpStore.servers.length > 0)
const connectedCount = computed(() => mcpStore.connectedServerCount)

// 筛选已添加的模板（支持 templateKey 和 name 匹配）
const addedTemplateKeys = computed(() => {
  const addedKeys = new Set<string>()
  
  mcpStore.servers.forEach(server => {
    // 1. 如果 server 有 templateKey，直接添加
    if (server.templateKey) {
      addedKeys.add(server.templateKey)
    }
    
    // 2. 如果 server 没有 templateKey，尝试通过名称匹配模板
    // 这处理了后端返回的旧 MCP（templateKey 为 null）的情况
    if (!server.templateKey && server.name) {
      const serverName = server.name.toLowerCase()
      const template = mcpStore.templates.find(t => 
        t.name?.toLowerCase().includes(serverName) ||
        serverName.includes(t.templateKey?.toLowerCase() || '')
      )
      if (template?.templateKey) {
        addedKeys.add(template.templateKey)
      }
    }
  })
  
  return addedKeys
})

// 筛选的"我的 MCP"列表（支持搜索）
const filteredServers = computed(() => {
  if (!searchKeyword.value) return mcpStore.servers
  const keyword = searchKeyword.value.toLowerCase()
  return mcpStore.servers.filter(s =>
    s.name?.toLowerCase().includes(keyword) ||
    s.description?.toLowerCase().includes(keyword)
  )
})

// 筛选的模板列表
const filteredTemplates = computed(() => {
  if (!searchKeyword.value) return mcpStore.templates
  const keyword = searchKeyword.value.toLowerCase()
  return mcpStore.templates.filter(t =>
    t.name?.toLowerCase().includes(keyword) ||
    t.description?.toLowerCase().includes(keyword)
  )
})

// 刷新列表
const handleRefresh = async () => {
  await mcpStore.fetchServers()
  await mcpStore.fetchTemplates()
}

// 从模板添加 MCP
const handleAddFromTemplate = async (template: API.McpTemplateVO) => {
  if (!template.templateKey) return
  
  addingTemplates.value.add(template.templateKey)
  
  try {
    const addRequest: API.McpServerAddRequest = {
      name: template.name || '',
      description: template.description,
      transportType: template.transportType,
      templateKey: template.templateKey,
      stdio: template.stdio,
      http: template.http
    }
    
    const id = await mcpStore.addServer(addRequest)
    if (id) {
      message.success(`已添加 ${template.name}`)
    } else {
      // 处理"已存在"错误（50001）
      const errorMsg = mcpStore.error || '添加失败'
      if (errorMsg.includes('already exists')) {
        // MCP Server 已存在，由 addServer 中的 fetchServers 已刷新列表
        // 此时 addedTemplateKeys 会自动更新，按钮会显示为"已添加"
        message.info('此 MCP Server 已添加')
      } else {
        message.error(errorMsg)
      }
    }
  } finally {
    addingTemplates.value.delete(template.templateKey)
  }
}

// 取消选择（移除已添加的 MCP）
const handleCancelTemplate = (template: API.McpTemplateVO) => {
  // 支持 templateKey 匹配和名称匹配
  let server = mcpStore.servers.find(s => s.templateKey === template.templateKey)
  
  // 如果没有找到（templateKey 为 null），尝试通过名称匹配
  if (!server && template.name) {
    const templateName = template.name.toLowerCase()
    server = mcpStore.servers.find(s => 
      s.name?.toLowerCase().includes(templateName) ||
      templateName.includes(s.templateKey?.toLowerCase() || '')
    )
  }
  
  if (server?.id) {
    Modal.confirm({
      title: '确认取消',
      content: `确定要取消选择 "${template.name}" 吗？这将删除已添加的 MCP Server 配置。`,
      okText: '取消选择',
      okType: 'danger',
      cancelText: '保留',
      async onOk() {
        const success = await mcpStore.removeServer(server.id!)
        if (success) {
          message.success('已取消选择')
        } else {
          message.error(mcpStore.error || '取消失败')
        }
      }
    })
  }
}

// 删除 Server
const handleDelete = (server: API.McpServerVO) => {
  Modal.confirm({
    title: '确认删除',
    content: `确定要删除 MCP Server "${server.name}" 吗？此操作不可恢复。`,
    okText: '删除',
    okType: 'danger',
    cancelText: '取消',
    async onOk() {
      if (server.id) {
        const success = await mcpStore.removeServer(server.id)
        if (success) {
          message.success('删除成功')
        } else {
          message.error(mcpStore.error || '删除失败')
        }
      }
    }
  })
}

// 连接 Server
const handleConnect = async (server: API.McpServerVO) => {
  if (server.id) {
    const success = await mcpStore.connect(server.id)
    if (success) {
      message.success('连接成功')
    } else {
      message.error('连接失败')
    }
  }
}

// 断开 Server
const handleDisconnect = async (server: API.McpServerVO) => {
  if (server.id) {
    const success = await mcpStore.disconnect(server.id)
    if (success) {
      message.success('已断开连接')
    }
  }
}

// 查看工具
const handleViewTools = () => {
  toolSelectorVisible.value = true
}

// 工具选择变更
const handleToolsChange = (tools: API.McpToolVO[]) => {
  console.log('Enabled tools updated:', tools.length)
}

// 编辑 Server（预留）
const handleEdit = (server: API.McpServerVO) => {
  message.info('编辑功能开发中')
}

// 关闭抽屉
const handleClose = () => {
  emit('update:visible', false)
}

// 获取模板图标样式
const getTemplateIconStyle = (category?: string) => {
  const styles: Record<string, { bg: string; icon: string }> = {
    'file': { bg: 'rgba(59, 130, 246, 0.1)', icon: '#3b82f6' },
    'development': { bg: 'rgba(168, 85, 247, 0.1)', icon: '#a855f7' },
    'search': { bg: 'rgba(249, 115, 22, 0.1)', icon: '#f97316' },
    'database': { bg: 'rgba(34, 197, 94, 0.1)', icon: '#22c55e' },
    'web': { bg: 'rgba(236, 72, 153, 0.1)', icon: '#ec4899' },
    'ai': { bg: 'rgba(99, 102, 241, 0.1)', icon: '#6366f1' }
  }
  return styles[category || ''] || { bg: 'rgba(113, 113, 122, 0.1)', icon: '#71717a' }
}
</script>

<template>
  <a-drawer
    :open="visible"
    :width="560"
    placement="right"
    :closable="false"
    :mask-style="{ background: 'rgba(0, 0, 0, 0.6)' }"
    class="mcp-config-drawer"
    @close="handleClose"
  >
    <!-- Header -->
    <div class="drawer-header">
      <div class="header-left">
        <h3 class="drawer-title">{{ activeTab === 'select-mcp' ? '选择MCP' : '我的MCP' }}</h3>
        <span class="server-count">
          {{ connectedCount }} / {{ mcpStore.servers.length }} 已连接
        </span>
      </div>
      <div class="header-actions">
        <button class="icon-btn" title="刷新" @click="handleRefresh">
          <ReloadOutlined :class="{ spinning: mcpStore.loading.servers }" />
        </button>
        <button class="icon-btn" title="关闭" @click="handleClose">
          <CloseOutlined />
        </button>
      </div>
    </div>

    <!-- Search Bar - Only show in "select-mcp" tab -->
    <div v-if="activeTab === 'select-mcp'" class="search-bar">
      <SearchOutlined class="search-icon" />
      <input
        v-model="searchKeyword"
        type="text"
        placeholder="搜索MCP"
        class="search-input"
      />
      <button class="add-btn disabled-btn" disabled title="在下方选择要添加的MCP">选择</button>
    </div>

    <!-- Tabs -->
    <div class="drawer-tabs">
      <button
        class="tab-btn"
        :class="{ active: activeTab === 'select-mcp' }"
        @click="activeTab = 'select-mcp'"
      >
        选择 MCP
      </button>
      <button
        class="tab-btn"
        :class="{ active: activeTab === 'my-mcp' }"
        @click="activeTab = 'my-mcp'"
      >
        我的 MCP
        <span v-if="hasServers" class="tab-badge">{{ mcpStore.servers.length }}</span>
      </button>
    </div>

    <!-- Content -->
    <div class="drawer-content">
      <!-- Select MCP Tab -->
      <div v-show="activeTab === 'select-mcp'" class="tab-content">
        <div v-if="mcpStore.loading.templates" class="loading-state">
          <div class="spinner"></div>
          <span>加载中...</span>
        </div>
        
        <div v-else-if="!filteredTemplates.length" class="empty-state">
          <ApiOutlined class="empty-icon" />
          <p>暂无可用 MCP</p>
        </div>
        
        <div v-else class="mcp-grid">
          <div
            v-for="template in filteredTemplates"
            :key="template.templateKey"
            class="mcp-card"
            :class="{ 'is-selected': addedTemplateKeys.has(template.templateKey || '') }"
          >
            <!-- Card Header -->
            <div class="card-head">
              <div 
                class="card-icon"
                :style="{ 
                  background: `linear-gradient(135deg, ${getTemplateIconStyle(template.category).bg}, transparent)`,
                  borderColor: getTemplateIconStyle(template.category).icon + '30'
                }"
              >
                <ApiOutlined :style="{ color: getTemplateIconStyle(template.category).icon }" />
              </div>
              <div class="card-meta">
                <h4 class="card-title">{{ template.name }}</h4>
                <span class="card-type">{{ template.transportType || 'STDIO' }}</span>
              </div>
            </div>
            
            <!-- Card Body -->
            <p class="card-desc">{{ template.description || '暂无描述' }}</p>
            
            <!-- Card Footer -->
            <div class="card-foot">
              <a 
                v-if="template.documentationUrl"
                class="doc-link" 
                :href="template.documentationUrl"
                target="_blank"
                rel="noopener noreferrer"
                title="查看文档"
                @click.stop
              >
                <LinkOutlined />
                <span>文档</span>
              </a>
              <div v-else class="doc-link placeholder" title="暂无文档链接">
                <LinkOutlined />
                <span>文档</span>
              </div>
              
              <button
                v-if="addedTemplateKeys.has(template.templateKey || '')"
                class="btn-action btn-remove"
                disabled
                title="已添加"
                @click.stop
              >
                <CheckOutlined />
                <span>已添加</span>
              </button>
              <button
                v-else
                class="btn-action btn-add"
                :class="{ loading: addingTemplates.has(template.templateKey || '') }"
                :disabled="addingTemplates.has(template.templateKey || '')"
                @click.stop="handleAddFromTemplate(template)"
              >
                <span v-if="addingTemplates.has(template.templateKey || '')" class="btn-spinner"></span>
                <PlusOutlined v-else />
                <span>{{ addingTemplates.has(template.templateKey || '') ? '添加中' : '添加' }}</span>
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- My MCP Tab -->
      <div v-show="activeTab === 'my-mcp'" class="tab-content">
        <!-- Search Bar in My MCP Tab -->
        <div v-if="hasServers" class="search-bar">
          <SearchOutlined class="search-icon" />
          <input
            v-model="searchKeyword"
            type="text"
            placeholder="搜索我的MCP"
            class="search-input"
          />
          <button class="add-btn" @click="activeTab = 'select-mcp'" title="添加新的 MCP">添加</button>
        </div>
        
        <!-- Empty State -->
        <div v-if="!hasServers && !mcpStore.loading.servers" class="empty-state">
          <div class="empty-icon-wrapper">
            <ApiOutlined class="empty-icon large" />
          </div>
          <h4 class="empty-title">还没有 MCP Server</h4>
          <p class="empty-desc">从"选择 MCP"标签中添加 MCP Server 以扩展 AI 的工具调用能力</p>
          <a-button type="primary" @click="activeTab = 'select-mcp'">
            <PlusOutlined />
            <span>去选择 MCP</span>
          </a-button>
        </div>

        <!-- Server List -->
        <div v-else class="server-list">
          <div v-if="mcpStore.loading.servers" class="loading-skeleton">
            <div class="skeleton-card" v-for="i in 2" :key="i"></div>
          </div>
          
          <template v-else>
            <McpServerCard
              v-for="server in filteredServers"
              :key="server.id"
              :server="server"
              :connecting="mcpStore.loading.connecting.has(server.id || 0)"
              @connect="handleConnect(server)"
              @disconnect="handleDisconnect(server)"
              @edit="handleEdit(server)"
              @delete="handleDelete(server)"
              @view-tools="handleViewTools"
            />
          </template>
        </div>
      </div>
    </div>

    <!-- Tool Selector Modal -->
    <McpToolSelector
      v-model:visible="toolSelectorVisible"
      @change="handleToolsChange"
    />
  </a-drawer>
</template>

<style scoped>
/* ===== Header ===== */
.drawer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 20px;
  background: linear-gradient(180deg, #ffffff, transparent);
  border-bottom: 1px solid #e4e4e7;
}

.header-left {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.drawer-title {
  font-size: 16px;
  font-weight: 600;
  color: #18181b;
  margin: 0;
  letter-spacing: -0.01em;
}

.server-count {
  font-size: 11px;
  color: #a1a1aa;
}

.header-actions {
  display: flex;
  gap: 6px;
}

.icon-btn {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f4f4f5;
  border: 1px solid #e4e4e7;
  border-radius: 8px;
  color: #71717a;
  cursor: pointer;
  transition: all 0.2s ease;
  font-size: 14px;
}

.icon-btn:hover {
  background: #e4e4e7;
  color: #52525b;
  border-color: #d4d4d8;
}

.spinning {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* ===== Search Bar ===== */
.search-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  margin: 12px 16px;
  background: #ffffff;
  border: 1px solid #e4e4e7;
  border-radius: 10px;
  transition: all 0.2s;
}

.search-bar:focus-within {
  border-color: rgba(99, 102, 241, 0.5);
  box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.1);
}

.search-icon {
  color: #a1a1aa;
  font-size: 14px;
  flex-shrink: 0;
}

.search-input {
  flex: 1;
  background: transparent;
  border: none;
  outline: none;
  font-size: 13px;
  color: #18181b;
}

.search-input::placeholder {
  color: #a1a1aa;
}

.add-btn {
  padding: 6px 14px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border: none;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  color: white;
  cursor: pointer;
  transition: all 0.2s;
  flex-shrink: 0;
  white-space: nowrap;
}

.add-btn:hover {
  filter: brightness(1.1);
  box-shadow: 0 2px 10px rgba(99, 102, 241, 0.35);
}

.add-btn:active {
  filter: brightness(0.95);
}

.add-btn.disabled-btn {
  background: #e4e4e7;
  color: #a1a1aa;
  cursor: not-allowed;
}

.add-btn.disabled-btn:hover {
  filter: none;
  box-shadow: none;
}

/* ===== Tabs ===== */
.drawer-tabs {
  display: flex;
  gap: 8px;
  padding: 8px 16px 14px;
}

.tab-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 10px 14px;
  background: #f4f4f5;
  border: 1px solid #e4e4e7;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 500;
  color: #71717a;
  cursor: pointer;
  transition: all 0.2s ease;
  position: relative;
}

.tab-btn:hover {
  color: #52525b;
  background: #e4e4e7;
}

.tab-btn.active {
  color: #4338ca;
  background: linear-gradient(135deg, rgba(99, 102, 241, 0.12), rgba(139, 92, 246, 0.08));
  border-color: rgba(99, 102, 241, 0.4);
  box-shadow: 0 2px 8px rgba(99, 102, 241, 0.15);
}

.tab-badge {
  padding: 2px 7px;
  background: rgba(99, 102, 241, 0.15);
  border-radius: 8px;
  font-size: 10px;
  font-weight: 600;
  color: #6366f1;
}

.tab-btn.active .tab-badge {
  background: rgba(99, 102, 241, 0.2);
  color: #4338ca;
}

/* ===== Content ===== */
.drawer-content {
  flex: 1;
  overflow-y: auto;
  padding: 4px 16px 20px;
}

.drawer-content::-webkit-scrollbar {
  width: 6px;
}

.drawer-content::-webkit-scrollbar-track {
  background: transparent;
}

.drawer-content::-webkit-scrollbar-thumb {
  background: #d4d4d8;
  border-radius: 3px;
}

.drawer-content::-webkit-scrollbar-thumb:hover {
  background: #a1a1aa;
}

.tab-content {
  min-height: 100%;
}

/* ===== MCP Grid Layout ===== */
.mcp-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
}

/* ===== MCP Card ===== */
.mcp-card {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 16px;
  background: linear-gradient(145deg, #ffffff, #f8f9fc);
  border: 1px solid #e4e4e7;
  border-radius: 14px;
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
  cursor: pointer;
}

/* .mcp-card::before {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: 14px;
  padding: 1px;
  background: linear-gradient(135deg, rgba(99, 102, 241, 0), rgba(139, 92, 246, 0));
  -webkit-mask: linear-gradient(#fff 0 0) content-box, linear-gradient(#fff 0 0);
  mask: linear-gradient(#fff 0 0) content-box, linear-gradient(#fff 0 0);
  -webkit-mask-composite: xor;
  mask-composite: exclude;
  opacity: 0;
  transition: opacity 0.3s ease;
} */

.mcp-card:hover {
  transform: translateY(-2px);
  border-color: rgba(99, 102, 241, 0.3);
  box-shadow: 
    0 8px 24px rgba(99, 102, 241, 0.1),
    0 4px 12px rgba(0, 0, 0, 0.05);
}

.mcp-card:hover::before {
  background: linear-gradient(135deg, rgba(99, 102, 241, 0.4), rgba(139, 92, 246, 0.3));
  opacity: 1;
}

.mcp-card.is-selected {
  background: linear-gradient(145deg, rgba(99, 102, 241, 0.06), #f8f9fc);
  border-color: rgba(99, 102, 241, 0.4);
  box-shadow: 0 2px 12px rgba(99, 102, 241, 0.12);
}

.mcp-card.is-selected::before {
  background: linear-gradient(135deg, rgba(99, 102, 241, 0.5), rgba(139, 92, 246, 0.4));
  opacity: 1;
}

/* Card Header */
.card-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
}

.card-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  border: 1px solid;
  flex-shrink: 0;
}

.card-meta {
  flex: 1;
  min-width: 0;
}

.card-title {
  font-size: 14px;
  font-weight: 600;
  color: #18181b;
  margin: 0 0 2px 0;
  line-height: 1.3;
}

.card-type {
  font-size: 10px;
  font-weight: 600;
  color: #a1a1aa;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

/* Card Body */
.card-desc {
  font-size: 12px;
  color: #71717a;
  margin: 0 0 14px 0;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  flex: 1;
}

/* Card Footer */
.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 12px;
  border-top: 1px solid #e4e4e7;
  z-index: 1;
}

.doc-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: #a1a1aa;
  text-decoration: none;
  transition: color 0.2s;
  cursor: pointer;
}

.doc-link:hover {
  color: #6366f1;
}

.doc-link.placeholder {
  cursor: default;
  opacity: 0.5;
}

.doc-link.placeholder:hover {
  color: #a1a1aa;
}

/* Action Buttons */
.btn-action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  padding: 7px 14px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
  border: none;
}

.btn-add {
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: #fff;
  box-shadow: 0 2px 8px rgba(99, 102, 241, 0.25);
}

.btn-add:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.4);
}

.btn-add:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  transform: none;
}

.btn-add.loading {
  padding-left: 10px;
}

.btn-remove {
  background: rgba(34, 197, 94, 0.12);
  color: #4ade80;
  border: 1px solid rgba(34, 197, 94, 0.25);
  cursor: not-allowed;
}

.btn-remove:hover {
  background: rgba(34, 197, 94, 0.12);
  color: #4ade80;
  border-color: rgba(34, 197, 94, 0.25);
}

.btn-spinner {
  width: 12px;
  height: 12px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}

/* Empty & Loading States */
.loading-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  color: #71717a;
  gap: 12px;
}

.spinner {
  width: 32px;
  height: 32px;
  border: 2px solid #e4e4e7;
  border-top-color: #6366f1;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  text-align: center;
}

.empty-icon-wrapper {
  width: 80px;
  height: 80px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(99, 102, 241, 0.1);
  border-radius: 20px;
  margin-bottom: 20px;
}

.empty-icon {
  font-size: 32px;
  color: #a1a1aa;
}

.empty-icon.large {
  font-size: 40px;
  color: #6366f1;
}

.empty-title {
  font-size: 18px;
  font-weight: 600;
  color: #18181b;
  margin: 0 0 8px 0;
}

.empty-desc {
  font-size: 14px;
  color: #71717a;
  margin: 0 0 24px 0;
  max-width: 280px;
}

.server-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.loading-skeleton {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.skeleton-card {
  height: 120px;
  background: linear-gradient(
    90deg,
    #f4f4f5 25%,
    #e4e4e7 50%,
    #f4f4f5 75%
  );
  background-size: 200% 100%;
  border-radius: 12px;
  animation: shimmer 1.5s infinite;
}

@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
</style>

<style>
.mcp-config-drawer .ant-drawer-content {
  background: linear-gradient(180deg, #ffffff 0%, #f9fafb 100%) !important;
}

.mcp-config-drawer .ant-drawer-body {
  padding: 0;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #ffffff 0%, #f9fafb 100%) !important;
}

.mcp-config-drawer .ant-drawer {
  background: linear-gradient(180deg, #ffffff 0%, #f9fafb 100%) !important;
}
</style>
