import { ref, nextTick } from 'vue'
import { message } from 'ant-design-vue'
import { useImageStore, type ImageItem } from '@/stores/imageStore'

export function useChatInput(opts: { onSend: (text: string, images: ImageItem[]) => Promise<void> }) {
  const userInput = ref('')
  const isSending = ref(false)
  const imageStore = useImageStore()

  const handleKeydown = (event: KeyboardEvent) => {
    if (event.key === 'Enter') {
      if (event.shiftKey) {
        return
      }
      event.preventDefault()
      send()
    }
  }

  const onImagesChange = (images: ImageItem[]) => {
    imageStore.addImages(images)
  }

  const onImagesUpload = async (_newImages: ImageItem[]) => {}

  const send = async () => {
    if (isSending.value) return
    const hasText = userInput.value.trim().length > 0
    const hasImages = imageStore.images.length > 0
    if (!hasText && !hasImages) return

    isSending.value = true
    try {
      await opts.onSend(userInput.value.trim(), imageStore.images)
      userInput.value = ''
      imageStore.clearImages()
      await nextTick()
    } catch (e: any) {
      console.error('发送失败:', e)
      
      // 解析错误信息
      let errorMsg = '发送失败'
      if (e?.response?.data?.message) {
        errorMsg = e.response.data.message
      } else if (e?.message) {
        errorMsg = e.message
      }
      
      // 针对特定错误提供友好提示
      if (errorMsg.includes('欠费') || errorMsg.includes('Arrearage') || errorMsg.includes('Access denied')) {
        message.error('AI 服务账户欠费，请联系管理员充值')
      } else if (errorMsg.includes('超时') || errorMsg.includes('timeout')) {
        message.error('服务响应超时，请稍后重试')
      } else {
        message.error(errorMsg)
      }
    } finally {
      isSending.value = false
    }
  }

  return { userInput, isSending, handleKeydown, onImagesChange, onImagesUpload, send, attachedImages: imageStore.images }
}
