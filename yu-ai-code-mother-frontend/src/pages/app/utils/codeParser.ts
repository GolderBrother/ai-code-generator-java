/**
 * 代码解析工具函数
 */

import { CodeGenTypeEnum } from '@/utils/codeGenTypes'

export interface GeneratedFile {
  id: string
  name: string
  content: string
  language: string
}

/**
 * 从文件名获取语言类型
 */
export const getFileLanguage = (filename: string): string => {
  const ext = filename.split('.').pop()?.toLowerCase() || ''
  
  const languageMap: Record<string, string> = {
    vue: 'vue',
    js: 'javascript',
    ts: 'typescript',
    jsx: 'jsx',
    tsx: 'tsx',
    html: 'html',
    css: 'css',
    scss: 'scss',
    sass: 'sass',
    less: 'less',
    json: 'json',
    md: 'markdown',
    yml: 'yaml',
    yaml: 'yaml',
    xml: 'xml',
    svg: 'xml',
  }
  
  return languageMap[ext] || 'plaintext'
}

/**
 * 从流式内容中提取 HTML
 */
export const extractHtmlFromStream = (content: string): string => {
  console.log('🔍 [extractHtmlFromStream] 开始提取 HTML，内容长度:', content.length)
  
  // 尝试多种模式提取 HTML
  const patterns = [
    /```html\n([\s\S]*?)```/,
    /```\n(<!DOCTYPE html>[\s\S]*?)<\/html>/,
    /(<!DOCTYPE html>[\s\S]*?<\/html>)/,
  ]
  
  for (const pattern of patterns) {
    const match = content.match(pattern)
    if (match) {
      const html = match[1] || match[0]
      console.log('✅ [extractHtmlFromStream] HTML 提取成功，长度:', html.length)
      return html.trim()
    }
  }
  
  console.log('⚠️ [extractHtmlFromStream] 未找到 HTML 内容')
  return ''
}

/**
 * 解析多文件内容
 * 支持多种代码块格式
 */
export const parseMultiFileContent = (content: string): GeneratedFile[] => {
  console.log('🔍 [parseMultiFileContent] 开始解析内容，内容长度:', content.length)
  console.log('🔍 [parseMultiFileContent] 内容预览:', content.substring(0, 500))
  
  const files: GeneratedFile[] = []
  
  // 尝试多种格式的正则表达式
  const patterns = [
    // 格式1: ```language:filename
    /```(\w+):([^\n]+)\n([\s\S]*?)```/g,
    // 格式2: ```filename (从文件名推断语言)
    /```([^\n:]+\.\w+)\n([\s\S]*?)```/g,
    // 格式3: ### filename 后跟 ```language
    /###\s*([^\n]+)\n```(\w+)\n([\s\S]*?)```/g,
  ]
  
  let matched = false
  
  for (const pattern of patterns) {
    pattern.lastIndex = 0 // 重置正则表达式
    let match
    
    while ((match = pattern.exec(content)) !== null) {
      matched = true
      let filename: string
      let language: string
      let fileContent: string
      
      if (pattern === patterns[0]) {
        // 格式1: ```language:filename
        language = match[1]
        filename = match[2].trim()
        fileContent = match[3].trim()
      } else if (pattern === patterns[1]) {
        // 格式2: ```filename
        filename = match[1].trim()
        fileContent = match[2].trim()
        language = getFileLanguage(filename)
      } else if (pattern === patterns[2]) {
        // 格式3: ### filename + ```language
        filename = match[1].trim()
        language = match[2]
        fileContent = match[3].trim()
      } else {
        continue
      }
      
      if (filename && fileContent) {
        files.push({
          id: `file-${files.length + 1}`,
          name: filename,
          content: fileContent,
          language: language || 'plaintext',
        })
        console.log(`✅ [parseMultiFileContent] 解析到文件: ${filename}, 语言: ${language}, 内容长度: ${fileContent.length}`)
      }
    }
    
    if (matched) {
      console.log(`✅ [parseMultiFileContent] 使用模式 ${patterns.indexOf(pattern) + 1} 成功解析`)
      break
    }
  }
  
  console.log(`🔍 [parseMultiFileContent] 解析完成，共解析到 ${files.length} 个文件`)
  return files
}

/**
 * 根据代码生成类型解析内容
 */
export const parseCodeByType = (
  content: string,
  codeGenType: string
): {
  simpleFile?: GeneratedFile
  multiFiles?: GeneratedFile[]
} => {
  console.log(`🔍 [parseCodeByType] 代码生成类型: ${codeGenType}`)
  
  if (codeGenType === CodeGenTypeEnum.HTML) {
    const htmlContent = extractHtmlFromStream(content)
    if (htmlContent) {
      console.log('✅ [parseCodeByType] HTML 文件解析成功')
      return {
        simpleFile: {
          id: 'html-file',
          name: 'index.html',
          content: htmlContent,
          language: 'html',
        },
      }
    } else {
      console.log('⚠️ [parseCodeByType] HTML 内容解析失败')
      return {}
    }
  } else if (codeGenType === CodeGenTypeEnum.MULTI_FILE || codeGenType === CodeGenTypeEnum.VUE_PROJECT) {
    console.log('🔍 [parseCodeByType] 开始解析多文件内容...')
    const files = parseMultiFileContent(content)
    console.log(`🔍 [parseCodeByType] 解析结果: ${files.length} 个文件`)
    
    if (files.length > 0) {
      const filesWithLanguage = files.map((file) => ({
        ...file,
        language: getFileLanguage(file.name),
      }))
      console.log('✅ [parseCodeByType] 多文件解析成功，文件列表:', filesWithLanguage.map(f => f.name))
      return { multiFiles: filesWithLanguage }
    } else {
      console.log('⚠️ [parseCodeByType] 多文件解析失败，未找到任何文件')
      return {}
    }
  }
  
  return {}
}
