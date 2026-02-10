<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import {
  SearchOutlined,
  CheckOutlined,
  DownOutlined,
  UpOutlined,
  ApiOutlined,
  ToolOutlined,
  InfoCircleOutlined
} from '@ant-design/icons-vue'
import { useMcpStore } from '@/stores/mcpStore'

const props = defineProps<{
  visible: boolean
  serverId?: number
}>()

const emit = defineEmits<{
  'update:visible': [value: boolean]
  'change': [enabledTools: API.McpToolVO[]]
}>()

const mcpStore = useMcpStore()
const searchKeyword = ref('')
const expandedServers = ref<Set<number>>(new Set())
const loading = ref(false)

// 按 Server 分组的工具
const groupedTools = computed(() => {
  const groups: {
    serverId: number
    serverName: string
    tools: API.McpToolVO[]
  }[] = []
  
  const toolsByServer = mcpStore.toolsByServer
  
  Object.entries(toolsByServer).forEach(([serverId, tools]) => {
    const server = mcpStore.servers.find(s => s.id === Number(serverId))
    if (server && server.connectionStatus === 'CONNECTED') {
      // 按关键词过滤
      const filteredTools = tools.filter(tool => {
        if (!searchKeyword.value) return true
        const keyword = searchKeyword.value.toLowerCase()
        return (
          tool.toolName?.toLowerCase().includes(keyword) ||
          tool.description?.toLowerCase().includes(keyword)
        )
      })
      
      if (filteredTools.length > 0) {
        groups.push({
          serverId: Number(serverId),
          serverName: server.name || 'Unknown',
          tools: filteredTools
        })
      }
    }
  })
  
  return groups
})

// 全部工具数量
const totalToolCount = computed(() => {
  return groupedTools.value.reduce((sum, g) => sum + g.tools.length, 0)
})

// 已启用工具数量
const enabledCount = computed(() => mcpStore.enabledTools.length)

// 加载工具列表
const loadTools = async () => {
  loading.value = true
  await mcpStore.fetchAllTools()
  await mcpStore.fetchEnabledTools()
  loading.value = false
  
  // 默认展开所有 Server
  groupedTools.value.forEach(g => {
    expandedServers.value.add(g.serverId)
  })
}

watch(() => props.visible, async (val) => {
  if (val) {
    await loadTools()
  }
})

// 切换 Server 展开状态
const toggleExpand = (serverId: number) => {
  if (expandedServers.value.has(serverId)) {
    expandedServers.value.delete(serverId)
  } else {
    expandedServers.value.add(serverId)
  }
}

// 检查工具是否启用
const isToolEnabled = (serverId: number, toolName: string) => {
  return mcpStore.enabledTools.some(
    t => t.serverId === serverId && t.toolName === toolName
  )
}

// 切换工具启用状态
const toggleTool = async (tool: API.McpToolVO) => {
  if (!tool.serverId || !tool.toolName) return
  
  const enabled = isToolEnabled(tool.serverId, tool.toolName)
  
  if (enabled) {
    await mcpStore.disableTool(tool.serverId, tool.toolName)
  } else {
    await mcpStore.enableTool(tool.serverId, tool.toolName)
  }
  
  emit('change', mcpStore.enabledTools)
}

// 全选/取消全选一个 Server 的工具
const toggleServerTools = async (serverId: number, tools: API.McpToolVO[]) => {
  const allEnabled = tools.every(t => isToolEnabled(t.serverId!, t.toolName!))
  
  for (const tool of tools) {
    if (!tool.serverId || !tool.toolName) continue
    
    if (allEnabled) {
      await mcpStore.disableTool(tool.serverId, tool.toolName)
    } else {
      if (!isToolEnabled(tool.serverId, tool.toolName)) {
        await mcpStore.enableTool(tool.serverId, tool.toolName)
      }
    }
  }
  
  emit('change', mcpStore.enabledTools)
}

// 检查 Server 的工具是否全部启用
const isAllEnabled = (tools: API.McpToolVO[]) => {
  return tools.every(t => isToolEnabled(t.serverId!, t.toolName!))
}

// 检查 Server 是否有工具被启用
const hasSomeEnabled = (tools: API.McpToolVO[]) => {
  return tools.some(t => isToolEnabled(t.serverId!, t.toolName!)) && !isAllEnabled(tools)
}

const handleClose = () => {
  emit('update:visible', false)
}
</script>

<template>
  <a-modal
    :open="visible"
    title="选择 MCP 工具"
    :width="640"
    :footer="null"
    @cancel="handleClose"
    class="mcp-tool-selector-modal"
  >
    <!-- Header Stats -->
    <div class="selector-header">
      <div class="stats">
        <span class="stat">
          <ToolOutlined />
          <span>{{ totalToolCount }} 个可用工具</span>
        </span>
        <span class="divider">|</span>
        <span class="stat enabled">
          <CheckOutlined />
          <span>{{ enabledCount }} 个已启用</span>
        </span>
      </div>
      
      <div class="search-box">
        <SearchOutlined class="search-icon" />
        <input
          v-model="searchKeyword"
          type="text"
          placeholder="搜索工具..."
          class="search-input"
        />
      </div>
    </div>

    <!-- Tool List -->
    <div class="tool-list">
      <div v-if="loading" class="loading-state">
        <div class="spinner"></div>
        <span>加载工具中...</span>
      </div>
      
      <div v-else-if="!groupedTools.length" class="empty-state">
        <ApiOutlined class="empty-icon" />
        <p>暂无可用工具</p>
        <span class="empty-hint">请先连接 MCP Server</span>
      </div>
      
      <template v-else>
        <div 
          v-for="group in groupedTools" 
          :key="group.serverId"
          class="server-group"
        >
          <!-- Server Header -->
          <div class="group-header" @click="toggleExpand(group.serverId)">
            <div class="group-left">
              <DownOutlined v-if="expandedServers.has(group.serverId)" class="expand-icon" />
              <UpOutlined v-else class="expand-icon" />
              <ApiOutlined class="server-icon" />
              <span class="server-name">{{ group.serverName }}</span>
              <span class="tool-count">{{ group.tools.length }} 工具</span>
            </div>
            
            <button 
              class="select-all-btn"
              :class="{ 
                'all-selected': isAllEnabled(group.tools),
                'some-selected': hasSomeEnabled(group.tools)
              }"
              @click.stop="toggleServerTools(group.serverId, group.tools)"
            >
              {{ isAllEnabled(group.tools) ? '取消全选' : '全选' }}
            </button>
          </div>
          
          <!-- Tools -->
          <div 
            v-show="expandedServers.has(group.serverId)"
            class="tools-container"
          >
            <div 
              v-for="tool in group.tools" 
              :key="`${tool.serverId}-${tool.toolName}`"
              class="tool-item"
              :class="{ enabled: isToolEnabled(tool.serverId!, tool.toolName!) }"
              @click="toggleTool(tool)"
            >
              <div class="tool-checkbox">
                <CheckOutlined v-if="isToolEnabled(tool.serverId!, tool.toolName!)" />
              </div>
              
              <div class="tool-content">
                <h4 class="tool-name">{{ tool.toolName }}</h4>
                <p class="tool-desc">{{ tool.description || '暂无描述' }}</p>
              </div>
              
              <button 
                class="info-btn"
                @click.stop
                title="查看参数"
              >
                <InfoCircleOutlined />
              </button>
            </div>
          </div>
        </div>
      </template>
    </div>

    <!-- Footer -->
    <div class="selector-footer">
      <a-button @click="handleClose">关闭</a-button>
    </div>
  </a-modal>
</template>

<style scoped>
.selector-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  margin-bottom: 16px;
}

.stats {
  display: flex;
  align-items: center;
  gap: 12px;
}

.stat {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #71717a;
}

.stat.enabled {
  color: #22c55e;
}

.divider {
  color: rgba(255, 255, 255, 0.1);
}

.search-box {
  position: relative;
  width: 200px;
}

.search-icon {
  position: absolute;
  left: 10px;
  top: 50%;
  transform: translateY(-50%);
  color: #71717a;
  font-size: 14px;
}

.search-input {
  width: 100%;
  padding: 8px 12px 8px 34px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 8px;
  font-size: 13px;
  color: #fafafa;
  outline: none;
  transition: all 0.2s;
}

.search-input::placeholder {
  color: #52525b;
}

.search-input:focus {
  border-color: rgba(99, 102, 241, 0.5);
}

.tool-list {
  max-height: 400px;
  overflow-y: auto;
  margin: 0 -16px;
  padding: 0 16px;
}

.loading-state,
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
  color: #71717a;
  gap: 8px;
}

.spinner {
  width: 24px;
  height: 24px;
  border: 2px solid rgba(255, 255, 255, 0.1);
  border-top-color: #6366f1;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.empty-icon {
  font-size: 40px;
  color: #52525b;
}

.empty-hint {
  font-size: 12px;
  color: #52525b;
}

.server-group {
  margin-bottom: 16px;
}

.group-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  background: rgba(255, 255, 255, 0.03);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.group-header:hover {
  background: rgba(255, 255, 255, 0.05);
}

.group-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.expand-icon {
  color: #52525b;
  font-size: 12px;
}

.server-icon {
  color: #6366f1;
  font-size: 14px;
}

.server-name {
  font-size: 14px;
  font-weight: 500;
  color: #fafafa;
}

.tool-count {
  font-size: 12px;
  color: #52525b;
  padding: 2px 8px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 4px;
}

.select-all-btn {
  padding: 4px 10px;
  background: rgba(99, 102, 241, 0.1);
  border: 1px solid rgba(99, 102, 241, 0.2);
  border-radius: 4px;
  font-size: 12px;
  color: #818cf8;
  cursor: pointer;
  transition: all 0.2s;
}

.select-all-btn:hover {
  background: rgba(99, 102, 241, 0.2);
}

.select-all-btn.all-selected {
  background: rgba(239, 68, 68, 0.1);
  border-color: rgba(239, 68, 68, 0.2);
  color: #f87171;
}

.tools-container {
  padding: 8px 0 0 28px;
}

.tool-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px;
  border: 1px solid rgba(255, 255, 255, 0.06);
  border-radius: 8px;
  margin-bottom: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.tool-item:hover {
  border-color: rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.02);
}

.tool-item.enabled {
  border-color: rgba(34, 197, 94, 0.3);
  background: rgba(34, 197, 94, 0.05);
}

.tool-checkbox {
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-radius: 4px;
  flex-shrink: 0;
  margin-top: 2px;
  transition: all 0.2s;
  font-size: 12px;
}

.tool-item.enabled .tool-checkbox {
  background: #22c55e;
  border-color: #22c55e;
  color: white;
}

.tool-content {
  flex: 1;
  min-width: 0;
}

.tool-name {
  font-size: 14px;
  font-weight: 500;
  color: #fafafa;
  margin: 0 0 4px 0;
}

.tool-desc {
  font-size: 12px;
  color: #71717a;
  margin: 0;
  line-height: 1.4;
}

.info-btn {
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  border: none;
  border-radius: 4px;
  color: #52525b;
  cursor: pointer;
  transition: all 0.2s;
  flex-shrink: 0;
  font-size: 14px;
}

.info-btn:hover {
  background: rgba(255, 255, 255, 0.05);
  color: #a1a1aa;
}

.selector-footer {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  margin-top: 16px;
}
</style>

<style>
.mcp-tool-selector-modal .ant-modal-content {
  background: #18181b;
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.mcp-tool-selector-modal .ant-modal-header {
  background: transparent;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.mcp-tool-selector-modal .ant-modal-title {
  color: #fafafa;
}

.mcp-tool-selector-modal .ant-modal-close {
  color: #71717a;
}

.mcp-tool-selector-modal .ant-modal-close:hover {
  color: #a1a1aa;
}
</style>
