declare namespace API {
  type ProjectFile = {
    id: string
    name: string
    content: string
    language: string
  }

  type BaseResponseListProjectFile = {
    code?: number
    data?: ProjectFile[]
    message?: string
  }

  type AppAddRequest = {
    initPrompt?: string
    appName?: string
    codeGenType?: string
  }

  type AppAdminUpdateRequest = {
    id?: number
    appName?: string
    cover?: string
    priority?: number
  }

  type AppDeployRequest = {
    appId?: number
  }

  type AppQueryRequest = {
    pageNum?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    id?: number
    appName?: string
    cover?: string
    initPrompt?: string
    codeGenType?: string
    deployKey?: string
    priority?: number
    userId?: number
  }

  type AppUpdateRequest = {
    id?: number
    appName?: string
  }

  type AppVO = {
    id?: number
    appName?: string
    cover?: string
    initPrompt?: string
    codeGenType?: string
    deployKey?: string
    deployedTime?: string
    priority?: number
    userId?: number
    createTime?: string
    updateTime?: string
    user?: UserVO
  }

  type BaseResponseAppVO = {
    code?: number
    data?: AppVO
    message?: string
  }

  type BaseResponseBoolean = {
    code?: number
    data?: boolean
    message?: string
  }

  type BaseResponseLoginUserVO = {
    code?: number
    data?: LoginUserVO
    message?: string
  }

  type BaseResponseLong = {
    code?: number
    data?: number
    message?: string
  }

  type BaseResponsePageAppVO = {
    code?: number
    data?: PageAppVO
    message?: string
  }

  type BaseResponsePageChatHistory = {
    code?: number
    data?: PageChatHistory
    message?: string
  }

  type BaseResponsePageUserVO = {
    code?: number
    data?: PageUserVO
    message?: string
  }

  type BaseResponseString = {
    code?: number
    data?: string
    message?: string
  }

  type BaseResponseUser = {
    code?: number
    data?: User
    message?: string
  }

  type BaseResponseUserVO = {
    code?: number
    data?: UserVO
    message?: string
  }

  type ChatHistory = {
    id?: number
    message?: string
    messageType?: string
    appId?: number
    userId?: number
    createTime?: string
    updateTime?: string
    isDelete?: number
  }

  type ChatHistoryQueryRequest = {
    pageNum?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    id?: number
    message?: string
    messageType?: string
    appId?: number
    userId?: number
    lastCreateTime?: string
  }

  type chatToGenCodeParams = {
    appId: string
    message: string
  }

  type DeleteRequest = {
    id?: number
  }

  type downloadAppCodeParams = {
    appId: number
  }

  type getAppVOByIdByAdminParams = {
    id: number
  }

  type getAppVOByIdParams = {
    id: string
  }

  type getUserByIdParams = {
    id: number
  }

  type getUserVOByIdParams = {
    id: number
  }

  type listAppChatHistoryParams = {
    appId: string
    pageSize?: number
    lastCreateTime?: string
  }

  type LoginUserVO = {
    id?: number
    userAccount?: string
    userName?: string
    userAvatar?: string
    userProfile?: string
    userRole?: string
    createTime?: string
    updateTime?: string
    points?: number
    inviteCode?: string
    email?: string
  }

  type PageAppVO = {
    records?: AppVO[]
    pageNumber?: number
    pageSize?: number
    totalPage?: number
    totalRow?: number
    optimizeCountQuery?: boolean
  }

  type PageChatHistory = {
    records?: ChatHistory[]
    pageNumber?: number
    pageSize?: number
    totalPage?: number
    totalRow?: number
    optimizeCountQuery?: boolean
  }

  type PageUserVO = {
    records?: UserVO[]
    pageNumber?: number
    pageSize?: number
    totalPage?: number
    totalRow?: number
    optimizeCountQuery?: boolean
  }

  type ServerSentEventString = true

  type serveStaticResourceParams = {
    deployKey: string
  }

  type User = {
    id?: number
    userAccount?: string
    userPassword?: string
    userName?: string
    userAvatar?: string
    userProfile?: string
    userRole?: string
    editTime?: string
    createTime?: string
    updateTime?: string
    isDelete?: number
    points?: number
    inviteCode?: string
    email?: string
  }

  type UserAddRequest = {
    userName?: string
    userAccount?: string
    userAvatar?: string
    userProfile?: string
    userRole?: string
  }

  type UserLoginRequest = {
    userAccount?: string
    userPassword?: string
  }

  type UserQueryRequest = {
    pageNum?: number
    pageSize?: number
    sortField?: string
    sortOrder?: string
    id?: number
    userName?: string
    userAccount?: string
    userProfile?: string
    userRole?: string
  }

  type UserRegisterRequest = {
    userAccount?: string
    userPassword?: string
    checkPassword?: string
  }

  type UserUpdateRequest = {
    id?: number
    userName?: string
    userAvatar?: string
    userProfile?: string
    userRole?: string
  }

  type UserVO = {
    id?: number
    userAccount?: string
    userName?: string
    userAvatar?: string
    userProfile?: string
    userRole?: string
    createTime?: string
    points?: number
    inviteCode?: string
    email?: string
  }

  // ==================== MCP 相关类型 ====================

  /** MCP Server 视图对象 */
  type McpServerVO = {
    id?: number
    userId?: number
    name?: string
    description?: string
    enabled?: boolean
    transportType?: 'STDIO' | 'SSE' | 'STREAMABLE_HTTP'
    stdio?: McpStdioConfigVO
    http?: McpHttpConfigVO
    connectionTimeout?: number
    requestTimeout?: number
    connectionStatus?: 'CONNECTED' | 'CONNECTING' | 'DISCONNECTED' | 'FAILED'
    connectionError?: string
    toolCount?: number
    enabledToolCount?: number
    isTemplate?: boolean
    templateKey?: string
    createTime?: string
    updateTime?: string
  }

  /** STDIO 配置 VO */
  type McpStdioConfigVO = {
    command?: string
    args?: string[]
    env?: Record<string, string>
    workingDirectory?: string
  }

  /** HTTP/SSE 配置 VO */
  type McpHttpConfigVO = {
    url?: string
    headers?: Record<string, string>
    hasApiKey?: boolean
  }

  /** MCP 工具视图对象 */
  type McpToolVO = {
    id?: number
    serverId?: number
    serverName?: string
    toolName?: string
    description?: string
    inputSchema?: Record<string, any>
    enabled?: boolean
    createTime?: string
    updateTime?: string
  }

  /** MCP Server 模板视图对象 */
  type McpTemplateVO = {
    templateKey?: string
    name?: string
    description?: string
    transportType?: 'STDIO' | 'SSE' | 'STREAMABLE_HTTP'
    icon?: string
    category?: string
    documentationUrl?: string
    stdio?: McpStdioTemplateConfig
    http?: McpHttpTemplateConfig
    configParams?: McpConfigParam[]
  }

  /** STDIO 模板配置 */
  type McpStdioTemplateConfig = {
    command?: string
    args?: string[]
    env?: Record<string, string>
    workingDirectory?: string
  }

  /** HTTP 模板配置 */
  type McpHttpTemplateConfig = {
    url?: string
    headers?: Record<string, string>
  }

  /** MCP 配置参数说明 */
  type McpConfigParam = {
    name?: string
    path?: string
    description?: string
    required?: boolean
    type?: 'string' | 'path' | 'token'
    defaultValue?: string
    placeholder?: string
  }

  /** MCP 连接状态 */
  type McpConnectionStatus = {
    status?: 'CONNECTED' | 'CONNECTING' | 'DISCONNECTED' | 'FAILED'
    error?: string
    toolCount?: number
  }

  /** MCP Server 测试结果 */
  type McpServerTestResult = {
    success?: boolean
    message?: string
    responseTime?: number
    toolCount?: number
    tools?: McpToolVO[]
  }

  /** 添加 MCP Server 请求 */
  type McpServerAddRequest = {
    name?: string
    description?: string
    transportType?: 'STDIO' | 'SSE' | 'STREAMABLE_HTTP'
    stdio?: McpStdioConfigDTO
    http?: McpHttpConfigDTO
    connectionTimeout?: number
    requestTimeout?: number
    templateKey?: string
  }

  /** 更新 MCP Server 请求 */
  type McpServerUpdateRequest = {
    name?: string
    description?: string
    enabled?: boolean
    transportType?: 'STDIO' | 'SSE' | 'STREAMABLE_HTTP'
    stdio?: McpStdioConfigDTO
    http?: McpHttpConfigDTO
    connectionTimeout?: number
    requestTimeout?: number
  }

  /** STDIO 配置 DTO */
  type McpStdioConfigDTO = {
    command?: string
    args?: string[]
    env?: Record<string, string>
    workingDirectory?: string
  }

  /** HTTP/SSE 配置 DTO */
  type McpHttpConfigDTO = {
    url?: string
    headers?: Record<string, string>
    apiKey?: string
  }

  /** 启用/禁用工具请求 */
  type McpToolEnableRequest = {
    serverId?: number
    toolName?: string
  }

  /** MCP Server 列表响应 */
  type BaseResponseListMcpServerVO = {
    code?: number
    data?: McpServerVO[]
    message?: string
  }

  /** MCP 模板列表响应 */
  type BaseResponseListMcpTemplateVO = {
    code?: number
    data?: McpTemplateVO[]
    message?: string
  }

  /** MCP 工具列表响应 */
  type BaseResponseListMcpToolVO = {
    code?: number
    data?: McpToolVO[]
    message?: string
  }

  /** MCP 连接状态映射响应 */
  type BaseResponseMapStringMcpConnectionStatus = {
    code?: number
    data?: Record<string, McpConnectionStatus>
    message?: string
  }

  /** MCP Server 测试结果响应 */
  type BaseResponseMcpServerTestResult = {
    code?: number
    data?: McpServerTestResult
    message?: string
  }

  // ==================== Skill 相关类型 ====================

  /** Skill 视图对象 */
  type SkillVO = {
    name?: string
    description?: string
    url?: string
    sourceType?: 'GITHUB' | 'CUSTOM'
    selected?: boolean
    selectedTime?: string
    iconLetter?: string
    category?: string
  }

  /** Skill 选择请求 */
  type SkillSelectRequest = {
    skillName: string
    skillDescription?: string
    skillUrl?: string
  }

  /** Skill 导入请求 */
  type SkillImportRequest = {
    importType: 'URL' | 'CONTENT'
    url?: string
    content?: string
    customName?: string
    customDescription?: string
  }

  /** Skill 列表响应 */
  type BaseResponseListSkillVO = {
    code?: number
    data?: SkillVO[]
    message?: string
  }

  // ==================== Rule 相关类型 ====================

  /** Rule 视图对象 */
  type RuleVO = {
    id?: number
    name?: string
    description?: string
    content?: string
    category?: string
    tags?: string
    iconLetter?: string
    selected?: boolean
    sourceType?: 'SYSTEM' | 'CUSTOM'
    selectedTime?: string
    url?: string
  }

  /** Rule 选择请求 */
  type RuleSelectRequest = {
    ruleName: string
    ruleDescription?: string
    ruleContent?: string
    ruleCategory?: string
    ruleTags?: string
  }

  /** Rule 列表响应 */
  type BaseResponseListRuleVO = {
    code?: number
    data?: RuleVO[]
    message?: string
  }

  /** Rule 详情响应 */
  type BaseResponseRuleVO = {
    code?: number
    data?: RuleVO
    message?: string
  }
}
