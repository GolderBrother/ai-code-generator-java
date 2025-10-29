import { ref } from 'vue'
import { message } from 'ant-design-vue'
import { listVersions, publishVersion, markStable, rollbackVersion } from '@/api/versionController'
import { getDeployUrl } from '@/config/env'

// 版本项接口
export interface VersionItem {
  versionId: string
  versionName?: string
  versionCode?: number
  stable?: boolean
  createdTime?: string
  deployUrl?: string
}

/**
 * 版本管理Composable
 * 负责版本的发布、回滚和管理
 */
export function useVersionManagement() {
  const versionDrawerVisible = ref(false)
  const versions = ref<VersionItem[]>([])
  const versionsLoading = ref(false)

  /**
   * 打开版本抽屉
   */
  const openVersionDrawer = async (appId: string | undefined) => {
    versionDrawerVisible.value = true
    await loadVersions(appId)
  }

  /**
   * 加载版本列表
   */
  const loadVersions = async (appId: string | undefined) => {
    if (!appId) return
    versionsLoading.value = true
    try {
      const res = await listVersions({ appId: String(appId) })
      if (res.data.code === 0) {
        versions.value = res.data.data || []
      }
    } finally {
      versionsLoading.value = false
    }
  }

  /**
   * 发布新版本
   */
  const doPublishVersion = async (
    appId: string | undefined,
    appInfo: any,
    currentDeployUrl: string
  ) => {
    if (!appId) return
    // 优先使用已部署地址
    let deployUrlToUse = ''
    if (appInfo?.deployKey) {
      deployUrlToUse = getDeployUrl(appInfo.deployKey)
    } else if (currentDeployUrl) {
      deployUrlToUse = currentDeployUrl
    }
    if (!deployUrlToUse) {
      message.warning('请先部署后再发布版本')
      return
    }
    // 版本号遵循后端规则(v1、v2...),不在前端生成名称
    const res = await publishVersion({ appId: String(appId), deployUrl: deployUrlToUse })
    if (res.data.code === 0) {
      message.success('已发布新版本')
      await loadVersions(appId)
    }
  }

  /**
   * 标记为稳定版
   */
  const doMarkStable = async (appId: string | undefined, versionId: string) => {
    if (!appId) return
    const res = await markStable({ appId: String(appId), versionId })
    if (res.data.code === 0) {
      message.success('已设为稳定版')
      await loadVersions(appId)
    }
  }

  /**
   * 回滚到指定版本
   */
  const doRollback = async (appId: string | undefined, versionId: string) => {
    if (!appId) return
    const res = await rollbackVersion({ appId: String(appId), versionId })
    if (res.data.code === 0) {
      message.success('已回滚到所选版本')
      await loadVersions(appId)
    }
  }

  return {
    versionDrawerVisible,
    versions,
    versionsLoading,
    openVersionDrawer,
    loadVersions,
    doPublishVersion,
    doMarkStable,
    doRollback,
  }
}
