/**
 * 内容过滤工具函数
 * 用于过滤和格式化AI返回的消息内容
 */

/**
 * 过滤HTML内容中的代码块
 */
export function filterHtmlContent(content: string): string {
  if (!content) return ''
  // 移除代码块标记,只保留文本说明
  const filtered = content.replace(/```[\s\S]*?```/g, '').trim()
  // 如果过滤后为空，返回一个提示信息
  return filtered || '已生成 HTML 代码，请在右侧代码预览区查看。'
}

/**
 * 过滤掉所有代码块
 */
export function filterOutCodeBlocks(content: string): string {
  if (!content) return ''
  const filtered = content.replace(/```[\s\S]*?```/g, '').trim()
  // 如果过滤后为空，返回一个提示信息
  return filtered || '已生成代码文件，请在右侧代码预览区查看。'
}

/**
 * 格式化Vue项目内容
 */
export function formatVueProjectContent(content: string): string {
  if (!content) return ''
  // 移除代码块,只保留说明文字
  const filtered = content.replace(/```[\s\S]*?```/g, '').trim()
  // 如果过滤后为空，返回一个提示信息
  return filtered || '已生成 Vue 项目代码，请在右侧代码预览区查看。'
}

/**
 * 去除代码块标记(用于还原原始代码)
 */
export function stripCodeMarkers(content: string): string {
  if (!content) return ''
  return content
    .replace(/\r/g, '')
    .replace(/\[CODE_BLOCK_START\]/g, '')
    .replace(/\[CODE_STREAM\]/g, '')
    .replace(/\[CODE_BLOCK_END\]/g, '')
}

/**
 * 清理单个代码片段,移除围栏与标记
 */
export function cleanupCodeChunk(chunk: string): string {
  if (!chunk) return ''
  return stripCodeMarkers(chunk)
    .replace(/```[\w-]*\n?/g, '')
    .replace(/```/g, '')
}

/**
 * 从流式内容提取HTML代码
 */
export function extractHtmlFromStream(content: string): string {
  const cleaned = stripCodeMarkers(content)
  if (!cleaned) return ''

  const fencedMatch = cleaned.match(/```[a-zA-Z-]*\n?([\s\S]*?)```/)
  if (fencedMatch && fencedMatch[1]) {
    return fencedMatch[1].trim()
  }

  if (cleaned.includes('<html') || cleaned.includes('<!DOCTYPE') || cleaned.includes('<body')) {
    return cleaned.trim()
  }

  return ''
}
