import { ref, computed } from 'vue'
import { message } from 'ant-design-vue'
import { useRouter } from 'vue-router'
import { useLoginUserStore } from '@/stores/loginUser'
import { getAppVoById, deleteApp as deleteAppApi } from '@/api/appController'

/**
 * 应用信息管理Composable
 * 负责应用信息的获取、更新和权限管理
 */
export function useAppInfo() {
  const router = useRouter()
  const loginUserStore = useLoginUserStore()

  // 应用信息
  const appInfo = ref<API.AppVO>()
  const appId = ref<string>()
  const appDetailVisible = ref(false)

  // 权限相关
  const isOwner = computed(() => {
    return appInfo.value?.userId === loginUserStore.loginUser.id
  })

  const isAdmin = computed(() => {
    return loginUserStore.loginUser.userRole === 'admin'
  })

  /**
   * 获取应用信息
   */
  const fetchAppInfo = async (id: string) => {
    if (!id) {
      message.error('应用ID不存在')
      router.push('/')
      return null
    }

    appId.value = id

    try {
      const res = await getAppVoById({ id })
      if (res.data.code === 0 && res.data.data) {
        appInfo.value = res.data.data
        // 确保appId与返回的应用ID一致
        appId.value = String(res.data.data.id || id)
        return appInfo.value
      } else {
        message.error('获取应用信息失败')
        router.push('/')
        return null
      }
    } catch (error) {
      console.error('获取应用信息失败:', error)
      // 检查是否是应用不存在的错误
      if (error && typeof error === 'object' && 'data' in error) {
        const errorData = error.data as { code?: number; message?: string }
        if (errorData?.code === 40400 && errorData?.message === '应用不存在') {
          message.error('应用不存在或已被删除')
          router.push('/')
          return null
        }
      }
      message.error('获取应用信息失败')
      router.push('/')
      return null
    }
  }

  /**
   * 显示应用详情
   */
  const showAppDetail = () => {
    appDetailVisible.value = true
  }

  /**
   * 编辑应用
   */
  const editApp = () => {
    if (appInfo.value?.id) {
      router.push(`/app/edit/${appInfo.value.id}`)
    }
  }

  /**
   * 删除应用
   */
  const deleteApp = async () => {
    if (!appInfo.value?.id) return

    try {
      const res = await deleteAppApi({ id: appInfo.value.id })
      if (res.data.code === 0) {
        message.success('删除成功')
        appDetailVisible.value = false
        router.push('/')
      } else {
        message.error('删除失败：' + res.data.message)
      }
    } catch (error) {
      console.error('删除失败:', error)
      message.error('删除失败')
    }
  }

  return {
    appInfo,
    appId,
    appDetailVisible,
    isOwner,
    isAdmin,
    fetchAppInfo,
    showAppDetail,
    editApp,
    deleteApp,
  }
}
