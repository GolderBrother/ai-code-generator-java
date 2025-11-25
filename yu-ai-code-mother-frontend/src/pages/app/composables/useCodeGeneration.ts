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
    let timeoutId: number | null = null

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
      
      // 设置180秒超时（支持长时间图片分析）
      timeoutId = window.setTimeout(() => {
        if (!streamCompleted) {
          console.error('代码生成超时(180秒)')
          streamCompleted = true
          isGenerating.value = false
          eventSource?.close()
          currentEventSource.value = null
          
          const timeoutError = new Error('代码生成超时，请稍后重试或减少图片数量')
          message.error('代码生成超时，请稍后重试或减少图片数量')
          onError(timeoutError)
        }
      }, 180000) // 180秒超时（3分钟，支持多图片分析）

      // 处理接收到的消息
      eventSource.onmessage = function (event) {
        if (streamCompleted) return

        // 重置超时计时器（收到任何消息都表示连接正常，重新开始计时）
        if (timeoutId) {
          window.clearTimeout(timeoutId)
          timeoutId = window.setTimeout(() => {
            if (!streamCompleted) {
              console.error('代码生成超时(180秒)')
              streamCompleted = true
              isGenerating.value = false
              eventSource?.close()
              currentEventSource.value = null
              
              const timeoutError = new Error('代码生成超时，请稍后重试或减少图片数量')
              message.error('代码生成超时，请稍后重试或减少图片数量')
              onError(timeoutError)
            }
          }, 180000) // 每次收到消息后重新设置180秒超时
        }

        try {
          // 解析JSON包装的数据
          const parsed = JSON.parse(event.data)
          const content = parsed.d

          // 拼接内容
          if (content !== undefined && content !== null) {

            // 确保JSON消息能被正确识别(检查是否是工具消息JSON)
            const trimmedContent = content.trim()
            if (trimmedContent.startsWith('{"') && trimmedContent.includes('"type":"tool_')) {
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

      // 处理status事件（可选，用于显示处理进度）
      eventSource.addEventListener('status', function (event: MessageEvent) {
        if (streamCompleted) return
        
        try {
          const statusData = JSON.parse(event.data)
          console.log('Processing status:', statusData.content || statusData.type)
          
          // 收到状态更新，重置超时计时器
          if (timeoutId) {
            window.clearTimeout(timeoutId)
            timeoutId = window.setTimeout(() => {
              if (!streamCompleted) {
                console.error('代码生成超时(180秒)')
                streamCompleted = true
                isGenerating.value = false
                eventSource?.close()
                currentEventSource.value = null
                
                const timeoutError = new Error('代码生成超时，请稍后重试或减少图片数量')
                message.error('代码生成超时，请稍后重试或减少图片数量')
                onError(timeoutError)
              }
            }, 180000) // 重置180秒超时
          }
        } catch (e) {
          console.warn('Failed to parse status event:', e)
        }
      })

      // 处理done事件
      eventSource.addEventListener('done', function () {
        if (streamCompleted) return

        // 清除超时计时器
        if (timeoutId) {
          window.clearTimeout(timeoutId)
          timeoutId = null
        }

        streamCompleted = true
        isGenerating.value = false
        eventSource?.close()
        currentEventSource.value = null

        onComplete()
      })

      // 处理business-error事件(后端限流等错误)
      eventSource.addEventListener('business-error', function (event: MessageEvent) {
        if (streamCompleted) return

        // 清除超时计时器
        if (timeoutId) {
          window.clearTimeout(timeoutId)
          timeoutId = null
        }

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
        
        // 清除超时计时器
        if (timeoutId) {
          window.clearTimeout(timeoutId)
          timeoutId = null
        }
        
        // 检查是否是正常的连接关闭
        if (eventSource?.readyState === EventSource.CONNECTING) {
          streamCompleted = true
          isGenerating.value = false
          eventSource?.close()
          currentEventSource.value = null

          onComplete()
        } else {
          streamCompleted = true
          isGenerating.value = false
          eventSource?.close()
          currentEventSource.value = null
          
          message.error('连接已断开，请重试')
          onError(new Error('SSE连接错误'))
        }
      }
    } catch (error) {
      // 清除超时计时器
      if (timeoutId) {
        window.clearTimeout(timeoutId)
        timeoutId = null
      }
      
      console.error('创建EventSource失败:', error)
      isGenerating.value = false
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
