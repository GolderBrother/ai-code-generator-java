import { ref, nextTick } from 'vue'
import { message } from 'ant-design-vue'
import { listAppChatHistory, deleteChatHistory } from '@/api/chatHistoryController'
import { CodeGenTypeEnum } from '@/utils/codeGenTypes'
import type { ImageItem } from '@/stores/imageStore'
import {
  filterHtmlContent,
  filterOutCodeBlocks,
  formatVueProjectContent,
} from '../utils/contentFilters'

// 消息类型定义
export interface Message {
  id?: number // 消息ID(用于删除)
  type: 'user' | 'ai'
  content: string // 显示用的内容（可能被过滤）
  rawContent?: string // 原始内容（包含代码块，用于恢复代码数据）
  images?: ImageItem[]
  loading?: boolean
  createTime?: string
  timestamp?: number // 消息时间戳(用于显示)
}

/**
 * 聊天消息管理Composable
 * 负责消息列表的维护、历史记录加载和消息滚动
 */
export function useChatMessages() {
  // 消息列表
  const messages = ref<Message[]>([])
  const userInput = ref('')
  const messagesContainer = ref<HTMLElement>()

  // 历史加载状态
  const loadingHistory = ref(false)
  const hasMoreHistory = ref(false)
  const lastCreateTime = ref<string>()
  const historyLoaded = ref(false)

  /**
   * 加载聊天历史
   */
  const loadChatHistory = async (
    appId: any,
    codeGenType: string | undefined,
    isLoadMore = false
  ) => {
    if (!appId || loadingHistory.value) return

    loadingHistory.value = true
    try {
      const params: API.listAppChatHistoryParams = {
        appId: String(appId),
        pageSize: 10,
      }

      // 如果是加载更多,传递最后一条消息的创建时间作为游标
      if (isLoadMore && lastCreateTime.value) {
        params.lastCreateTime = lastCreateTime.value
      }

      const res = await listAppChatHistory(params)
      if (res.data.code === 0 && res.data.data) {
        const chatHistories = res.data.data.records || []

        if (chatHistories.length > 0) {
          // 将对话历史转换为消息格式,并按时间正序排列
          const historyMessages: Message[] = chatHistories
            .map((chat) => {
              const rawContent = chat.message || ''
              let displayContent = rawContent

              // 如果是AI消息,根据项目类型过滤掉代码相关信息用于显示
              // 但保留原始内容用于恢复代码数据
              if (chat.messageType === 'ai') {
                if (codeGenType === CodeGenTypeEnum.HTML) {
                  displayContent = filterHtmlContent(rawContent)
                } else if (codeGenType === CodeGenTypeEnum.MULTI_FILE) {
                  displayContent = filterOutCodeBlocks(rawContent)
                } else if (codeGenType === CodeGenTypeEnum.VUE_PROJECT) {
                  displayContent = formatVueProjectContent(rawContent)
                }
              }

              return {
                id: chat.id, // 保存消息ID
                type: (chat.messageType === 'user' ? 'user' : 'ai') as 'user' | 'ai',
                content: displayContent, // 显示用的过滤后内容
                rawContent: rawContent, // 保存原始内容（包含代码块）
                createTime: chat.createTime,
                timestamp: chat.createTime ? new Date(chat.createTime).getTime() : Date.now(),
              }
            })
            .reverse() // 反转数组,让老消息在前

          if (isLoadMore) {
            // 加载更多时,将历史消息添加到开头
            messages.value.unshift(...historyMessages)
          } else {
            // 初始加载,直接设置消息列表
            messages.value = historyMessages
          }

          // 更新游标
          lastCreateTime.value = chatHistories[chatHistories.length - 1]?.createTime
          // 检查是否还有更多历史
          hasMoreHistory.value = chatHistories.length === 10
        } else {
          hasMoreHistory.value = false
        }
        historyLoaded.value = true
      }
    } catch (error) {
      console.error('加载对话历史失败:', error)
      message.error('加载对话历史失败')
    } finally {
      loadingHistory.value = false
    }
  }

  /**
   * 滚动到底部
   */
  const scrollToBottom = () => {
    nextTick(() => {
      if (messagesContainer.value) {
        messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
      }
    })
  }

  /**
   * 添加用户消息
   */
  const addUserMessage = (content: string, images?: ImageItem[]) => {
    messages.value.push({
      type: 'user',
      content,
      images,
      timestamp: Date.now(),
      createTime: new Date().toISOString(),
    })
    scrollToBottom()
  }

  /**
   * 添加AI消息占位符
   */
  const addAiMessagePlaceholder = () => {
    const aiMessageIndex = messages.value.length
    messages.value.push({
      type: 'ai',
      content: '',
      loading: true,
      timestamp: Date.now(),
      createTime: new Date().toISOString(),
    })
    scrollToBottom()
    return aiMessageIndex
  }

  /**
   * 更新AI消息内容
   */
  const updateAiMessage = (index: number, content: string, loading = false) => {
    if (messages.value[index]) {
      messages.value[index].content = content
      messages.value[index].rawContent = content // 同时保存原始内容
      messages.value[index].loading = loading
    }
  }

  /**
   * 删除消息
   */
  const deleteMessage = async (index: number) => {
    if (index >= 0 && index < messages.value.length) {
      const msg = messages.value[index]

      // 如果消息有ID(从服务器加载的历史消息),调用API删除
      if (msg.id) {
        try {
          const res = await deleteChatHistory({ id: msg.id })
          if (res.code === 0) {
            message.success('删除成功')
            messages.value.splice(index, 1)
          } else {
            message.error('删除失败：' + res.message)
          }
        } catch (error) {
          console.error('删除消息失败:', error)
          message.error('删除失败,请重试')
        }
      } else {
        // 如果是新消息(还未保存到服务器),直接从列表中删除
        messages.value.splice(index, 1)
      }
    }
  }

  /**
   * 重新生成消息(删除当前AI消息及其对应的用户消息)
   */
  const regenerateMessage = (index: number) => {
    if (index >= 0 && index < messages.value.length) {
      // 删除AI消息
      messages.value.splice(index, 1)
      // 如果前一条是用户消息,也删除
      if (index > 0 && messages.value[index - 1]?.type === 'user') {
        messages.value.splice(index - 1, 1)
      }
    }
  }

  return {
    messages,
    userInput,
    messagesContainer,
    loadingHistory,
    hasMoreHistory,
    historyLoaded,
    loadChatHistory,
    scrollToBottom,
    addUserMessage,
    addAiMessagePlaceholder,
    updateAiMessage,
    deleteMessage,
    regenerateMessage,
  }
}
