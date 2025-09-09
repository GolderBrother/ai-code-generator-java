import { useRouter } from 'vue-router'
import { getDeployUrl } from '@/config/env'

/**
 * 应用卡片相关的通用逻辑
 */
export function useAppCard() {
  const router = useRouter()

  /**
   * 处理应用卡片点击事件
   * @param app 应用信息
   */
  const handleAppClick = (app: API.AppVO) => {
    if (app.deployKey) {
      // 如果已部署，直接跳转到应用地址（新标签页）
      const deployUrl = getDeployUrl(app.deployKey)
      window.open(deployUrl, '_blank')
    } else {
      // 如果未部署，跳转到对话页面（当前页面）
      router.push(`/app/chat/${app.id}`)
    }
  }

  /**
   * 查看对话
   * @param appId 应用ID
   */
  const viewChat = (appId: string | number | undefined) => {
    if (appId) {
      router.push(`/app/chat/${appId}?view=1`)
    }
  }

  /**
   * 查看作品（线上 latest）
   * @param app 应用信息
   */
  const viewWork = (app: API.AppVO) => {
    if (app.deployKey) {
      const url = getDeployUrl(app.deployKey)
      window.open(url, '_blank')
    }
  }

  /**
   * 查看稳定版（stable）
   */
  const viewStable = (app: API.AppVO) => {
    if (app.deployKey) {
      const base = getDeployUrl(app.deployKey).replace(/\/?$/, '/')
      window.open(base + 'stable/', '_blank')
    }
  }

  /**
   * 查看最新版（latest = 当前线上）
   */
  const viewLatest = (app: API.AppVO) => {
    if (app.deployKey) {
      const base = getDeployUrl(app.deployKey).replace(/\/?$/, '/')
      window.open(base + 'latest/', '_blank')
    }
  }

  /**
   * 编辑应用
   * @param app 应用信息
   */
  const editApp = (app: API.AppVO) => {
    router.push(`/app/edit/${app.id}`)
  }

  /**
   * 预览应用
   * @param app 应用信息
   */
  const previewApp = (app: API.AppVO) => {
    if (app.deployKey) {
      const url = getDeployUrl(app.deployKey)
      window.open(url, '_blank')
    }
  }

  /**
   * 跳转到部署页面
   * @param app 应用信息
   */
  const deployApp = (app: API.AppVO) => {
    router.push(`/app/edit/${app.id}`)
  }

  return {
    handleAppClick,
    viewChat,
    viewWork,
    viewStable,
    viewLatest,
    editApp,
    previewApp,
    deployApp
  }
}
