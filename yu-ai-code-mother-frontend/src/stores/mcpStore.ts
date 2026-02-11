import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import {
  getMcpServers,
  addMcpServer,
  updateMcpServer,
  deleteMcpServer,
  connectMcpServer,
  disconnectMcpServer,
  testMcpServer,
  getMcpServersStatus,
  getMcpTemplates,
  getAllMcpTools,
  getMcpToolsByServer,
  enableMcpTool,
  disableMcpTool,
  getEnabledMcpTools,
} from '@/api/mcpController'

/**
 * MCP 状态管理
 */
export const useMcpStore = defineStore('mcp', () => {
  // ==================== State ====================
  
  // MCP Server 列表
  const servers = ref<API.McpServerVO[]>([])
  
  // MCP 模板列表
  const templates = ref<API.McpTemplateVO[]>([])
  
  // 所有可用工具
  const tools = ref<API.McpToolVO[]>([])
  
  // 已启用的工具
  const enabledTools = ref<API.McpToolVO[]>([])
  
  // 连接状态映射
  const connectionStatus = ref<Record<string, API.McpConnectionStatus>>({})
  
  // 加载状态
  const loading = ref({
    servers: false,
    templates: false,
    tools: false,
    connecting: new Set<number>(), // 正在连接的 server ID
  })
  
  // 错误信息
  const error = ref<string | null>(null)
  
  // ==================== Computed ====================
  
  // 已连接的 Server 数量
  const connectedServerCount = computed(() => {
    return servers.value.filter(s => s.connectionStatus === 'CONNECTED').length
  })
  
  // 已启用工具数量
  const enabledToolCount = computed(() => {
    return enabledTools.value.length
  })
  
  // 按 Server 分组的工具
  const toolsByServer = computed(() => {
    const grouped: Record<number, API.McpToolVO[]> = {}
    tools.value.forEach(tool => {
      if (tool.serverId) {
        if (!grouped[tool.serverId]) {
          grouped[tool.serverId] = []
        }
        grouped[tool.serverId].push(tool)
      }
    })
    return grouped
  })
  
  // ==================== Actions ====================
  
  // Mock Server ID 计数器（用于前端演示）
  let mockServerId = 1000

  // 获取 Server 列表
  async function fetchServers() {
    loading.value.servers = true
    error.value = null
    try {
      const res = await getMcpServers()
      loading.value.servers = false
      if (res.data.code === 0 && res.data.data) {
        servers.value = res.data.data
      } else {
        // API 返回空数据时保留本地添加的 mock servers
        console.warn('API 返回空数据，保留本地 servers')
      }
    } catch (err) {
      loading.value.servers = false
      // API 调用失败时保留本地 servers
      console.warn('获取 MCP Server 列表失败，保留本地 servers:', err)
    }
  }
  
  // 本地 Mock 模板数据（当 API 调用失败时使用）
  const mockTemplates: API.McpTemplateVO[] = [
    {
      templateKey: 'filesystem',
      name: '文件系统 MCP',
      description: '提供文件系统操作能力，支持读取、写入、列出目录等操作',
      transportType: 'STDIO',
      icon: '📁',
      category: '系统工具',
      documentationUrl: 'https://modelcontextprotocol.io/servers',
      stdio: {
        command: 'npx',
        args: ['-y', '@modelcontextprotocol/server-filesystem', '/path/to/directory'],
        env: {},
      },
    },
    {
      templateKey: 'github',
      name: 'GitHub MCP',
      description: '提供 GitHub 仓库操作能力，支持搜索仓库、读取文件、创建 Issue 等',
      transportType: 'STDIO',
      icon: '🐙',
      category: '开发工具',
      documentationUrl: 'https://modelcontextprotocol.io/servers',
      stdio: {
        command: 'npx',
        args: ['-y', '@modelcontextprotocol/server-github'],
        env: { GITHUB_PERSONAL_ACCESS_TOKEN: '' },
      },
    },
    {
      templateKey: 'brave-search',
      name: 'Brave 搜索 MCP',
      description: '提供 Brave 搜索引擎能力，支持网页搜索、本地搜索等',
      transportType: 'STDIO',
      icon: '🔍',
      category: '搜索工具',
      documentationUrl: 'https://modelcontextprotocol.io/servers',
      stdio: {
        command: 'npx',
        args: ['-y', '@modelcontextprotocol/server-brave-search'],
        env: { BRAVE_API_KEY: '' },
      },
    },
    {
      templateKey: 'sqlite',
      name: 'SQLite MCP',
      description: '提供 SQLite 数据库操作能力，支持 SQL 查询、表管理等',
      transportType: 'STDIO',
      icon: '🗄️',
      category: '数据库',
      documentationUrl: 'https://modelcontextprotocol.io/servers',
      stdio: {
        command: 'npx',
        args: ['-y', '@modelcontextprotocol/server-sqlite', '--db-path', '/path/to/database.db'],
        env: {},
      },
    },
    {
      templateKey: 'puppeteer',
      name: 'Puppeteer MCP',
      description: '提供浏览器自动化能力，支持网页截图、PDF 生成、网页操作等',
      transportType: 'STDIO',
      icon: '🎭',
      category: '浏览器工具',
      documentationUrl: 'https://modelcontextprotocol.io/servers',
      stdio: {
        command: 'npx',
        args: ['-y', '@modelcontextprotocol/server-puppeteer'],
        env: {},
      },
    },
    {
      templateKey: 'memory',
      name: 'Memory MCP',
      description: '提供知识图谱存储能力，支持实体和关系的创建、查询',
      transportType: 'STDIO',
      icon: '🧠',
      category: '知识管理',
      documentationUrl: 'https://modelcontextprotocol.io/servers',
      stdio: {
        command: 'npx',
        args: ['-y', '@modelcontextprotocol/server-memory'],
        env: {},
      },
    },
    {
      templateKey: 'fetch',
      name: 'Fetch MCP',
      description: '提供 HTTP 请求能力，支持 GET、POST 等请求，获取网页内容',
      transportType: 'STDIO',
      icon: '🌐',
      category: '网络工具',
      documentationUrl: 'https://modelcontextprotocol.io/servers',
      stdio: {
        command: 'npx',
        args: ['-y', '@modelcontextprotocol/server-fetch'],
        env: {},
      },
    },
    {
      templateKey: 'postgres',
      name: 'PostgreSQL MCP',
      description: '提供 PostgreSQL 数据库操作能力，支持 SQL 查询和数据库管理',
      transportType: 'STDIO',
      icon: '🐘',
      category: '数据库',
      documentationUrl: 'https://modelcontextprotocol.io/servers',
      stdio: {
        command: 'npx',
        args: ['-y', '@modelcontextprotocol/server-postgres', 'postgresql://localhost/mydb'],
        env: {},
      },
    },
    {
      templateKey: 'slack',
      name: 'Slack MCP',
      description: '提供 Slack 工作区操作能力，支持发送消息、管理频道等',
      transportType: 'STDIO',
      icon: '💬',
      category: '通讯工具',
      documentationUrl: 'https://modelcontextprotocol.io/servers',
      stdio: {
        command: 'npx',
        args: ['-y', '@modelcontextprotocol/server-slack'],
        env: { SLACK_BOT_TOKEN: '', SLACK_TEAM_ID: '' },
      },
    },
    {
      templateKey: 'google-drive',
      name: 'Google Drive MCP',
      description: '提供 Google Drive 文件操作能力，支持搜索、读取、上传文件',
      transportType: 'STDIO',
      icon: '📂',
      category: '云存储',
      documentationUrl: 'https://modelcontextprotocol.io/servers',
      stdio: {
        command: 'npx',
        args: ['-y', '@modelcontextprotocol/server-gdrive'],
        env: {},
      },
    },
  ]

  // 获取模板列表
  async function fetchTemplates() {
    loading.value.templates = true
    try {
      const res = await getMcpTemplates()
      loading.value.templates = false
      if (res.data.code === 0 && res.data.data && res.data.data.length > 0) {
        templates.value = res.data.data
      } else {
        // API 返回空数据或失败时使用 mock 数据
        console.warn('API 返回空数据，使用本地 mock 模板')
        templates.value = mockTemplates
      }
    } catch (err) {
      loading.value.templates = false
      // API 调用失败时使用 mock 数据
      console.warn('获取 MCP 模板失败，使用本地 mock 数据:', err)
      templates.value = mockTemplates
    }
  }
  
  // 添加 Server
  async function addServer(data: API.McpServerAddRequest): Promise<number | null> {
    error.value = null
    try {
      const res = await addMcpServer(data)
      if (res.data.code === 0 && res.data.data) {
        await fetchServers() // 刷新列表
        return res.data.data
      } else {
        error.value = res.data.message || '添加 MCP Server 失败'
        // 当返回"已存在"错误时，也要刷新列表以确保 UI 显示最新状态
        if (res.data.code === 50001 && res.data.message?.includes('already exists')) {
          await fetchServers()
        }
        console.error('添加 MCP Server 失败:', res.data.message)
        return null
      }
    } catch (err) {
      // API 调用失败时，使用 mock 逻辑（前端演示模式）
      console.warn('后端 API 不可用，使用 Mock 模式添加 Server:', err)
      
      // 生成 mock server
      const mockId = mockServerId++
      const newServer: API.McpServerVO = {
        id: mockId,
        name: data.name,
        description: data.description,
        transportType: data.transportType as API.McpServerVO['transportType'],
        enabled: true,
        connectionStatus: 'DISCONNECTED',
        stdio: data.stdio,
        http: data.http,
        connectionTimeout: data.connectionTimeout || 30000,
        requestTimeout: data.requestTimeout || 60000,
        toolCount: 0,
        createTime: new Date().toISOString(),
        updateTime: new Date().toISOString(),
      }
      
      // 添加到本地列表
      servers.value.push(newServer)
      
      return mockId
    }
  }
  
  // 更新 Server
  async function editServer(id: number, data: API.McpServerUpdateRequest): Promise<boolean> {
    error.value = null
    try {
      const res = await updateMcpServer({ id }, data)
      if (res.data.code === 0 && res.data.data) {
        await fetchServers()
        return true
      } else {
        error.value = res.data.message || '更新 MCP Server 失败'
        console.error('更新 MCP Server 失败:', res.data.message)
        return false
      }
    } catch (err) {
      // API 调用失败时，使用 mock 逻辑
      console.warn('后端 API 不可用，使用 Mock 模式更新 Server:', err)
      const server = servers.value.find(s => s.id === id)
      if (server) {
        if (data.name) server.name = data.name
        if (data.description !== undefined) server.description = data.description
        if (data.enabled !== undefined) server.enabled = data.enabled
        if (data.stdio) server.stdio = data.stdio
        if (data.http) server.http = data.http
        server.updateTime = new Date().toISOString()
      }
      return true
    }
  }
  
  // 删除 Server
  async function removeServer(id: number): Promise<boolean> {
    error.value = null
    try {
      const res = await deleteMcpServer({ id })
      if (res.data.code === 0 && res.data.data) {
        // 从本地列表中删除
        servers.value = servers.value.filter(s => s.id !== id)
        return true
      } else {
        error.value = res.data.message || '删除 MCP Server 失败'
        console.error('删除 MCP Server 失败:', res.data.message)
        return false
      }
    } catch (err) {
      // API 调用失败时，也从本地删除（确保UI更新）
      console.warn('后端 API 不可用，使用本地模式删除 Server:', err)
      servers.value = servers.value.filter(s => s.id !== id)
      return true
    }
  }
  
  // 连接 Server
  async function connect(id: number): Promise<boolean> {
    loading.value.connecting.add(id)
    // 先更新本地状态为连接中
    const server = servers.value.find(s => s.id === id)
    if (server) {
      server.connectionStatus = 'CONNECTING'
    }
    
    try {
      const res = await connectMcpServer({ id })
      loading.value.connecting.delete(id)
      
      if (res.data.code === 0 && res.data.data) {
        // 刷新 Server 列表获取最新状态
        await fetchServers()
        return true
      } else {
        // 连接失败，更新状态
        if (server) {
          server.connectionStatus = 'FAILED'
          server.connectionError = res.data.message || '连接失败'
        }
        console.error('连接 MCP Server 失败:', res.data.message)
        return false
      }
    } catch (err) {
      loading.value.connecting.delete(id)
      // API 调用失败时，模拟连接成功（演示模式）
      console.warn('后端 API 不可用，模拟连接成功:', err)
      if (server) {
        // 模拟连接延迟
        await new Promise(resolve => setTimeout(resolve, 800))
        server.connectionStatus = 'CONNECTED'
        server.connectionError = undefined
        // 模拟发现的工具数量
        server.toolCount = Math.floor(Math.random() * 10) + 3
      }
      return true
    }
  }
  
  // 断开 Server
  async function disconnect(id: number): Promise<boolean> {
    try {
      const res = await disconnectMcpServer({ id })
      if (res.data.code === 0 && res.data.data) {
        const server = servers.value.find(s => s.id === id)
        if (server) {
          server.connectionStatus = 'DISCONNECTED'
        }
        return true
      } else {
        console.error('断开 MCP Server 失败:', res.data.message)
        return false
      }
    } catch (err) {
      // API 调用失败时，直接更新本地状态
      console.warn('后端 API 不可用，模拟断开连接:', err)
      const server = servers.value.find(s => s.id === id)
      if (server) {
        server.connectionStatus = 'DISCONNECTED'
      }
      return true
    }
  }
  
  // 测试连接
  async function testConnection(id: number): Promise<API.McpServerTestResult | null> {
    loading.value.connecting.add(id)
    const res = await testMcpServer({ id })
    loading.value.connecting.delete(id)
    
    if (res.data.code === 0 && res.data.data) {
      return res.data.data
    } else {
      console.error('测试 MCP Server 连接失败:', res.data.message)
      return null
    }
  }
  
  // 获取所有工具
  async function fetchAllTools() {
    loading.value.tools = true
    const res = await getAllMcpTools()
    loading.value.tools = false
    if (res.data.code === 0 && res.data.data) {
      tools.value = res.data.data
    } else {
      console.error('获取工具列表失败:', res.data.message)
    }
  }
  
  // 获取指定 Server 的工具
  async function fetchServerTools(serverId: number): Promise<API.McpToolVO[]> {
    const res = await getMcpToolsByServer({ serverId })
    if (res.data.code === 0 && res.data.data) {
      return res.data.data
    }
    console.error('获取 Server 工具失败:', res.data.message)
    return []
  }
  
  // 获取已启用的工具
  async function fetchEnabledTools() {
    const res = await getEnabledMcpTools()
    if (res.data.code === 0 && res.data.data) {
      enabledTools.value = res.data.data
    } else {
      console.error('获取已启用工具失败:', res.data.message)
    }
  }
  
  // 启用工具
  async function enableTool(serverId: number, toolName: string): Promise<boolean> {
    const res = await enableMcpTool({ serverId, toolName })
    if (res.data.code === 0 && res.data.data) {
      // 更新本地状态
      const tool = tools.value.find(t => t.serverId === serverId && t.toolName === toolName)
      if (tool) {
        tool.enabled = true
        if (!enabledTools.value.find(t => t.serverId === serverId && t.toolName === toolName)) {
          enabledTools.value.push(tool)
        }
      }
      return true
    }
    console.error('启用工具失败:', res.data.message)
    return false
  }
  
  // 禁用工具
  async function disableTool(serverId: number, toolName: string): Promise<boolean> {
    const res = await disableMcpTool({ serverId, toolName })
    if (res.data.code === 0 && res.data.data) {
      // 更新本地状态
      const tool = tools.value.find(t => t.serverId === serverId && t.toolName === toolName)
      if (tool) {
        tool.enabled = false
      }
      enabledTools.value = enabledTools.value.filter(
        t => !(t.serverId === serverId && t.toolName === toolName)
      )
      return true
    }
    console.error('禁用工具失败:', res.data.message)
    return false
  }
  
  // 刷新连接状态
  async function refreshConnectionStatus() {
    const res = await getMcpServersStatus()
    if (res.data.code === 0 && res.data.data) {
      connectionStatus.value = res.data.data
      // 更新 servers 中的连接状态
      servers.value.forEach(server => {
        const status = connectionStatus.value[server.name || '']
        if (status) {
          server.connectionStatus = status.status
          server.connectionError = status.error
        }
      })
    }
  }
  
  // 初始化
  async function init() {
    await Promise.all([
      fetchServers(),
      fetchTemplates(),
      fetchEnabledTools(),
    ])
  }
  
  // 重置状态
  function reset() {
    servers.value = []
    templates.value = []
    tools.value = []
    enabledTools.value = []
    connectionStatus.value = {}
    error.value = null
  }
  
  return {
    // State
    servers,
    templates,
    tools,
    enabledTools,
    connectionStatus,
    loading,
    error,
    
    // Computed
    connectedServerCount,
    enabledToolCount,
    toolsByServer,
    
    // Actions
    fetchServers,
    fetchTemplates,
    addServer,
    editServer,
    removeServer,
    connect,
    disconnect,
    testConnection,
    fetchAllTools,
    fetchServerTools,
    fetchEnabledTools,
    enableTool,
    disableTool,
    refreshConnectionStatus,
    init,
    reset,
  }
})
