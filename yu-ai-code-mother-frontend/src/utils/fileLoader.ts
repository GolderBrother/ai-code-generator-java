/**
 * 文件加载工具
 * 负责从后端API加载项目文件列表
 */

import { message } from 'ant-design-vue'
import { getProjectFiles as getProjectFilesApi } from '@/api/appController'
import type { GeneratedFile } from './codeParser'
import { getFileLanguage } from './codeParser'

/**
 * 判断是否需要加载文件列表
 */
export function shouldLoadFiles(codeGenType: string): boolean {
  const lowerType = codeGenType.toLowerCase()
  return lowerType === 'vue_project' || lowerType === 'multi_file'
}

/**
 * 加载项目文件列表
 */
export async function loadProjectFiles(appId: string): Promise<GeneratedFile[]> {
  try {
    const response = await getProjectFilesApi(appId)
    
    // 注意：response本身就是包含data的对象，response.data才是真正的响应数据
    const apiData = response.data
    if (apiData && apiData.code === 0 && apiData.data) {
      const files = apiData.data.map((file: any) => ({
        id: file.id || '',
        name: file.name || '',
        content: file.content || '',
        language: file.language || getFileLanguage(file.name || ''),
      }))
      
      return files
    } else {
      return []
    }
  } catch (error) {
    console.error('❌ [loadProjectFiles] 加载文件列表失败:', error)
    message.error('加载文件列表失败')
    return []
  }
}
