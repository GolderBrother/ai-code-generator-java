/**
 * 环境变量配置
 */
import {CodeGenTypeEnum} from "@/utils/codeGenTypes.ts";

// 应用部署域名（仅用于显示），实际拼接优先使用 API_BASE_URL 的 origin 以避免端口不一致
export const DEPLOY_DOMAIN = import.meta.env.VITE_DEPLOY_DOMAIN || 'http://localhost:8123'

// API 基础地址
export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8123/api'

// 静态资源地址
export const STATIC_BASE_URL = `${API_BASE_URL}/static`

// 若 localhost 未显式带端口，使用默认端口
const DEFAULT_LOCAL_PORT = 8123

// 规范化基础域名，确保包含协议
const normalizeBase = (base: string | undefined): string | null => {
  if (!base) return null
  let result = base.trim()
  if (!/^https?:\/\//i.test(result)) {
    // 若缺少协议，使用当前页面协议
    result = `${window.location.protocol}//${result}`
  }
  try {
    const u = new URL(result)
    return u.origin
  } catch {
    return null
  }
}

// 确保 localhost 场景携带端口
const ensurePort = (origin: string | null): string | null => {
  if (!origin) return null
  try {
    const u = new URL(origin)
    if (u.hostname === 'localhost' && !u.port) {
      return `${u.protocol}//${u.hostname}:${DEFAULT_LOCAL_PORT}`
    }
    return u.origin
  } catch {
    return origin
  }
}

// 获取部署应用的完整URL（优先使用 DEPLOY_DOMAIN，其次使用 API_BASE_URL 的 origin，再次使用 window.location.origin）
export const getDeployUrl = (deployKey: string) => {
  // 如果deployKey已经包含完整URL，直接返回
  if (deployKey.startsWith('http://') || deployKey.startsWith('https://')) {
    return deployKey
  }

  // 1) 优先使用 DEPLOY_DOMAIN（如果提供），保留端口
  const domainFromEnv = ensurePort(normalizeBase(DEPLOY_DOMAIN))
  if (domainFromEnv) {
    return `${domainFromEnv.replace(/\/$/, '')}/api/deploy/${deployKey}/`
  }

  // 2) 其次使用 API_BASE_URL 的 origin（当其为绝对地址时）
  let apiOrigin: string | null = null
  if (/^https?:\/\//i.test(API_BASE_URL)) {
    try {
      apiOrigin = new URL(API_BASE_URL).origin
    } catch {
      apiOrigin = null
    }
  }
  apiOrigin = ensurePort(apiOrigin)
  if (apiOrigin) {
    return `${apiOrigin.replace(/\/$/, '')}/api/deploy/${deployKey}/`
  }

  // 3) 最后回退使用 window.location.origin（开发环境端口会被保留；若为 localhost 且无端口则补默认端口）
  const pageOrigin = ensurePort(window.location.origin)
  return `${(pageOrigin || window.location.origin).replace(/\/$/, '')}/api/deploy/${deployKey}/`
}

// 获取静态资源预览URL
export const getStaticPreviewUrl = (codeGenType: string, appId: string) => {
  const baseUrl = `${STATIC_BASE_URL}/${codeGenType}_${appId}/`
  // 如果是 Vue 项目，浏览地址需要添加 dist 后缀
  if (codeGenType === CodeGenTypeEnum.VUE_PROJECT) {
    return `${baseUrl}dist/index.html`
  }
  return baseUrl
}

