import { ref, nextTick } from 'vue'
import { message } from 'ant-design-vue'
import { useImageStore, type ImageItem } from '@/stores/imageStore'

export function useChatInput(opts: { onSend: (text: string, images: ImageItem[]) => Promise<void> }) {
  const userInput = ref('')
  const isSending = ref(false)
  const imageStore = useImageStore()

  const handleKeydown = (event: KeyboardEvent) => {
    if (event.key === 'Enter') {
      if (event.ctrlKey || event.metaKey) {
        event.preventDefault()
        send()
      }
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
    } catch (e) {
      console.error(e)
      message.error('发送失败')
    } finally {
      isSending.value = false
    }
  }

  return { userInput, isSending, handleKeydown, onImagesChange, onImagesUpload, send, attachedImages: imageStore.images }
}
