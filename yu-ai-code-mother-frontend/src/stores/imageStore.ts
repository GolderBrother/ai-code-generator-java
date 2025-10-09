import { defineStore } from 'pinia'
import { ref } from 'vue'

// 图片接口定义
export interface ImageItem {
  id: string
  name: string
  url: string
  file: File
  size: number
  uploadStatus?: 'pending' | 'uploading' | 'success' | 'error'
  uploadProgress?: number
  serverId?: string // 服务器返回的图片ID
  serverUrl?: string // 服务器返回的图片URL
}

export const useImageStore = defineStore('image', () => {
  // 当前聊天的图片列表
  const images = ref<ImageItem[]>([])
  
  // 上传中的图片数量
  const uploadingCount = ref(0)

  // 添加图片
  const addImages = (newImages: ImageItem[]) => {
    images.value.push(...newImages)
  }

  // 移除图片
  const removeImage = (imageId: string) => {
    const index = images.value.findIndex(img => img.id === imageId)
    if (index !== -1) {
      const image = images.value[index]
      // 释放URL对象
      if (image.url.startsWith('blob:')) {
        URL.revokeObjectURL(image.url)
      }
      images.value.splice(index, 1)
    }
  }

  // 清空所有图片
  const clearImages = () => {
    images.value.forEach(image => {
      if (image.url.startsWith('blob:')) {
        URL.revokeObjectURL(image.url)
      }
    })
    images.value = []
  }

  // 更新图片上传状态
  const updateImageStatus = (imageId: string, status: ImageItem['uploadStatus'], progress?: number) => {
    const image = images.value.find(img => img.id === imageId)
    if (image) {
      image.uploadStatus = status
      if (progress !== undefined) {
        image.uploadProgress = progress
      }
    }
  }

  // 更新图片服务器信息
  const updateImageServerInfo = (imageId: string, serverId: string, serverUrl: string) => {
    const image = images.value.find(img => img.id === imageId)
    if (image) {
      image.serverId = serverId
      image.serverUrl = serverUrl
      image.uploadStatus = 'success'
    }
  }

  // 获取所有已上传成功的图片
  const getUploadedImages = () => {
    return images.value.filter(img => img.uploadStatus === 'success' && img.serverId)
  }

  // 获取图片数量
  const getImageCount = () => {
    return images.value.length
  }

  // 检查是否有图片正在上传
  const hasUploadingImages = () => {
    return images.value.some(img => img.uploadStatus === 'uploading')
  }

  // 获取上传失败的图片
  const getFailedImages = () => {
    return images.value.filter(img => img.uploadStatus === 'error')
  }

  return {
    images,
    uploadingCount,
    addImages,
    removeImage,
    clearImages,
    updateImageStatus,
    updateImageServerInfo,
    getUploadedImages,
    getImageCount,
    hasUploadingImages,
    getFailedImages
  }
})