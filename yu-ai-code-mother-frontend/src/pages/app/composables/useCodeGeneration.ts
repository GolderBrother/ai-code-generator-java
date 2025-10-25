import { ref } from 'vue'
import { message } from 'ant-design-vue'
import request from '@/request'
import { API_BASE_URL } from '@/config/env'
import type { ImageItem } from '@/stores/imageStore'

/**
 * 代码生成管理Composable
 * 负责SSE流式代码生成和状态管理
 */
export function useCodeGeneration() {
  // 生成状态
  const isGenerating = ref(false)
  const currentEventSource = ref<EventSource | null>(null)
  const currentAiMessageIndex = ref<number | null>(null)

  /**
   * 生成代码 - 使用EventSource处理流式响应
   */
  const generateCode = async (
    appId: string | undefined,
    userMessage: string,
    images: ImageItem[],
    aiMessageIndex: number,
    onChunk: (content: string) => void,
    onComplete: () => void,
    onError: (error: unknown) => void
  ) => {
    let eventSource: EventSource | null = null
    let streamCompleted = false

    try {
      // 获取axios配置的baseURL
      const baseURL = request.defaults.baseURL || API_BASE_URL

      // 构建URL参数
      const params = new URLSearchParams({
        appId: String(appId || ''),
        message: userMessage,
      })

      // 如果有图片,添加图片ID参数
      if (images.length > 0) {
        const imageIds = images.map((img) => img.serverId).filter(Boolean)
        if (imageIds.length > 0) {
          params.append('imageIds', imageIds.join(','))
        }
      }

      const url = `${baseURL}/app/chat/gen/code?${params}`

      // 创建EventSource连接
      eventSource = new EventSource(url, {
        withCredentials: true,
      })
      currentEventSource.value = eventSource
      currentAiMessageIndex.value = aiMessageIndex

      let fullContent = ''

      // 处理接收到的消息
      eventSource.onmessage = function (event) {
        if (streamCompleted) return

        try {
          // 解析JSON包装的数据
          const parsed = JSON.parse(event.data)
          const content = parsed.d

          // 拼接内容
          if (content !== undefined && content !== null) {
            console.log('[SSE] 收到chunk:', JSON.stringify(content).substring(0, 150))

            // 确保JSON消息能被正确识别(检查是否是工具消息JSON)
            const trimmedContent = content.trim()
            if (trimmedContent.startsWith('{"') && trimmedContent.includes('"type":"tool_')) {
              console.log('[SSE] 检测到工具消息JSON')
              // 工具消息JSON - 确保前后有换行
              if (fullContent && !fullContent.endsWith('\n')) {
                fullContent += '\n'
              }
              fullContent += trimmedContent + '\n'
            } else {
              // 普通文本内容
              fullContent += content
            }

            onChunk(fullContent)
          }
        } catch (error) {
          console.error('解析消息失败:', error)
          onError(error)
        }
      }

      // 处理done事件
      eventSource.addEventListener('done', function () {
        if (streamCompleted) return

        streamCompleted = true
        isGenerating.value = false
        eventSource?.close()
        currentEventSource.value = null

        onComplete()
      })

      // 处理business-error事件(后端限流等错误)
      eventSource.addEventListener('business-error', function (event: MessageEvent) {
        if (streamCompleted) return

        try {
          const errorData = JSON.parse(event.data)
          console.error('SSE业务错误事件:', errorData)

          // 显示具体的错误信息
          const errorMessage = errorData.message || '生成过程中出现错误'
          onError(new Error(errorMessage))
          message.error(errorMessage)

          streamCompleted = true
          isGenerating.value = false
          eventSource?.close()
          currentEventSource.value = null
        } catch (parseError) {
          console.error('解析错误事件失败:', parseError, '原始数据:', event.data)
          onError(new Error('服务器返回错误'))
        }
      })

      // 处理错误
      eventSource.onerror = function () {
        if (streamCompleted || !isGenerating.value) return
        // 检查是否是正常的连接关闭
        if (eventSource?.readyState === EventSource.CONNECTING) {
          streamCompleted = true
          isGenerating.value = false
          eventSource?.close()
          currentEventSource.value = null

          onComplete()
        } else {
          onError(new Error('SSE连接错误'))
        }
      }
    } catch (error) {
      console.error('创建EventSource失败:', error)
      onError(error)
    }
  }

  /**
   * 停止生成
   */
  const stopGenerating = (onStop?: (index: number) => void) => {
    if (!isGenerating.value) return
    try {
      currentEventSource.value?.close()
    } catch {
      // ignore
    }
    currentEventSource.value = null
    isGenerating.value = false
    if (currentAiMessageIndex.value !== null && onStop) {
      onStop(currentAiMessageIndex.value)
    }
  }

  return {
    isGenerating,
    currentEventSource,
    currentAiMessageIndex,
    generateCode,
    stopGenerating,
  }
}
