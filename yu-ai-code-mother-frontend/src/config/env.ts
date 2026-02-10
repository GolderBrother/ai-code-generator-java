/**
 * 环境变量配置
 */
import {CodeGenTypeEnum} from "@/utils/codeGenTypes.ts";

// 应用部署域名（仅用于显示），实际拼接优先使用 API_BASE_URL 的 origin 以避免端口不一致
export const DEPLOY_DOMAIN = import.meta.env.VITE_DEPLOY_DOMAIN || 'http://localhost:8000'

// API 基础地址 - 开发时使用 /api 代理到后端 8125，生产时使用环境变量
export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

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

// 获取部署应用的完整URL（使用当前前端origin，确保端口一致性）
export const getDeployUrl = (deployKey: string) => {
  // 如果deployKey已经包含完整URL，直接返回
  if (deployKey.startsWith('http://') || deployKey.startsWith('https://')) {
    return deployKey
  }

  // 优先使用当前前端的origin，确保端口一致
  const currentOrigin = window.location.origin
  return `${currentOrigin.replace(/\/$/, '')}/api/deploy/${deployKey}/`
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

