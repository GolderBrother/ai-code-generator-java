// @ts-ignore
/* eslint-disable */
import request from '@/request'

// ==================== MCP Server 管理 ====================

/** 获取当前用户的 MCP Server 列表 GET /mcp/servers */
export async function getMcpServers(options?: { [key: string]: any }) {
  return request<API.BaseResponseListMcpServerVO>('/mcp/servers', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 添加 MCP Server 配置 POST /mcp/servers */
export async function addMcpServer(
  body: API.McpServerAddRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseLong>('/mcp/servers', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 更新 MCP Server 配置 PUT /mcp/servers/${param0} */
export async function updateMcpServer(
  params: { id: number },
  body: API.McpServerUpdateRequest,
  options?: { [key: string]: any }
) {
  const { id: param0 } = params
  return request<API.BaseResponseBoolean>(`/mcp/servers/${param0}`, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 删除 MCP Server 配置 DELETE /mcp/servers/${param0} */
export async function deleteMcpServer(
  params: { id: number },
  options?: { [key: string]: any }
) {
  const { id: param0 } = params
  return request<API.BaseResponseBoolean>(`/mcp/servers/${param0}`, {
    method: 'DELETE',
    ...(options || {}),
  })
}

/** 连接指定 MCP Server POST /mcp/servers/${param0}/connect */
export async function connectMcpServer(
  params: { id: number },
  options?: { [key: string]: any }
) {
  const { id: param0 } = params
  return request<API.BaseResponseBoolean>(`/mcp/servers/${param0}/connect`, {
    method: 'POST',
    ...(options || {}),
  })
}

/** 断开指定 MCP Server POST /mcp/servers/${param0}/disconnect */
export async function disconnectMcpServer(
  params: { id: number },
  options?: { [key: string]: any }
) {
  const { id: param0 } = params
  return request<API.BaseResponseBoolean>(`/mcp/servers/${param0}/disconnect`, {
    method: 'POST',
    ...(options || {}),
  })
}

/** 测试 MCP Server 连接 POST /mcp/servers/${param0}/test */
export async function testMcpServer(
  params: { id: number },
  options?: { [key: string]: any }
) {
  const { id: param0 } = params
  return request<API.BaseResponseMcpServerTestResult>(`/mcp/servers/${param0}/test`, {
    method: 'POST',
    ...(options || {}),
  })
}

/** 获取所有 Server 连接状态 GET /mcp/servers/status */
export async function getMcpServersStatus(options?: { [key: string]: any }) {
  return request<API.BaseResponseMapStringMcpConnectionStatus>('/mcp/servers/status', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 获取预置 MCP Server 模板列表 GET /mcp/servers/templates */
export async function getMcpTemplates(options?: { [key: string]: any }) {
  return request<API.BaseResponseListMcpTemplateVO>('/mcp/servers/templates', {
    method: 'GET',
    ...(options || {}),
  })
}

// ==================== MCP 工具管理 ====================

/** 获取所有可用工具 GET /mcp/tools */
export async function getAllMcpTools(options?: { [key: string]: any }) {
  return request<API.BaseResponseListMcpToolVO>('/mcp/tools', {
    method: 'GET',
    ...(options || {}),
  })
}

/** 获取指定 Server 的工具 GET /mcp/tools/${param0} */
export async function getMcpToolsByServer(
  params: { serverId: number },
  options?: { [key: string]: any }
) {
  const { serverId: param0 } = params
  return request<API.BaseResponseListMcpToolVO>(`/mcp/tools/${param0}`, {
    method: 'GET',
    ...(options || {}),
  })
}

/** 启用指定工具 POST /mcp/tools/enable */
export async function enableMcpTool(
  body: API.McpToolEnableRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/mcp/tools/enable', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 禁用指定工具 POST /mcp/tools/disable */
export async function disableMcpTool(
  body: API.McpToolEnableRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean>('/mcp/tools/disable', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 获取用户已启用的工具 GET /mcp/tools/enabled */
export async function getEnabledMcpTools(options?: { [key: string]: any }) {
  return request<API.BaseResponseListMcpToolVO>('/mcp/tools/enabled', {
    method: 'GET',
    ...(options || {}),
  })
}
