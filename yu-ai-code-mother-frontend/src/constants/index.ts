/**
 * 应用常量定义
 */

// UI相关常量
export const DEFAULT_CHAT_WIDTH = 600
export const MIN_CHAT_WIDTH = 300
export const MAX_CHAT_WIDTH_OFFSET = 400

// 文件过滤规则
export const EXCLUDED_DIRS = [
  'node_modules',
  '.git',
  'dist',
  'build',
  '.vscode',
  '.idea',
  'coverage',
  '.next',
  '.nuxt',
]

export const EXCLUDED_FILES = [
  '.DS_Store',
  'package-lock.json',
  'yarn.lock',
  'pnpm-lock.yaml',
  '.gitignore',
  '.env',
  '.env.local',
]

// 消息相关常量
export const MAX_MESSAGE_LENGTH = 1000
export const MAX_IMAGE_COUNT = 5
export const MAX_IMAGE_SIZE_MB = 10

// 时间格式化选项
export const TIME_FORMAT_OPTIONS: Intl.DateTimeFormatOptions = {
  hour12: false,
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
}

// 代码生成相关常量
export const CODE_GEN_TIMEOUT = 60000 // 60秒
export const PREVIEW_UPDATE_DELAY = 1000 // 1秒

// 滚动相关常量
export const SCROLL_THRESHOLD = 50 // 距离底部多少像素显示"回到底部"按钮
