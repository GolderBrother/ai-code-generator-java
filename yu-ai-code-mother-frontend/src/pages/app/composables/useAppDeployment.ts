import { ref } from 'vue'
import { message } from 'ant-design-vue'
import request from '@/request'
import { deployApp as deployAppApi } from '@/api/appController'
import { API_BASE_URL } from '@/config/env'

/**
 * 应用部署管理Composable
 * 负责应用的部署和下载功能
 */
export function useAppDeployment() {
  // 部署相关
  const deploying = ref(false)
  const deployModalVisible = ref(false)
  const deployUrl = ref('')

  // 下载相关
  const downloading = ref(false)

  /**
   * 部署应用
   */
  const deployApp = async (appId: string | undefined) => {
    if (!appId) {
      message.error('应用ID不存在')
      return
    }

    deploying.value = true
    try {
      const res = await deployAppApi({
        appId: appId as unknown as number,
      })

      if (res.data.code === 0 && res.data.data) {
        // 后端返回的是完整的部署URL,直接使用
        // 如果后端返回的是完整URL,直接使用;如果是相对路径,则拼接当前origin
        const backendUrl = res.data.data
        if (backendUrl.startsWith('http')) {
          // 后端返回完整URL,但需要替换为当前前端的origin
          const url = new URL(backendUrl)
          deployUrl.value = `${window.location.origin}${url.pathname}`
        } else {
          // 后端返回相对路径,直接拼接
          deployUrl.value = `${window.location.origin}${backendUrl}`
        }
        deployModalVisible.value = true
        message.success('部署成功')
      } else {
        message.error('部署失败：' + res.data.message)
      }
    } catch (error) {
      console.error('部署失败:', error)
      message.error('部署失败,请重试')
    } finally {
      deploying.value = false
    }
  }

  /**
   * 下载代码
   */
  const downloadCode = async (appId: string | undefined) => {
    if (!appId) {
      message.error('应用ID不存在')
      return
    }
    downloading.value = true
    try {
      const baseURL = request.defaults.baseURL || API_BASE_URL
      const url = `${baseURL}/app/download/${appId}`
      const response = await fetch(url, {
        method: 'GET',
        credentials: 'include',
      })
      if (!response.ok) {
        throw new Error(`下载失败: ${response.status}`)
      }
      // 获取文件名
      const contentDisposition = response.headers.get('Content-Disposition')
      const fileName = contentDisposition?.match(/filename="(.+)"/)?.[1] || `app-${appId}.zip`
      // 下载文件
      const blob = await response.blob()
      const downloadUrl = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = downloadUrl
      link.download = fileName
      link.click()
      // 清理
      URL.revokeObjectURL(downloadUrl)
      message.success('代码下载成功')
    } catch (error) {
      console.error('下载失败:', error)
      message.error('下载失败,请重试')
    } finally {
      downloading.value = false
    }
  }

  /**
   * 打开部署的网站
   */
  const openDeployedSite = () => {
    if (deployUrl.value) {
      const relative = deployUrl.value.replace(/^https?:\/\/[^/]+/, '')
      window.open(relative, '_blank')
    }
  }

  /**
   * 标准化部署URL,确保使用当前origin
   */
  const normalizeDeployUrl = (url: string) => {
    if (!url) return url

    if (url.startsWith('http')) {
      // 完整URL,提取路径并使用当前origin
      try {
        const urlObj = new URL(url)
        return `${window.location.origin}${urlObj.pathname}`
      } catch {
        return url
      }
    } else {
      // 相对路径,直接拼接
      return `${window.location.origin}${url}`
    }
  }

  return {
    deploying,
    deployModalVisible,
    deployUrl,
    downloading,
    deployApp,
    downloadCode,
    openDeployedSite,
    normalizeDeployUrl,
  }
}
