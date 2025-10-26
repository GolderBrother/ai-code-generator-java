/**
 * 文件加载工具函数
 */

import { getProjectFiles } from '@/api/appController'
import { CodeGenTypeEnum } from '@/utils/codeGenTypes'
import type { GeneratedFile } from './codeParser'

/**
 * 加载项目文件列表
 */
export const loadProjectFiles = async (appId: string): Promise<GeneratedFile[]> => {
  if (!appId) {
    console.log('⚠️ [loadProjectFiles] appId 为空，跳过加载')
    return []
  }
  
  console.log(`🔍 [loadProjectFiles] 开始加载项目文件，appId: ${appId}`)
  
  try {
    const res = await getProjectFiles(appId)
    console.log('🔍 [loadProjectFiles] API 响应:', res.data)
    
    if (res.data.code === 0 && res.data.data) {
      const files = res.data.data as GeneratedFile[]
      
      console.log(`🔍 [loadProjectFiles] 接收到 ${files.length} 个文件`)
      
      if (files.length > 0) {
        console.log(`✅ [loadProjectFiles] 成功加载 ${files.length} 个项目文件`)
        console.log('📁 [loadProjectFiles] 文件列表:', files.map(f => f.name))
        return files
      } else {
        console.log('⚠️ [loadProjectFiles] 文件列表为空')
        return []
      }
    } else {
      console.log('⚠️ [loadProjectFiles] API 返回失败或无数据:', res.data)
      return []
    }
  } catch (error) {
    console.error('❌ [loadProjectFiles] 加载项目文件失败:', error)
    return []
  }
}

/**
 * 判断是否需要加载文件列表
 */
export const shouldLoadFiles = (codeGenType: string): boolean => {
  return codeGenType === CodeGenTypeEnum.VUE_PROJECT
}
