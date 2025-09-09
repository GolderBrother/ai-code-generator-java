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

// 获取部署应用的完整URL（优先使用 DEPLOY_DOMAIN，其次使用 API_BASE_URL 的 origin）
export const getDeployUrl = (deployKey: string) => {
  // 如果deployKey已经包含完整URL，直接返回
  if (deployKey.startsWith('http://') || deployKey.startsWith('https://')) {
    return deployKey
  }
  // 否则拼接完整的部署URL
  // 1) 优先使用 DEPLOY_DOMAIN（通常明确带端口）
  if (DEPLOY_DOMAIN) {
    try {
      const origin = new URL(DEPLOY_DOMAIN).origin
      return `${origin}/api/deploy/${deployKey}/`
    } catch {
      // 忽略，继续用 API_BASE_URL
    }
  }
  // 2) 回退使用 API_BASE_URL 的 origin 确保端口正确
  try {
    const apiOrigin = new URL(API_BASE_URL).origin
    return `${apiOrigin}/api/deploy/${deployKey}/`
  } catch {
    // 最后兜底使用 window.location.origin（开发环境也可用）
    return `${window.location.origin}/api/deploy/${deployKey}/`
  }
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
