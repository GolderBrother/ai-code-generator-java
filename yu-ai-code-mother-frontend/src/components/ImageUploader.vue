<template>
  <div class="image-uploader">
    <!-- 图片缩略图展示区域 -->
    <div v-if="images.length > 0" class="image-thumbnails-container">
      <div class="image-thumbnails">
        <div
          v-for="(image, index) in images"
          :key="image.id"
          class="image-thumbnail-card"
          @click="previewImage(image)"
        >
          <div class="image-wrapper">
            <img :src="image.url" :alt="image.name" />
            <div class="image-overlay">
              <a-button
                type="text"
                size="small"
                class="delete-btn"
                @click.stop="removeImage(index)"
              >
                <template #icon>
                  <CloseOutlined />
                </template>
              </a-button>
            </div>
          </div>
          <div class="image-info">
            <div class="image-name">{{ truncateName(image.name) }}</div>
            <div class="image-size">{{ formatFileSize(image.size) }}</div>
          </div>
        </div>
      </div>
      
      <!-- 解释图片按钮 -->
      <div class="analyze-section">
        <a-button 
          type="text" 
          class="analyze-btn"
          @click="analyzeImages"
          :disabled="disabled || images.length === 0"
        >
          <template #icon>
            <EyeOutlined />
          </template>
          解释图片
          <ArrowRightOutlined class="arrow-icon" />
        </a-button>
      </div>
    </div>

    <!-- 图片预览弹窗 -->
    <a-modal
      v-model:open="previewVisible"
      :footer="null"
      :width="800"
      class="image-preview-modal"
    >
      <template #title>
        <div class="preview-title">
          <span>{{ currentPreviewImage?.name }}</span>
          <a-button
            type="text"
            danger
            size="small"
            @click="removeCurrentPreviewImage"
          >
            <template #icon>
              <DeleteOutlined />
            </template>
            删除
          </a-button>
        </div>
      </template>
      <div class="preview-content">
        <img
          v-if="currentPreviewImage"
          :src="currentPreviewImage.url"
          :alt="currentPreviewImage.name"
          class="preview-image"
        />
      </div>
    </a-modal>

    <!-- 隐藏的文件输入 -->
    <input
      ref="fileInput"
      type="file"
      accept="image/*"
      multiple
      style="display: none"
      @change="handleFileSelect"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { message } from 'ant-design-vue'
import { CloseOutlined, DeleteOutlined, EyeOutlined, ArrowRightOutlined } from '@ant-design/icons-vue'

// 图片接口定义
interface ImageItem {
  id: string
  name: string
  url: string
  file: File
  size: number
}

// Props
interface Props {
  disabled?: boolean
  maxCount?: number
  maxSize?: number // MB
}

const props = withDefaults(defineProps<Props>(), {
  disabled: false,
  maxCount: 5,
  maxSize: 10
})

// Emits
const emit = defineEmits<{
  change: [images: ImageItem[]]
  upload: [images: ImageItem[]]
  analyze: [images: ImageItem[]]
}>()

// 响应式数据
const images = ref<ImageItem[]>([])
const fileInput = ref<HTMLInputElement>()
const previewVisible = ref(false)
const currentPreviewImage = ref<ImageItem | null>(null)

// 生成唯一ID
const generateId = () => {
  return Date.now().toString(36) + Math.random().toString(36).substr(2)
}

// 触发文件选择
const triggerFileSelect = () => {
  if (props.disabled) return
  fileInput.value?.click()
}

// 格式化文件大小
const formatFileSize = (bytes: number) => {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i]
}

// 截断文件名
const truncateName = (name: string, maxLength = 15) => {
  if (name.length <= maxLength) return name
  const ext = name.split('.').pop()
  const nameWithoutExt = name.substring(0, name.lastIndexOf('.'))
  const truncated = nameWithoutExt.substring(0, maxLength - ext!.length - 4) + '...'
  return truncated + '.' + ext
}

// 解释图片
const analyzeImages = () => {
  if (images.value.length > 0) {
    emit('analyze', images.value)
  }
}

// 处理文件选择
const handleFileSelect = (event: Event) => {
  const target = event.target as HTMLInputElement
  const files = target.files
  if (!files) return

  processFiles(Array.from(files))
  // 清空input，允许重复选择同一文件
  target.value = ''
}

// 处理粘贴事件
const handlePaste = (event: ClipboardEvent) => {
  if (props.disabled) return
  
  const items = event.clipboardData?.items
  if (!items) return

  const files: File[] = []
  for (let i = 0; i < items.length; i++) {
    const item = items[i]
    if (item.type.indexOf('image') !== -1) {
      const file = item.getAsFile()
      if (file) {
        files.push(file)
      }
    }
  }

  if (files.length > 0) {
    event.preventDefault()
    processFiles(files)
  }
}

// 处理文件
const processFiles = (files: File[]) => {
  const validFiles: File[] = []

  for (const file of files) {
    // 检查文件类型
    if (!file.type.startsWith('image/')) {
      message.error(`${file.name} 不是有效的图片文件`)
      continue
    }

    // 检查文件大小
    const fileSizeMB = file.size / 1024 / 1024
    if (fileSizeMB > props.maxSize) {
      message.error(`${file.name} 文件大小超过 ${props.maxSize}MB`)
      continue
    }

    validFiles.push(file)
  }

  // 检查数量限制
  if (images.value.length + validFiles.length > props.maxCount) {
    message.error(`最多只能上传 ${props.maxCount} 张图片`)
    return
  }

  // 转换为ImageItem
  const newImages: ImageItem[] = validFiles.map(file => ({
    id: generateId(),
    name: file.name,
    url: URL.createObjectURL(file),
    file,
    size: file.size
  }))

  // 添加到列表
  images.value.push(...newImages)
  
  // 触发事件
  emit('change', images.value)
  emit('upload', newImages)

  if (newImages.length > 0) {
    message.success(`成功添加 ${newImages.length} 张图片`)
  }
}

// 移除图片
const removeImage = (index: number) => {
  const removedImage = images.value[index]
  if (removedImage) {
    // 释放URL对象
    URL.revokeObjectURL(removedImage.url)
    images.value.splice(index, 1)
    emit('change', images.value)
  }
}

// 预览图片
const previewImage = (image: ImageItem) => {
  currentPreviewImage.value = image
  previewVisible.value = true
}

// 删除当前预览的图片
const removeCurrentPreviewImage = () => {
  if (currentPreviewImage.value) {
    const index = images.value.findIndex(img => img.id === currentPreviewImage.value!.id)
    if (index !== -1) {
      removeImage(index)
    }
    previewVisible.value = false
    currentPreviewImage.value = null
  }
}

// 清空所有图片
const clearImages = () => {
  images.value.forEach(image => {
    URL.revokeObjectURL(image.url)
  })
  images.value = []
  emit('change', images.value)
}

// 获取所有图片
const getImages = () => {
  return images.value
}

// 暴露方法给父组件
defineExpose({
  clearImages,
  getImages,
  triggerFileSelect
})

// 生命周期
onMounted(() => {
  // 监听全局粘贴事件
  document.addEventListener('paste', handlePaste)
})

onUnmounted(() => {
  // 清理事件监听
  document.removeEventListener('paste', handlePaste)
  // 清理URL对象
  images.value.forEach(image => {
    URL.revokeObjectURL(image.url)
  })
})
</script>

<style scoped>
.image-uploader {
  width: 100%;
}

.image-thumbnails-container {
  background: #f8f9fa;
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 12px;
  border: 1px solid #e8eaed;
}

.image-thumbnails {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}

.image-thumbnail-card {
  display: flex;
  flex-direction: column;
  width: 80px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.image-thumbnail-card:hover {
  transform: translateY(-2px);
}

.image-wrapper {
  position: relative;
  width: 80px;
  height: 80px;
  border-radius: 8px;
  overflow: hidden;
  background: #fff;
  border: 2px solid #e8eaed;
  transition: all 0.2s ease;
}

.image-thumbnail-card:hover .image-wrapper {
  border-color: #4285f4;
  box-shadow: 0 2px 8px rgba(66, 133, 244, 0.2);
}

.image-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.image-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.image-wrapper:hover .image-overlay {
  opacity: 1;
}

.delete-btn {
  color: white !important;
  border: none !important;
  background: rgba(255, 255, 255, 0.2) !important;
  border-radius: 50% !important;
  width: 24px !important;
  height: 24px !important;
  padding: 0 !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
}

.delete-btn:hover {
  background: rgba(244, 67, 54, 0.8) !important;
  transform: scale(1.1);
}

.image-info {
  margin-top: 6px;
  text-align: center;
}

.image-name {
  font-size: 11px;
  color: #5f6368;
  line-height: 1.2;
  margin-bottom: 2px;
  word-break: break-all;
}

.image-size {
  font-size: 10px;
  color: #9aa0a6;
  line-height: 1;
}

.analyze-section {
  border-top: 1px solid #e8eaed;
  padding-top: 12px;
}

.analyze-btn {
  display: flex !important;
  align-items: center !important;
  gap: 6px !important;
  color: #5f6368 !important;
  font-size: 14px !important;
  font-weight: 500 !important;
  padding: 8px 12px !important;
  border-radius: 8px !important;
  transition: all 0.2s ease !important;
  height: auto !important;
}

.analyze-btn:hover:not(:disabled) {
  color: #4285f4 !important;
  background: rgba(66, 133, 244, 0.08) !important;
}

.analyze-btn:disabled {
  color: #dadce0 !important;
  cursor: not-allowed !important;
}

.arrow-icon {
  font-size: 12px;
  transition: transform 0.2s ease;
}

.analyze-btn:hover:not(:disabled) .arrow-icon {
  transform: translateX(2px);
}

.image-preview-modal .ant-modal-body {
  padding: 0;
}

.preview-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  font-size: 16px;
  font-weight: 500;
}

.preview-content {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 400px;
  background: #f8f9fa;
  border-radius: 8px;
}

.preview-image {
  max-width: 100%;
  max-height: 600px;
  object-fit: contain;
  border-radius: 8px;
}

/* 响应式设计 */

/* 平板端 - 横屏 */
@media (max-width: 1024px) and (min-width: 769px) {
  .image-thumbnails-container {
    padding: 14px;
  }
  
  .image-thumbnails {
    gap: 10px;
  }
  
  .image-thumbnail-card {
    width: 70px;
  }
  
  .image-wrapper {
    width: 70px;
    height: 70px;
  }
  
  .analyze-btn {
    font-size: 13px !important;
    padding: 7px 11px !important;
  }
}

/* 平板端 - 竖屏 */
@media (max-width: 768px) and (min-width: 481px) {
  .image-thumbnails-container {
    padding: 12px;
  }
  
  .image-thumbnails {
    gap: 8px;
    margin-bottom: 12px;
  }
  
  .image-thumbnail-card {
    width: 65px;
  }
  
  .image-wrapper {
    width: 65px;
    height: 65px;
  }
  
  .image-name {
    font-size: 10px;
  }
  
  .image-size {
    font-size: 9px;
  }
  
  .analyze-btn {
    font-size: 13px !important;
    padding: 6px 10px !important;
  }
  
  .preview-content {
    min-height: 350px;
  }
  
  .preview-image {
    max-height: 450px;
  }
}

/* 移动端 */
@media (max-width: 480px) {
  .image-thumbnails-container {
    padding: 10px;
  }
  
  .image-thumbnails {
    gap: 6px;
    margin-bottom: 10px;
  }
  
  .image-thumbnail-card {
    width: 55px;
  }
  
  .image-wrapper {
    width: 55px;
    height: 55px;
  }
  
  .image-name {
    font-size: 9px;
  }
  
  .image-size {
    font-size: 8px;
  }
  
  .analyze-btn {
    font-size: 12px !important;
    padding: 5px 8px !important;
  }
  
  .preview-content {
    min-height: 280px;
  }
  
  .preview-image {
    max-height: 350px;
  }
  
  .delete-btn {
    width: 20px !important;
    height: 20px !important;
  }
}

/* 小屏手机 */
@media (max-width: 360px) {
  .image-thumbnails-container {
    padding: 8px;
  }
  
  .image-thumbnails {
    gap: 4px;
  }
  
  .image-thumbnail-card {
    width: 50px;
  }
  
  .image-wrapper {
    width: 50px;
    height: 50px;
  }
  
  .analyze-btn {
    font-size: 11px !important;
    padding: 4px 6px !important;
  }
  
  .preview-content {
    min-height: 250px;
  }
  
  .preview-image {
    max-height: 300px;
  }
}

/* 暗色主题适配 */
:global(.theme-dark) .image-thumbnails-container {
  background: #2d2d2d;
  border-color: #404040;
}
:global(.theme-dark) .image-wrapper {
  background: #3d3d3d;
  border-color: #404040;
}
:global(.theme-dark) .image-thumbnail-card:hover .image-wrapper {
  border-color: #4285f4;
}
:global(.theme-dark) .image-name {
  color: #e8eaed;
}
:global(.theme-dark) .image-size {
  color: #9aa0a6;
}
:global(.theme-dark) .analyze-section {
  border-color: #404040;
}
:global(.theme-dark) .analyze-btn {
  color: #e8eaed !important;
}
:global(.theme-dark) .analyze-btn:hover:not(:disabled) {
  color: #4285f4 !important;
  background: rgba(66, 133, 244, 0.15) !important;
}
:global(.theme-dark) .preview-content {
  background: #2d2d2d;
}

</style>