/**
 * 应用对话页面常量
 */

// 拖拽线宽度
export const DRAG_LINE_WIDTH = 4

// 默认聊天区域宽度
export const DEFAULT_CHAT_WIDTH = 600

// 最小聊天区域宽度
export const MIN_CHAT_WIDTH = 400

// 最大聊天区域宽度
export const MAX_CHAT_WIDTH = 1000

// 滚动到底部的延迟时间（毫秒）
export const SCROLL_DELAY = 100

// 加载文件列表的延迟时间（毫秒）
export const LOAD_FILES_DELAY = 1000

// AI 头像
export const AI_AVATAR = 'https://gw.alipayobjects.com/zos/rmsportal/KDpgvguMpGfqaHPjicRK.svg'

// 消息类型
export const MESSAGE_TYPE = {
  USER: 'user',
  AI: 'ai',
} as const

// 视图类型
export const VIEW_TYPE = {
  PREVIEW: 'preview',
  CODE: 'code',
} as const
