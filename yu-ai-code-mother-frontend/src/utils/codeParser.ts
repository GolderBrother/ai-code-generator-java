/**
 * 代码解析工具
 * 负责解析不同类型的代码生成结果
 */

export interface GeneratedFile {
  id: string
  name: string
  content: string
  language: string
}

/**
 * 根据代码生成类型解析代码
 */
export function parseCodeByType(content: string, codeGenType: string) {
  const result: {
    simpleFile: GeneratedFile | null
    multiFiles: GeneratedFile[]
  } = {
    simpleFile: null,
    multiFiles: [],
  }

  const lowerType = codeGenType.toLowerCase()

  if (lowerType === 'html') {
    // HTML类型：提取HTML代码块
    const htmlContent = extractHtmlFromStream(content)
    if (htmlContent) {
      result.simpleFile = {
        id: 'html-preview',
        name: 'index.html',
        content: htmlContent,
        language: 'html',
      }
    }
  } else if (lowerType === 'multi_file') {
    // 多文件类型：解析多个文件
    result.multiFiles = parseMultiFileContent(content)
  } else if (lowerType === 'vue_project') {
    // Vue项目类型：解析多个文件
    result.multiFiles = parseMultiFileContent(content)
  }

  return result
}

/**
 * 从流式内容中提取HTML代码
 */
export function extractHtmlFromStream(content: string): string {
  const htmlMatch = content.match(/```html\n([\s\S]*?)```/)
  if (htmlMatch && htmlMatch[1]) {
    return htmlMatch[1].trim()
  }

  const htmlTagMatch = content.match(/<html[\s\S]*<\/html>/i)
  if (htmlTagMatch) {
    return htmlTagMatch[0]
  }

  return ''
}

/**
 * 解析多文件内容
 * 支持三种格式：
 * 1. 标准格式：```文件路径\n代码内容\n```
 * 2. 带语言标识：```语言:文件路径\n代码内容\n```
 * 3. JSON格式：{"files": [{"path": "...", "content": "..."}]}
 */
export function parseMultiFileContent(content: string): GeneratedFile[] {
  const files: GeneratedFile[] = []

  // 尝试JSON格式
  try {
    const jsonMatch = content.match(/\{[\s\S]*"files"[\s\S]*\}/)
    if (jsonMatch) {
      const parsed = JSON.parse(jsonMatch[0])
      if (parsed.files && Array.isArray(parsed.files)) {
        return parsed.files.map((file: any, index: number) => ({
          id: `file-${index}`,
          name: file.path || file.name || `file-${index}`,
          content: file.content || '',
          language: getFileLanguage(file.path || file.name || ''),
        }))
      }
    }
  } catch (e) {
    // JSON解析失败，继续尝试其他格式
  }

  // 匹配代码块格式
  const codeBlockRegex = /```(?:(\w+):)?([^\n]+)\n([\s\S]*?)```/g
  let match

  while ((match = codeBlockRegex.exec(content)) !== null) {
    const language = match[1] || ''
    const filePath = match[2].trim()
    const fileContent = match[3].trim()

    // 过滤掉纯语言标识的代码块（如 ```javascript）
    if (!filePath || filePath === language) {
      continue
    }

    files.push({
      id: `file-${files.length}`,
      name: filePath,
      content: fileContent,
      language: language || getFileLanguage(filePath),
    })
  }

  return files
}

/**
 * 根据文件扩展名获取语言类型
 */
export function getFileLanguage(filename: string): string {
  const ext = filename.split('.').pop()?.toLowerCase()
  const languageMap: Record<string, string> = {
    js: 'javascript',
    ts: 'typescript',
    jsx: 'javascript',
    tsx: 'typescript',
    vue: 'vue',
    html: 'html',
    css: 'css',
    scss: 'scss',
    less: 'less',
    json: 'json',
    md: 'markdown',
    py: 'python',
    java: 'java',
    go: 'go',
    rs: 'rust',
    cpp: 'cpp',
    c: 'c',
    sh: 'shell',
    yml: 'yaml',
    yaml: 'yaml',
    xml: 'xml',
    sql: 'sql',
  }
  return languageMap[ext || ''] || 'plaintext'
}
